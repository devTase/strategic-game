package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The land that appears when people come near the edge of the map. */
class HorizonTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 3, Level.NORMAL);

    private static void run(Realm realm, int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private static Site centre(Realm realm, int owner) {
        return realm.sites.values().stream().filter(s -> s.owner == owner && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
    }

    /** Where everything is, compared with the town center of the player. */
    private static Map<Integer, String> places(Realm realm) {
        Map<Integer, String> places = new TreeMap<>();
        Site home = centre(realm, P);
        realm.units.values().forEach(u -> places.put(u.id, u.kind + String.format(" %.3f %.3f %.3f %.3f", u.x - home.x, u.y - home.y, u.homeX - home.x, u.homeY - home.y)));
        realm.sites.values().forEach(s -> places.put(s.id, s.structure + " " + (s.x - home.x) + " " + (s.y - home.y)));
        realm.nodes.values().forEach(n -> places.put(n.id, n.growth + " " + (n.x - home.x) + " " + (n.y - home.y)));
        return places;
    }

    private static int explored(Realm realm, int owner) {
        int count = 0;
        Sight known = realm.lords.get(owner).known;
        for (int tile = 0; tile < realm.size * realm.size; tile++) if (known.has(tile)) count++;
        return count;
    }

    private static Unit scout(Realm realm) {
        return realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.SCOUT).findFirst().orElseThrow();
    }

    @Test
    void theOldLandKeepsItsPlacesOnAllSides() {
        run(realm, 3000);
        for (int[] side : new int[][]{{0, 0}, {80, 0}, {0, 80}, {80, 80}}) {
            int size = realm.size;
            int known = explored(realm, P);
            int knownByRival = explored(realm, 2);
            Map<Integer, String> before = places(realm);
            Terrain ground = realm.terrain(centre(realm, 1).x, centre(realm, 1).y + 9);
            Horizon.grow(realm, side[0], side[1], scout(realm));
            assertEquals(size + Horizon.STEP, realm.size);
            Map<Integer, String> after = places(realm);
            // Only trees at the old edge can go away.
            before.forEach((id, place) -> assertTrue(place.equals(after.get(id)) || place.startsWith("TREE") && !after.containsKey(id), place + " and now " + after.get(id)));
            assertTrue(after.size() > before.size() + 500);
            assertEquals(ground, realm.terrain(centre(realm, 1).x, centre(realm, 1).y + 9));
            assertEquals(known, explored(realm, P));
            assertEquals(knownByRival, explored(realm, 2));
            for (Site site : realm.sites.values()) assertSame(site, realm.siteAt(site.x, site.y));
            for (Node node : realm.nodes.values()) assertSame(node, realm.nodeAt(node.x, node.y));
            for (Unit unit : realm.units.values()) assertTrue(unit.owner != Realm.WILD || realm.isOpen(unit.tileX(), unit.tileY()), unit.kind + " stands on closed ground");
            run(realm, 200);
        }
    }

    @Test
    void peopleGoOnWithTheirWorkAndTheirWay() {
        Unit villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        Site home = centre(realm, P);
        Node tree = realm.nodes.values().stream().filter(n -> n.growth == Growth.TREE && realm.lords.getFirst().known.has(n.x, n.y))
                .min(java.util.Comparator.comparingDouble(n -> Math.hypot(n.x - home.x, n.y - home.y))).orElseThrow();
        assertTrue(realm.execute(P, new Order.Gather(List.of(villager.id), tree.id)).ok());
        Unit scout = scout(realm);
        realm.execute(P, new Order.Move(List.of(scout.id), home.x + 12, home.y + 2));
        run(realm, 5);
        assertTrue(scout.isWalking());
        double wood = realm.lords.getFirst().stock[Stuff.WOOD.ordinal()];
        Horizon.grow(realm, 80, 80, scout);
        run(realm, 700);
        assertTrue(Math.hypot(scout.x - home.x - 12, scout.y - home.y - 2) < 3, "the scout is where it wanted to go");
        assertTrue(realm.lords.getFirst().stock[Stuff.WOOD.ordinal()] > wood);
    }

    @Test
    void aScoutNearTheEdgeFindsNewLand() {
        Unit scout = scout(realm);
        int size = realm.size;
        run(realm, 20);
        assertEquals(size, realm.size, "not from the town");
        int tile = realm.freeTile(20, 120);
        scout.x = tile % size + .5;
        scout.y = tile / size + .5;
        run(realm, 20);
        assertEquals(size + Horizon.STEP, realm.size);
        assertTrue(scout.x > 80, "the new land is in front of the old one");
        assertTrue(realm.lords.getFirst().notices.stream().anyMatch(n -> n.text().equals("You find new land.")));
        run(realm, 100);
        assertEquals(size + Horizon.STEP, realm.size, "one time is enough");
    }

    @Test
    void theMapHasALargestSizeAndEverythingInItCanBeReached() {
        for (int i = 0; realm.size + Horizon.STEP <= Horizon.LIMIT; i++) Horizon.grow(realm, i % 2 * 80, i / 2 % 2 * 80, scout(realm));
        assertEquals(0, realm.size % 8);
        Unit scout = scout(realm);
        int tile = realm.freeTile(5, 5);
        scout.x = tile % realm.size + .5;
        scout.y = tile / realm.size + .5;
        int size = realm.size;
        run(realm, 20);
        assertEquals(size, realm.size);
        Site home = centre(realm, P);
        List<Site> tents = realm.sites.values().stream().filter(s -> s.structure == Structure.TENT).toList();
        long reached = tents.stream().filter(s -> s.id % 7 == 0).filter(s -> realm.hasWay(home, realm.freeTile(s.x, s.y + 3))).count();
        long all = tents.stream().filter(s -> s.id % 7 == 0).count();
        assertTrue(reached >= all * .9, reached + " of " + all);
        assertEquals(new HashSet<>(List.of(Terrain.values())), new HashSet<>(List.of(realm.land)), "each type of ground is there");
        assertTrue(new ArrayList<>(realm.units.values()).stream().filter(u -> u.owner == Realm.WILD).count() > 500);
    }

    @Test
    void theSameSeedFindsTheSameLand() {
        Realm other = new Realm(5, Realm.SIZE, 3, Level.NORMAL);
        for (Realm one : List.of(realm, other)) {
            run(one, 500);
            Horizon.grow(one, 80, 0, scout(one));
            run(one, 500);
        }
        assertEquals(places(realm), places(other));
        assertArrayEquals(realm.land, other.land);
    }

    @Test
    void aLargeMapIsSavedAndOldGamesGrowToo(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v6.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Storage storage = new Storage(folder);
        Realm old = storage.loadRealm().orElseThrow();
        List<Site> towers = old.sites.values().stream().filter(s -> s.structure == Structure.WATCH_TOWER).toList();
        assertFalse(towers.isEmpty());
        assertTrue(towers.stream().allMatch(s -> s.most == s.structure.hp(old.lords.get(s.owner).age) * Upgrades.health(s.level) && s.hp <= s.most));
        run(old, Realm.TICKS_PER_SECOND);
        assertTrue(old.sites.values().stream().filter(s -> s.owner > 0).allMatch(s -> old.knows(old.lords.getFirst(), s)), "the other towns are on the map now");
        int size = old.size;
        int shift = old.shiftX();
        Horizon.grow(old, 80, 80, old.units.values().iterator().next());
        assertEquals(size + Horizon.STEP, old.size);
        assertEquals(shift + 80, old.shiftX());
        run(old, 100);
        storage.saveRealm(old);
        Realm again = storage.loadRealm().orElseThrow();
        assertEquals(old.size, again.size);
        assertEquals(old.shiftX(), again.shiftX());
        assertEquals(places(old), places(again));
        run(again, 100);
    }
}
