package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** Trade carts that look for deals. */
class DealTest {
    private static final int P = Realm.PLAYER;
    private static final int MINUTE = 600;

    private final Realm realm = new Realm(5, Realm.SIZE, 3, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();

    /** Only the town of the player, with a market and without enemies on the map. */
    private Site market() {
        realm.rivals.clear();
        calm();
        for (Lord one : realm.lords) Arrays.fill(one.stock, 2000);
        lord.known.fill();
        return market(realm);
    }

    private void calm() {
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
    }

    private static Site market(Realm realm) {
        return put(realm, Structure.MARKET);
    }

    private static Site put(Realm realm, Structure structure) {
        Site home = realm.centre(P);
        for (int gap = 5; gap < 40; gap++) {
            for (int[] side : new int[][]{{gap, 0}, {-gap, 0}, {0, gap}, {0, -gap}, {gap, gap}, {-gap, -gap}}) {
                int x = home.x + side[0];
                int y = home.y + side[1];
                if (realm.obstacle(realm.lords.getFirst(), structure, x, y) == null && realm.hasWay(home, realm.freeTile(x, y + 4))) return realm.raise(P, structure, x, y);
            }
        }
        throw new AssertionError("No place for a " + structure.label);
    }

    private Unit cart(Site market) {
        int tile = realm.freeTile(market.x + 1, market.y + market.structure.size + 1);
        return realm.add(P, Kind.CART, tile % realm.size + .5, tile / realm.size + .5);
    }

    private Reply seek(Unit unit, int deal) {
        return realm.execute(P, new Order.Seek(List.of(unit.id), deal));
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    /** Runs in peace until a trip is complete. */
    private void trips(Unit cart, int count) {
        for (int i = 0; i < 20 * MINUTE && cart.venture.trips < count; i++) {
            if (i % 100 == 0) calm();
            realm.advance();
        }
        assertEquals(count, cart.venture.trips);
    }

    /** A deal at the first good place in this distance. */
    private Deal deal(Site market, Stall stall, int distance) {
        for (double turn = 0; turn < 6.28; turn += .1) {
            int x = (int) (market.centreX() + Math.cos(turn) * distance);
            int y = (int) (market.centreY() + Math.sin(turn) * distance);
            if (!realm.isInside(x - 2, y - 2) || !realm.isInside(x + 2, y + 2) || !realm.hasWay(market, y * realm.size + x)) continue;
            boolean isFree = true;
            for (int ty = y - 1; ty <= y + 1; ty++) for (int tx = x - 1; tx <= x + 1; tx++) isFree &= realm.isOpen(tx, ty) && realm.terrain(tx, ty).canBuild && realm.nodeAt(tx, ty) == null && realm.siteAt(tx, ty) == null;
            if (!isFree || realm.bargains.deals.stream().anyMatch(d -> Math.hypot(d.x - x, d.y - y) < 4)) continue;
            Deal deal = new Deal(++realm.bargains.last, stall, x, y, 40, false, realm.ticks() + 100_000);
            realm.bargains.deals.add(deal);
            return deal;
        }
        throw new AssertionError("No place for a deal");
    }

    /** No other deal comes. */
    private void noMore() {
        realm.bargains.deals.clear();
        realm.bargains.nextAt = Integer.MAX_VALUE;
    }

    @Test
    void aCartFindsDealsAgainAndAgain() {
        Site market = market();
        run(MINUTE);
        assertTrue(realm.bargains.deals.size() >= 3, "deals around a market: " + realm.bargains.deals.size());
        for (Deal deal : realm.bargains.deals) assertTrue(realm.hasWay(market, deal.y * realm.size + deal.x) && deal.amount > 0);
        Unit cart = cart(market);
        assertTrue(seek(cart, 0).ok());
        double before = Arrays.stream(lord.stock).sum();
        trips(cart, 3);
        assertEquals(Arrays.stream(cart.venture.earned).sum(), Arrays.stream(lord.stock).sum() - before, .001);
        assertEquals(Task.ROVE, cart.task);
        assertTrue(realm.execute(P, new Order.Stop(List.of(cart.id))).ok());
        run(MINUTE);
        assertEquals(3, cart.venture.trips);
        assertEquals(Task.IDLE, cart.task);
        assertTrue(realm.bargains.deals.stream().allMatch(d -> d.cart == 0), "the others can have its deal");
    }

    @Test
    void aNewCartGoesOutAtOnceButNotToAFlag() {
        Site market = market();
        lord.age = Age.GUILDS;
        put(realm, Structure.HOUSE);
        realm.execute(P, new Order.Train(market.id, Kind.CART));
        run(Kind.CART.ticks + 10);
        Unit first = realm.census.units(P).stream().filter(u -> u.kind == Kind.CART).findFirst().orElseThrow();
        assertEquals(Task.ROVE, first.task);
        realm.execute(P, new Order.Rally(market.id, market.x + 6, market.y + 6, 0));
        realm.execute(P, new Order.Train(market.id, Kind.CART));
        run(Kind.CART.ticks + 200);
        Unit second = realm.census.units(P).stream().filter(u -> u.kind == Kind.CART && u != first).findFirst().orElseThrow();
        assertEquals(Task.IDLE, second.task);
        assertTrue(seek(second, 0).ok());
        assertEquals(Task.ROVE, second.task);
    }

    @Test
    void twoCartsTakeTwoDeals() {
        Site market = market();
        noMore();
        deal(market, Stall.FARMERS, 20);
        deal(market, Stall.FARMERS, 24);
        Unit one = cart(market);
        Unit two = cart(market);
        assertTrue(realm.execute(P, new Order.Seek(List.of(one.id, two.id), 0)).ok());
        run(60);
        assertNotEquals(0, one.venture.deal);
        assertNotEquals(0, two.venture.deal);
        assertNotEquals(one.venture.deal, two.venture.deal);
        assertFalse(seek(one, two.venture.deal).ok(), "each deal is for one cart");
        assertFalse(seek(one, 999).ok());
        trips(one, 1);
        trips(two, 1);
        assertTrue(realm.bargains.deals.isEmpty());
        assertEquals(2080, lord.stock[Stuff.FOOD.ordinal()]);
    }

    @Test
    void aCartBringsWhatTheTownNeeds() {
        Site market = market();
        noMore();
        deal(market, Stall.WOODCUTTERS, 20);
        Deal stone = deal(market, Stall.STONECUTTERS, 24);
        lord.stock[Stuff.STONE.ordinal()] = 0;
        Unit cart = cart(market);
        seek(cart, 0);
        run(40);
        assertEquals(stone.id, cart.venture.deal);
    }

    @Test
    void thePlayerChoosesADeal() {
        Site market = market();
        noMore();
        deal(market, Stall.WOODCUTTERS, 18);
        Deal gems = deal(market, Stall.PEDDLER, 40);
        Unit cart = cart(market);
        assertTrue(seek(cart, gems.id).ok());
        assertEquals(gems.id, cart.venture.deal);
        int before = lord.gems;
        trips(cart, 1);
        assertEquals(before + Stall.PEDDLER.gems, lord.gems);
        assertEquals(2040, lord.stock[Stuff.GOLD.ordinal()]);
    }

    @Test
    void withoutADealTheCartWaitsAtHome() {
        Site market = market();
        noMore();
        Unit cart = cart(market);
        int tile = realm.freeTile(market.x + 14, market.y + 5);
        realm.census.jump();
        cart.x = tile % realm.size + .5;
        cart.y = tile / realm.size + .5;
        assertTrue(seek(cart, 0).ok());
        run(MINUTE);
        assertEquals(Task.ROVE, cart.task);
        assertTrue(Realm.gap(cart, market.x, market.y, market.structure.size) <= 2.5);
        assertNull(cart.way);
    }

    @Test
    void aCartWithoutAMarketStops() {
        Site market = market();
        noMore();
        Deal deal = deal(market, Stall.FARMERS, 20);
        Unit cart = cart(market);
        assertFalse(realm.execute(P, new Order.Seek(List.of(realm.centre(P).id), 0)).ok());
        seek(cart, deal.id);
        for (int i = 0; i < MINUTE && cart.amount == 0; i++) realm.advance();
        assertEquals(40, cart.amount);
        realm.remove(market);
        run(5);
        assertEquals(Task.IDLE, cart.task);
        assertFalse(seek(cart, 0).ok());
    }

    @Test
    void aClosedDealDoesNotStopTheOthers() {
        Site market = market();
        noMore();
        Deal closed = deal(market, Stall.FARMERS, 20);
        lord.stock[Stuff.FOOD.ordinal()] = 0;
        for (int y = closed.y - 3; y <= closed.y + 3; y++) {
            for (int x = closed.x - 3; x <= closed.x + 3; x++) if (Math.max(Math.abs(x - closed.x), Math.abs(y - closed.y)) == 3) realm.land[y * realm.size + x] = Terrain.WATER;
        }
        deal(market, Stall.WOODCUTTERS, 30);
        Unit cart = cart(market);
        seek(cart, 0);
        run(40);
        assertTrue(cart.venture.isStuck);
        assertEquals(0, closed.cart);
        trips(cart, 1);
        assertEquals(40, cart.venture.earned[Stuff.WOOD.ordinal()]);
        assertTrue(realm.bargains.deals.contains(closed));
    }

    @Test
    void anEnemyAtADealKeepsCartsAway() {
        Site market = market();
        noMore();
        Deal deal = deal(market, Stall.FARMERS, 20);
        Unit wolf = realm.add(Realm.WILD, Kind.WOLF, deal.x + 3.5, deal.y + .5);
        wolf.frozenUntil = Integer.MAX_VALUE;
        // This one has no order. It only sees the place.
        realm.add(P, Kind.CART, deal.x + .5, deal.y + .5);
        run(6);
        Unit cart = cart(market);
        seek(cart, 0);
        run(90);
        assertEquals(0, cart.venture.deal);
        realm.units.remove(wolf.id);
        run(40);
        assertEquals(deal.id, cart.venture.deal);
    }

    @Test
    void whoRobsACartGetsItsLoad() {
        Site market = market();
        noMore();
        Deal place = deal(market, Stall.WOODCUTTERS, 30);
        Unit cart = realm.add(P, Kind.CART, place.x + .5, place.y + .5);
        seek(cart, 0);
        cart.load = Stuff.WOOD;
        cart.amount = 55;
        cart.hp = 3;
        Lord robber = realm.lords.get(2);
        double wood = robber.stock[Stuff.WOOD.ordinal()];
        double gold = robber.stock[Stuff.GOLD.ordinal()];
        Unit thief = realm.add(2, Kind.KNIGHT, cart.x + 1, cart.y);
        realm.advance();
        realm.execute(2, new Order.Attack(List.of(thief.id), cart.id));
        run(60);
        assertFalse(realm.units.containsKey(cart.id));
        assertEquals(wood + 55, robber.stock[Stuff.WOOD.ordinal()]);
        assertEquals(gold, robber.stock[Stuff.GOLD.ordinal()]);
        assertTrue(lord.notices.stream().anyMatch(n -> n.text().contains("with 55 wood")));
    }

    @Test
    void theRingOfLightProtectsACart() {
        Site market = market();
        realm.shelter();
        run(20);
        assertTrue(realm.isWarded(2, market.centreX(), market.centreY()));
        noMore();
        Unit cart = cart(market);
        seek(cart, 0);
        cart.hp = 3;
        Unit thief = realm.add(2, Kind.KNIGHT, cart.x + 1, cart.y);
        realm.execute(2, new Order.Attack(List.of(thief.id), cart.id));
        run(100);
        assertEquals(3, cart.hp);
        deal(market, Stall.FARMERS, 45);
        trips(cart, 1);
    }

    @Test
    void theDealsMoveWithTheLand() {
        Site market = market();
        noMore();
        Deal deal = deal(market, Stall.FARMERS, 40);
        Unit cart = cart(market);
        seek(cart, deal.id);
        run(100);
        double gap = Math.hypot(cart.x - deal.x, cart.y - deal.y);
        int x = deal.x;
        Horizon.grow(realm, 80, 80, cart);
        assertEquals(x + 80, deal.x);
        assertEquals(gap, Math.hypot(cart.x - deal.x, cart.y - deal.y), .001);
        trips(cart, 1);
    }

    @Test
    void aDealIsNeverBetterThanAFriend() {
        for (Stall stall : Stall.values()) {
            assertTrue(stall.part * (1 + Peddlers.RISK) < 1);
            for (int way = 20; way < 80; way += 10) {
                assertTrue(Peddlers.amount(stall, way, true, .5) <= Math.round(1.5 * Caravans.gold(way)));
                assertTrue(Peddlers.amount(stall, way, true, 0) > Peddlers.amount(stall, way, false, 0));
                assertTrue(Peddlers.amount(stall, way + 10, false, 0) > Peddlers.amount(stall, way, false, 0));
            }
        }
    }

    @Test
    void theDealsChangeNothingForTheRivals() {
        Realm with = new Realm(5, Realm.SIZE, 3, Level.NORMAL);
        Realm without = new Realm(5, Realm.SIZE, 3, Level.NORMAL);
        for (Realm one : List.of(with, without)) {
            one.lords.getFirst().known.fill();
            market(one);
        }
        without.bargains.nextAt = Integer.MAX_VALUE;
        for (int i = 0; i < 6 * MINUTE; i++) {
            with.advance();
            without.advance();
        }
        assertFalse(with.bargains.deals.isEmpty());
        assertTrue(without.bargains.deals.isEmpty());
        assertEquals(state(without), state(with));
        assertEquals(without.random.nextLong(), with.random.nextLong());
        assertEquals(without.wildLuck.nextLong(), with.wildLuck.nextLong());
        assertFalse(with.execute(1, new Order.Seek(with.census.units(1).stream().map(u -> u.id).toList(), 0)).ok());
    }

    private static List<String> state(Realm realm) {
        return realm.units.values().stream().map(u -> u.id + " " + u.kind + " " + u.x + " " + u.y + " " + u.hp).toList();
    }

    @Test
    void thePageKnowsEachDeal() {
        Site market = market();
        noMore();
        Unit cart = cart(market);
        for (Stall stall : Stall.values()) deal(market, stall, 20 + 5 * stall.ordinal());
        Deal far = realm.bargains.deals.getLast();
        lord.known = new Sight(realm.size);
        lord.known.add(realm.bargains.deals.getFirst().x, realm.bargains.deals.getFirst().y);
        assertEquals(1, deals().size());
        seek(cart, far.id);
        assertEquals(List.of(realm.bargains.deals.getFirst().id, far.id), deals().stream().map(d -> d.get("number")).toList());
        Map<?, ?> stalls = (Map<?, ?>) RealmView.rules(realm).get("stalls");
        assertEquals(Stall.values().length, stalls.size());
        trips(cart, 1);
        Map<?, ?> venture = (Map<?, ?>) ((List<?>) RealmView.state(realm, P, 0).get("ventures")).getFirst();
        assertEquals(cart.id, venture.get("unit"));
        assertEquals(List.of(Stuff.GOLD.ordinal(), 40, Stall.PEDDLER.gems), venture.get("last"));
    }

    private List<Map<?, ?>> deals() {
        return ((List<?>) RealmView.state(realm, P, 0).get("deals")).stream().<Map<?, ?>>map(d -> (Map<?, ?>) d).toList();
    }

    @Test
    void theTownGetsAPartWhileThePlayerIsAway() {
        Site market = market();
        Unit cart = cart(market);
        noMore();
        deal(market, Stall.WOODCUTTERS, 20);
        realm.units.values().removeIf(u -> u.kind == Kind.VILLAGER);
        seek(cart, 0);
        trips(cart, 1);
        run(20);
        assertTrue(lord.income[Stuff.WOOD.ordinal()] > 0);
        assertTrue(realm.rest(3600).stock().get(Stuff.WOOD.ordinal()) > 0);
    }

    private Realm old(Path folder, int version) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v" + version + ".sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        return new Storage(folder).loadRealm().orElseThrow();
    }

    @Test
    void anOldGameGetsDealsAndKeepsThem(@TempDir Path folder) throws IOException {
        Realm old = old(folder, 9);
        old.lords.getFirst().known.fill();
        Site market = market(old);
        Unit cart = old.add(P, Kind.CART, market.x + .5, market.y + market.structure.size + 1.5);
        assertTrue(old.execute(P, new Order.Seek(List.of(cart.id), 0)).ok());
        for (int i = 0; i < 2 * MINUTE; i++) old.advance();
        assertFalse(old.bargains.deals.isEmpty());
        Storage storage = new Storage(folder);
        storage.saveRealm(old);
        Realm again = storage.loadRealm().orElseThrow();
        for (int i = 0; i < MINUTE; i++) {
            old.advance();
            again.advance();
        }
        assertEquals(old.bargains.deals.stream().map(d -> d.id + " " + d.x + " " + d.y).toList(), again.bargains.deals.stream().map(d -> d.id + " " + d.x + " " + d.y).toList());
        assertEquals(state(old), state(again));
    }

    @Test
    void aCartGoesOnInTheWorld() {
        Site market = market();
        run(300);
        Unit cart = cart(market);
        seek(cart, 0);
        trips(cart, 1);
        Realm world = realm.widen(3, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
        Unit moved = world.census.units(P).stream().filter(u -> u.kind == Kind.CART).findFirst().orElseThrow();
        assertEquals(Task.ROVE, moved.task);
        assertEquals(1, moved.venture.trips);
        for (int i = 0; i < 300; i++) world.advance();
        assertFalse(world.bargains.deals.isEmpty());
        assertTrue(world.bargains.deals.stream().allMatch(d -> Math.hypot(d.x - world.centre(P).x, d.y - world.centre(P).y) < 130));
    }
}
