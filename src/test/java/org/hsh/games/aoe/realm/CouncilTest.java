package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** Truces, alliances, tributes and the trade between towns. */
class CouncilTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 3, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private final Lord other = realm.lords.get(1);
    private final Bond bond = realm.bond(P, 1);

    @BeforeEach
    void onlyThePlayerActs() {
        realm.rivals.clear();
        for (Lord one : realm.lords) Arrays.fill(one.stock, 2000);
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply order(int player, Order order) {
        return realm.execute(player, order);
    }

    private Site centre(int owner) {
        return realm.sites.values().stream().filter(s -> s.owner == owner && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
    }

    private Site build(int owner, Structure structure) {
        Site home = centre(owner);
        for (int gap = 6; gap < 40; gap++) {
            for (int[] side : new int[][]{{gap, 0}, {-gap, 0}, {0, gap}, {0, -gap}, {gap, gap}, {-gap, -gap}}) {
                int x = home.x + side[0];
                int y = home.y + side[1];
                Arrays.fill(realm.lords.get(owner).explored, true);
                if (realm.obstacle(realm.lords.get(owner), structure, x, y) != null || !realm.hasWay(home, realm.freeTile(x, y + structure.size))) continue;
                Site site = realm.place(owner, structure, x, y);
                site.finish();
                return site;
            }
        }
        throw new AssertionError("No place for " + structure);
    }

    private Unit beside(int owner, Kind kind, Site site) {
        int tile = realm.freeTile(site.x + 1, site.y + site.structure.size + 1);
        return realm.add(owner, kind, tile % realm.size + .5, tile / realm.size + .5);
    }

    private void truce() {
        assertTrue(order(P, new Order.Propose(1, Wish.TRUCE, Price.FREE)).ok());
        assertTrue(order(1, new Order.Answer(P, true)).ok());
    }

    @Test
    void aTruceEndsAfterItsTime() {
        assertTrue(realm.isEnemy(P, 1));
        truce();
        assertFalse(realm.isEnemy(P, 1));
        assertTrue(realm.isEnemy(P, 2));
        run(Envoys.TRUCE_TICKS - 20);
        assertEquals(Pact.TRUCE, bond.pact);
        run(40);
        assertEquals(Pact.WAR, bond.pact);
    }

    @Test
    void nobodyAttacksAFriend() {
        Unit soldier = beside(P, Kind.SWORDSMAN, centre(1));
        Unit guard = beside(1, Kind.SWORDSMAN, centre(1));
        realm.advance();
        truce();
        int before = guard.hp;
        int own = soldier.hp;
        assertFalse(order(P, new Order.Attack(List.of(soldier.id), guard.id)).ok());
        assertFalse(order(P, new Order.Attack(List.of(soldier.id), centre(1).id)).ok());
        run(300);
        assertTrue(guard.hp >= before);
        assertTrue(soldier.hp >= own);
    }

    @Test
    void whoSellsATruceGetsTheGold() {
        Price price = Envoys.demand(other);
        assertTrue(order(P, new Order.Propose(1, Wish.TRUCE, price)).ok());
        assertFalse(order(P, new Order.Propose(1, Wish.TRUCE, Price.FREE)).ok(), "one offer at a time");
        other.stock[Stuff.GOLD.ordinal()] = 10;
        assertFalse(order(1, new Order.Answer(P, true)).ok());
        assertEquals(Pact.WAR, bond.pact);
        other.stock[Stuff.GOLD.ordinal()] = 500;
        assertTrue(order(1, new Order.Answer(P, true)).ok());
        assertEquals(500 - price.gold(), other.stock[Stuff.GOLD.ordinal()]);
        assertEquals(2000 + price.gold(), lord.stock[Stuff.GOLD.ordinal()]);
    }

    @Test
    void anOfferWithoutAnswerGoesAway() {
        order(P, new Order.Propose(1, Wish.TRUCE, Price.FREE));
        run(Envoys.PATIENCE + 20);
        assertNull(bond.proposal);
        assertFalse(order(P, new Order.Propose(1, Wish.TRUCE, Price.FREE)).ok(), "the town wants to rest");
        run(Envoys.QUIET);
        assertTrue(order(P, new Order.Propose(1, Wish.TRUCE, Price.FREE)).ok());
    }

    @Test
    void anAllianceNeedsATruceAndSharesTheView() {
        assertFalse(order(P, new Order.Propose(1, Wish.ALLIANCE, Price.FREE)).ok());
        truce();
        Site far = centre(1);
        assertFalse(realm.isVisible(P, far.centreX(), far.centreY()));
        assertTrue(order(P, new Order.Propose(1, Wish.ALLIANCE, Price.FREE)).ok());
        assertTrue(order(1, new Order.Answer(P, true)).ok());
        run(20);
        assertTrue(realm.isVisible(P, far.centreX(), far.centreY()));
        assertEquals(2, realm.rivalsLeft(lord));
        order(P, new Order.Propose(2, Wish.TRUCE, Price.FREE));
        order(2, new Order.Answer(P, true));
        assertFalse(order(P, new Order.Propose(2, Wish.ALLIANCE, Price.FREE)).ok(), "only one ally");
        run(Envoys.TRUCE_TICKS + 100);
        assertEquals(Pact.ALLIANCE, bond.pact, "an alliance has no end");
    }

    @Test
    void whoBreaksItsWordLosesTheTrustOfAll() {
        truce();
        double before = realm.bond(P, 2).trust(2);
        assertTrue(order(P, new Order.EndPeace(1)).ok());
        assertTrue(bond.trust(1) < -30);
        assertTrue(realm.bond(P, 2).trust(2) < before);
        assertFalse(realm.isEnemy(P, 1), "one minute of peace is left");
        run(Envoys.WARNING + 20);
        assertTrue(realm.isEnemy(P, 1));
    }

    @Test
    void aGiftBringsTrust() {
        assertTrue(order(P, new Order.Give(1, Stuff.GOLD)).ok());
        assertTrue(bond.trust(1) > 10);
        assertEquals(0, bond.trust(P));
        assertEquals(1900, lord.stock[Stuff.GOLD.ordinal()]);
        assertEquals(2100, other.stock[Stuff.GOLD.ordinal()]);
        lord.stock[Stuff.FOOD.ordinal()] = 50;
        assertFalse(order(P, new Order.Give(1, Stuff.FOOD)).ok());
    }

    @Test
    void aTributeGoesToTheTownThatAsks() {
        order(P, new Order.Propose(1, Wish.TRIBUTE, Price.only(Stuff.WOOD, 100)));
        assertTrue(order(1, new Order.Answer(P, true)).ok());
        assertEquals(2100, lord.stock[Stuff.WOOD.ordinal()]);
        assertEquals(1900, other.stock[Stuff.WOOD.ordinal()]);
        assertFalse(order(P, new Order.Propose(1, Wish.TRIBUTE, new Price(-50, 0, 0, 0))).ok());
    }

    @Test
    void aRivalSaysNoToAStrangerAndYesToAFriend() {
        Council council = new Council(realm, other, Level.HARD);
        order(P, new Order.Propose(1, Wish.TRUCE, Price.FREE));
        council.think();
        assertNotNull(bond.proposal, "nobody answers at once");
        run(60);
        council.think();
        assertNull(bond.proposal);
        assertEquals(Pact.WAR, bond.pact);
        assertNotNull(bond.refusal);
        for (int i = 0; i < 4; i++) order(P, new Order.Give(1, Stuff.GOLD));
        run(Envoys.QUIET);
        assertTrue(order(P, new Order.Propose(1, Wish.TRUCE, Price.FREE)).ok());
        run(60);
        council.think();
        assertEquals(Pact.TRUCE, bond.pact);
    }

    @Test
    void aGateOpensForFriendsOnly() {
        Site gate = build(1, Structure.GATE);
        assertFalse(realm.isOpen(gate.x, gate.y, P));
        assertTrue(realm.isOpen(gate.x, gate.y, 1));
        truce();
        assertTrue(realm.isOpen(gate.x, gate.y, P));
        assertFalse(realm.isOpen(gate.x, gate.y, 2));
    }

    @Test
    void aCartBringsGoldHomeAgainAndAgain() {
        Site market = build(P, Structure.MARKET);
        Unit cart = beside(P, Kind.CART, market);
        Site goal = centre(1);
        assertFalse(order(P, new Order.Route(List.of(cart.id), goal.id)).ok(), "no trade in a war");
        truce();
        bond.until = Integer.MAX_VALUE;
        assertFalse(order(P, new Order.Route(List.of(villager()), goal.id)).ok());
        assertTrue(order(P, new Order.Route(List.of(cart.id), goal.id)).ok());
        double before = other.stock[Stuff.GOLD.ordinal()];
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        for (int i = 0; i < 9000 && lord.traded == 0 && realm.units.containsKey(cart.id); i++) realm.advance();
        assertTrue(lord.traded > 50, "gold from the trade: " + lord.traded);
        assertTrue(other.stock[Stuff.GOLD.ordinal()] > before);
        assertEquals(Task.TRADE, cart.task);
        assertEquals(0, cart.amount);
    }

    private int villager() {
        return realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow().id;
    }

    @Test
    void whoRobsACartGetsItsGold() {
        Site market = build(P, Structure.MARKET);
        Unit cart = beside(P, Kind.CART, market);
        cart.load = Stuff.GOLD;
        cart.amount = 80;
        cart.hp = 3;
        Unit thief = realm.add(2, Kind.KNIGHT, cart.x + 1, cart.y);
        realm.advance();
        double before = realm.lords.get(2).stock[Stuff.GOLD.ordinal()];
        order(2, new Order.Attack(List.of(thief.id), cart.id));
        run(60);
        assertFalse(realm.units.containsKey(cart.id));
        assertEquals(before + 80, realm.lords.get(2).stock[Stuff.GOLD.ordinal()]);
    }

    @Test
    void anOldGameLearnsToMakePeace(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v7.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Storage storage = new Storage(folder);
        Realm old = storage.loadRealm().orElseThrow();
        assertEquals(3, old.rivals.size());
        for (int i = 0; i < 1200; i++) old.advance();
        assertEquals(Pact.WAR, old.bond(P, 1).pact);
        old.bond(P, 1).proposal = null;
        assertTrue(old.execute(P, new Order.Propose(1, Wish.TRUCE, Price.FREE)).ok());
        assertTrue(old.execute(1, new Order.Answer(P, true)).ok());
        storage.saveRealm(old);
        Realm again = storage.loadRealm().orElseThrow();
        assertEquals(Pact.TRUCE, again.bond(P, 1).pact);
        for (int i = 0; i < 600; i++) {
            old.advance();
            again.advance();
        }
        assertEquals(old.units.size(), again.units.size());
        assertEquals(old.bond(P, 2).trust(2), again.bond(P, 2).trust(2));
        assertFalse(again.isEnemy(P, 1));
    }

    @Test
    void anEscortGoesWithItsTrader() {
        Site market = build(P, Structure.MARKET);
        Unit cart = beside(P, Kind.CART, market);
        Unit soldier = beside(P, Kind.SCOUT, market);
        truce();
        bond.until = Integer.MAX_VALUE;
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        assertTrue(order(P, new Order.Route(List.of(cart.id), centre(1).id)).ok());
        assertTrue(order(P, new Order.Escort(List.of(soldier.id), cart.id)).ok());
        for (int i = 0; i < 12; i++) {
            run(50);
            assertTrue(Math.hypot(cart.x - soldier.x, cart.y - soldier.y) < 9, "the soldier stays with the cart");
        }
        assertTrue(Math.hypot(cart.x - market.x, cart.y - market.y) > 15);
    }
}
