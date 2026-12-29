package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The sea in the middle of the map: docks, fish, and ships that stay on the water. */
class SeaTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(3, Realm.SIZE, 3, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();

    SeaTest() {
        realm.rivals.clear();
        Arrays.fill(lord.stock, 5000);
        Arrays.fill(lord.explored, true);
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private static Site centre(Realm realm, int owner) {
        return realm.sites.values().stream().filter(s -> s.owner == owner && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
    }

    /** The place for a dock that is nearest to a town, or -1. */
    private static int coast(Realm realm, int owner) {
        Site home = centre(realm, owner);
        int best = -1;
        double least = 45;
        for (int tile = 0; tile < realm.land.length; tile++) {
            double gap = Math.hypot(tile % realm.size - home.x, tile / realm.size - home.y);
            if (gap >= least || realm.sea.noDock(tile % realm.size, tile / realm.size) != null) continue;
            least = gap;
            best = tile;
        }
        return best;
    }

    private Site dock(int owner) {
        int tile = coast(realm, owner);
        Site dock = realm.place(owner, Structure.DOCK, tile % realm.size, tile / realm.size);
        dock.finish();
        return dock;
    }

    private Unit ship(int owner, Kind kind, Site dock) {
        int tile = realm.freeTile(dock.x + 1, dock.y + 1, true);
        return realm.add(owner, kind, tile % realm.size + .5, tile / realm.size + .5);
    }

    @Test
    void eachTownHasACoastAndAWayToTheOthers() {
        for (long seed = 1; seed <= 6; seed++) {
            Realm one = new Realm(seed, Realm.SIZE, 3, Level.NORMAL);
            for (int owner = 0; owner < 4; owner++) {
                assertTrue(coast(one, owner) >= 0, "town " + owner + " of seed " + seed + " has no coast");
                Site goal = centre(one, owner);
                assertTrue(one.hasWay(centre(one, P), one.freeTile(goal.x + 1, goal.y + 5)), "no way to town " + owner);
            }
        }
    }

    @Test
    void villagersBuildADockAtTheCoastOnly() {
        List<Integer> builders = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).map(u -> u.id).toList();
        Site home = centre(realm, P);
        assertFalse(realm.execute(P, new Order.Build(builders, Structure.DOCK, home.x + 6, home.y)).ok());
        assertFalse(realm.execute(P, new Order.Build(builders, Structure.DOCK, realm.size / 2, realm.size / 2)).ok());
        int tile = coast(realm, P);
        assertTrue(realm.execute(P, new Order.Build(builders, Structure.DOCK, tile % realm.size, tile / realm.size)).ok());
        run(1500);
        assertTrue(realm.sites.values().stream().anyMatch(s -> s.owner == P && s.structure == Structure.DOCK && s.isReady));
    }

    @Test
    void aNewBoatBringsFishWithoutAnOrder() {
        Site dock = dock(P);
        for (int i = 0; i < 2; i++) {
            int tile = realm.freeTile(centre(realm, P).x + 9, centre(realm, P).y + 9 * i);
            realm.raise(P, Structure.HOUSE, tile % realm.size, tile / realm.size);
        }
        assertTrue(realm.execute(P, new Order.Train(dock.id, Kind.FISHING_BOAT)).ok());
        double before = lord.stock[Stuff.FOOD.ordinal()];
        run(1500);
        Unit boat = realm.units.values().stream().filter(u -> u.kind == Kind.FISHING_BOAT).findFirst().orElseThrow();
        assertNotEquals(Task.IDLE, boat.task);
        assertTrue(lord.stock[Stuff.FOOD.ordinal()] > before);
    }

    @Test
    void onlyABoatCatchesFish() {
        Node fish = realm.nodes.values().stream().filter(n -> n.growth == Growth.FISH).findFirst().orElseThrow();
        Unit villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        assertFalse(realm.execute(P, new Order.Gather(List.of(villager.id), fish.id)).ok());
        Site dock = dock(P);
        Unit boat = ship(P, Kind.FISHING_BOAT, dock);
        Node tree = realm.nodes.values().stream().filter(n -> n.growth == Growth.TREE).findFirst().orElseThrow();
        assertFalse(realm.execute(P, new Order.Gather(List.of(boat.id), tree.id)).ok());
    }

    @Test
    void shipsStayOnTheWaterAndPeopleOnTheLand() {
        Site dock = dock(P);
        Unit galley = ship(P, Kind.GALLEY, dock);
        Unit scout = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.SCOUT).findFirst().orElseThrow();
        Site home = centre(realm, P);
        realm.execute(P, new Order.Move(List.of(galley.id), home.x, home.y));
        realm.execute(P, new Order.Move(List.of(scout.id), realm.size / 2., realm.size / 2.));
        for (int i = 0; i < 900; i++) {
            realm.advance();
            assertTrue(realm.isWater(galley.tileX(), galley.tileY()), "the ship is on land");
            assertFalse(realm.isWater(scout.tileX(), scout.tileY()), "the scout is in the sea");
        }
        realm.execute(P, new Order.Move(List.of(galley.id), realm.size / 2., realm.size / 2.));
        run(900);
        assertTrue(Math.hypot(galley.x - realm.size / 2., galley.y - realm.size / 2.) < 4);
    }

    @Test
    void shipsInAGroupDoNotStandOnEachOther() {
        Site dock = dock(P);
        List<Unit> fleet = List.of(ship(P, Kind.GALLEY, dock), ship(P, Kind.GALLEY, dock), ship(P, Kind.GALLEON, dock));
        realm.execute(P, new Order.Move(fleet.stream().map(u -> u.id).toList(), realm.size / 2., realm.size / 2.));
        run(1200);
        for (Unit a : fleet) for (Unit b : fleet) assertTrue(a == b || Math.hypot(a.x - b.x, a.y - b.y) >= 2);
    }

    @Test
    void merchantShipsTradeWithTheDockOfAFriend() {
        Site home = dock(P);
        Site partner = dock(1);
        Unit ship = ship(P, Kind.MERCHANT_SHIP, home);
        run(20);
        assertFalse(realm.execute(P, new Order.Route(List.of(ship.id), partner.id)).ok());
        Bond bond = realm.bond(P, 1);
        bond.pact = Pact.TRUCE;
        bond.until = Integer.MAX_VALUE;
        assertFalse(realm.execute(P, new Order.Route(List.of(ship.id), centre(realm, 1).id)).ok(), "a ship cannot go to a town center");
        assertTrue(realm.execute(P, new Order.Route(List.of(ship.id), partner.id)).ok());
        for (int i = 0; i < 6000 && lord.traded == 0; i++) realm.advance();
        assertTrue(lord.traded > 40);
    }

    @Test
    void warshipsSinkEnemiesAndPiratesComeToRichWaters() {
        Site dock = dock(P);
        Unit galleon = ship(P, Kind.GALLEON, dock);
        Unit pirate = realm.add(Realm.WILD, Kind.PIRATE, galleon.x, galleon.y);
        run(500);
        assertFalse(realm.units.containsKey(pirate.id));
        assertTrue(realm.units.containsKey(galleon.id));
        for (int i = 0; i < 12000 && realm.units.values().stream().noneMatch(u -> u.kind == Kind.PIRATE); i++) realm.advance();
        Unit next = realm.units.values().stream().filter(u -> u.kind == Kind.PIRATE).min(Comparator.comparingInt(u -> u.id)).orElseThrow();
        assertTrue(realm.isWater(next.tileX(), next.tileY()));
    }

    @Test
    void newLandHasSeasTooAndMovesTheShips() {
        Site dock = dock(P);
        Unit boat = ship(P, Kind.FISHING_BOAT, dock);
        double dx = boat.x - dock.x;
        double dy = boat.y - dock.y;
        Horizon.grow(realm, 80, 80, realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.SCOUT).findFirst().orElseThrow());
        assertEquals(dx, boat.x - dock.x, .001);
        assertEquals(dy, boat.y - dock.y, .001);
        assertTrue(realm.isWater(boat.tileX(), boat.tileY()));
        run(300);
    }

    @Test
    void rivalsGoToTheSea() {
        Realm game = new Realm(6, Realm.SIZE, 3, Level.EASY);
        for (int i = 0; i < 17000; i++) game.advance();
        long docks = game.sites.values().stream().filter(s -> s.owner > 0 && s.structure == Structure.DOCK && s.isReady).count();
        assertTrue(docks >= 2, docks + " docks");
        assertTrue(game.units.values().stream().anyMatch(u -> u.owner > 0 && u.kind == Kind.FISHING_BOAT));
    }
}
