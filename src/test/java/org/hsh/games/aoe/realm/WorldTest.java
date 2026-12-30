package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The land with 100 towns. The tests that only look share one world, because it is large. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WorldTest {
    private static final int P = Realm.PLAYER;
    private static final int MINUTE = 60 * Realm.TICKS_PER_SECOND;
    @TempDir
    Path folder;
    private Realm world;

    @BeforeAll
    void live() {
        world = world(5);
        for (int i = 0; i < 4 * MINUTE; i++) world.advance();
    }

    private static Realm world(long seed) {
        Realm realm = new Realm(seed, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
        realm.shelter();
        return realm;
    }

    private static double gap(Site one, Site two) {
        return Math.hypot(one.x - two.x, one.y - two.y);
    }

    @Test
    void aHundredTownsLiveOnOneLandWithRoomForEach() {
        assertTrue(world.isWorld());
        assertEquals(100, world.lords.size());
        assertEquals(100, world.lords.stream().map(Lord::name).collect(Collectors.toSet()).size(), "each town has its own name");
        List<Site> homes = world.lords.stream().map(l -> world.centre(l.id)).toList();
        for (Site home : homes) for (Site other : homes) assertTrue(home == other || gap(home, other) > 70, home.owner + " and " + other.owner);
        Site own = homes.getFirst();
        assertTrue(own.x > 300 && own.x < 900 && own.y > 300 && own.y < 900, "the player lives near the middle");
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void eachTownHasAWayToItsNeighbour(long seed) {
        Realm realm = world(seed);
        for (Lord lord : realm.lords) {
            Site home = realm.centre(lord.id);
            Site next = realm.lords.stream().map(l -> realm.centre(l.id)).filter(s -> s != home).min(Comparator.comparingDouble(s -> gap(home, s))).orElseThrow();
            int door = realm.freeTile(next.x - 1, next.y + next.structure.size + 1);
            assertTrue(realm.hasWay(home, door), "seed " + seed + ": town " + lord.id + " to " + next.owner);
        }
    }

    @Test
    void allTownsWorkAndGrow() {
        for (Lord lord : world.lords.subList(1, 100)) assertTrue(world.census.units(lord.id).size() > 6, lord.name());
    }

    @Test
    void theSameSeedGivesTheSameWorld() {
        Realm one = world(9);
        Realm two = world(9);
        for (int i = 0; i < 300; i++) {
            one.advance();
            two.advance();
        }
        assertEquals(one.lords.stream().map(one::score).toList(), two.lords.stream().map(two::score).toList());
        assertEquals(one.units.values().stream().mapToDouble(u -> u.x + 7 * u.y).sum(), two.units.values().stream().mapToDouble(u -> u.x + 7 * u.y).sum());
        assertNotEquals(one.centre(P).x + one.centre(P).y * 2000, world.centre(P).x + world.centre(P).y * 2000);
    }

    @Test
    void thePlayerHearsOnlyAboutTheNearTowns() {
        Map<String, Object> view = RealmView.state(world, P, 0);
        List<?> towns = (List<?>) view.get("towns");
        assertTrue(towns.size() >= 3 && towns.size() < 20, towns.size() + " towns");
        assertEquals(100, ((List<?>) view.get("lords")).size(), "the ranking has all of them");
        Site own = world.centre(P);
        Set<Integer> known = towns.stream().map(t -> (Integer) ((Map<?, ?>) t).get("id")).collect(Collectors.toCollection(HashSet::new));
        for (Lord lord : world.lords.subList(1, 100)) assertEquals(gap(own, world.centre(lord.id)) < 185, known.contains(lord.id), lord.name());
        assertTrue(world.lords.getFirst().notices.size() < 12, "no news from towns that nobody knows");
    }

    @Test
    void thePageGetsOnlyWhatIsNew() {
        Realm realm = world(6);
        for (int i = 0; i < 100; i++) realm.advance();
        long since = realm.revision;
        int all = ((List<?>) RealmView.state(realm, P, 0).get("nodes")).size();
        for (int i = 0; i < 20; i++) realm.advance();
        Map<String, Object> view = RealmView.state(realm, P, since);
        assertTrue(((List<?>) view.get("nodes")).size() < all / 4);
        // A scout finds new land, and only the parts around it go to the page.
        Unit scout = realm.add(P, Kind.SCOUT, 60.5, 60.5);
        for (int i = 0; i < 20; i++) realm.advance();
        List<?> parts = (List<?>) RealmView.state(realm, P, since).get("explored");
        assertTrue(!parts.isEmpty() && parts.size() < 10, parts.size() + " parts for " + scout.kind.label);
        assertTrue(((List<?>) RealmView.state(realm, P, 0).get("explored")).size() > parts.size());
    }

    @Test
    void dungeonsAndBossesAreInReachOfThePlayer() {
        Site own = world.centre(P);
        List<Node> doors = world.nodes.values().stream().filter(n -> Den.of(n.growth) != null).toList();
        assertTrue(doors.size() >= 3);
        for (Node door : doors) assertTrue(Math.hypot(door.x - own.x, door.y - own.y) < 1.5 * World.AROUND);
    }

    @Test
    void aWorldComesBackFromItsSave() throws IOException {
        Realm realm = world(8);
        for (int i = 0; i < 200; i++) realm.advance();
        Storage storage = new Storage(folder);
        storage.saveRealm(realm);
        Realm again = storage.loadRealm().orElseThrow();
        for (int i = 0; i < 200; i++) {
            realm.advance();
            again.advance();
        }
        assertTrue(again.isWorld());
        assertEquals(realm.lords.stream().map(realm::score).toList(), again.lords.stream().map(again::score).toList());
        assertFalse(again.canMove());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9})
    void aTownFromEachOlderSaveMovesToTheWorld(int version) throws IOException {
        Path place = Files.createDirectories(folder.resolve("v" + version));
        String name = "/saves/realm-v" + version + ".sav";
        try (InputStream save = version == 1 ? getClass().getResourceAsStream(name) : new GZIPInputStream(getClass().getResourceAsStream(name + ".gz"))) {
            Files.copy(save, place.resolve("realm.sav"));
        }
        Realm old = new Storage(place).loadRealm().orElseThrow();
        if (!old.canMove()) return;
        Lord lord = old.lords.getFirst();
        int people = old.people(P);
        int level = old.centre(P).level;
        int heroes = lord.heroes.size();
        Age age = lord.age;
        Realm realm = old.widen(3, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
        realm.shelter();
        assertTrue(realm.isWorld());
        assertEquals(age, realm.lords.getFirst().age);
        assertEquals(people, realm.people(P));
        assertEquals(level, realm.centre(P).level);
        assertEquals(heroes, realm.lords.getFirst().heroes.size());
        assertTrue(realm.lords.stream().skip(1).allMatch(l -> l.age.compareTo(age) <= 0));
        for (int i = 0; i < MINUTE / 4; i++) realm.advance();
        for (Unit unit : realm.census.units(P)) assertTrue(Math.hypot(unit.x - realm.centre(P).x, unit.y - realm.centre(P).y) < 200, "nobody stays far away");
        RealmView.state(realm, P, 0);
    }
}
