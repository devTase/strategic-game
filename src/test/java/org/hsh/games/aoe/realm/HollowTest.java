package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The place of the abandoned village with the black tower. */
class HollowTest {
    private static final int P = Realm.PLAYER;

    private static Realm world(long seed) {
        return new Realm(seed, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
    }

    private static double home(Realm realm, int owner) {
        Site site = realm.centre(owner);
        return realm.throne.gap(site.centreX(), site.centreY());
    }

    /** The rules for the place in a new and in an old game. */
    private static void examine(Realm realm) {
        Throne throne = realm.throne;
        Site tower = realm.sites.get(throne.site);
        assertSame(Structure.BLACK_TOWER, tower.structure);
        assertEquals(throne.x, tower.centreX());
        for (Lord lord : realm.lords) if (realm.centre(lord.id) != null) assertTrue(home(realm, lord.id) >= Hollow.HEART, "town " + lord.id);
        for (int y = (int) throne.y - 13; y < throne.y + 13; y++) {
            for (int x = (int) throne.x - 13; x < throne.x + 13; x++) {
                if (throne.gap(x + .5, y + .5) > Hollow.RADIUS - 3) continue;
                assertTrue(realm.terrain(x, y).canBuild, "water at " + x + " " + y);
                Site site = realm.siteAt(x, y);
                assertTrue(site == null || site.structure == Structure.BLACK_TOWER || site.structure == Structure.RUIN);
                assertNull(realm.nodeAt(x, y));
            }
        }
        assertTrue(realm.census.sites(Realm.WILD).stream().filter(s -> s.structure == Structure.RUIN).count() >= 8);
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12})
    void theTowerStandsOnDryLandNearTheMiddleOfEachWorld(long seed) {
        Realm realm = world(seed);
        examine(realm);
        assertTrue(realm.throne.gap(600, 600) < 90, "it is in the middle");
        assertTrue(home(realm, P) < 125, "the player can go there: " + home(realm, P));
        int door = realm.freeTile((int) realm.throne.x, (int) realm.throne.doorY());
        for (Lord lord : realm.lords) if (home(realm, lord.id) < 130) assertTrue(realm.hasWay(realm.centre(lord.id), door), "seed " + seed + ": no way for town " + lord.id);
        assertTrue(realm.lords.stream().allMatch(l -> l.seen.contains(realm.throne.site)), "everybody knows it from the start");
    }

    /** The sea is in the middle of the other maps. */
    @ParameterizedTest
    @ValueSource(ints = {Realm.SIZE, Realm.HUGE})
    void aMapWithoutRoomHasNoTower(int size) {
        for (long seed = 1; seed < 8; seed++) {
            Realm realm = new Realm(seed, size, 3, Level.NORMAL);
            if (realm.throne != null) examine(realm);
            else assertNull(ThroneView.state(realm));
        }
    }

    @Test
    void aWorldFromBeforeGetsTheTowerAndLosesNothing(@TempDir Path folder) throws IOException {
        Realm old = world(4);
        Hollow.leave(old);
        // A player has built in the middle of the land.
        old.lords.getFirst().age = Age.CASTLES;
        for (int i = 0; i < 6; i++) old.raise(P, Structure.HOUSE, 594 + i * 3, 600);
        Unit scout = old.add(P, Kind.SCOUT, 640.5, 600.5);
        List<Integer> sites = List.copyOf(old.sites.keySet());
        List<Integer> units = List.copyOf(old.units.keySet());
        Storage storage = new Storage(folder);
        storage.saveRealm(old);
        Realm realm = storage.loadRealm().orElseThrow();
        assertNotNull(realm.throne);
        examine(realm);
        assertTrue(realm.sites.keySet().containsAll(sites));
        assertTrue(realm.units.values().stream().map(u -> u.id).collect(Collectors.toSet()).containsAll(units.stream().filter(id -> old.units.get(id).owner >= 0).toList()));
        assertTrue(realm.throne.gap(scout.x, scout.y) > Hollow.RADIUS);
        assertTrue(realm.throne.raidAt >= realm.ticks() + Raids.FIRST, "nobody goes there at once");
        assertTrue(realm.hasWay(realm.centre(P), realm.freeTile((int) realm.throne.x, (int) realm.throne.doorY())));
        storage.saveRealm(realm);
        Realm again = storage.loadRealm().orElseThrow();
        assertEquals(realm.throne.site, again.throne.site, "only one time");
    }

    @Test
    void nobodyBuildsInTheVillageAndNobodyDestroysIt() {
        Realm realm = world(2);
        Lord lord = realm.lords.getFirst();
        lord.stock[Stuff.WOOD.ordinal()] = 5000;
        int x = (int) realm.throne.x + 4;
        int y = (int) realm.throne.doorY() + 2;
        Unit villager = realm.add(P, Kind.VILLAGER, x + .5, y + .5);
        assertFalse(realm.execute(P, new Order.Build(List.of(villager.id), Structure.HOUSE, x, y)).ok());
        Site tower = realm.sites.get(realm.throne.site);
        double before = tower.hp;
        Unit ram = realm.add(P, Kind.RAM, realm.throne.x, realm.throne.doorY());
        realm.battle().attack(ram, tower.id);
        for (int i = 0; i < 100; i++) realm.advance();
        assertEquals(before, tower.hp);
    }

    @Test
    void theTowerMovesWithTheLand() {
        Realm realm = world(3);
        Throne throne = realm.throne;
        double x = throne.x;
        realm.throne.shift(80, 0);
        assertEquals(x + 80, throne.x);
        realm.throne.shift(-80, 0);
        Hollow.leave(realm);
        assertNull(realm.throne);
        assertTrue(realm.sites.values().stream().noneMatch(s -> s.structure == Structure.RUIN || s.structure == Structure.BLACK_TOWER));
        assertTrue(realm.units.values().stream().noneMatch(u -> u.kind.isDemon()));
    }

    @Test
    void aTownThatMovesToTheWorldFindsTheTowerThere() {
        Realm small = new Realm(3, Realm.SIZE, 3, Level.NORMAL);
        Realm realm = small.widen(5, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
        assertNotNull(realm.throne);
        examine(realm);
        assertTrue(realm.units.containsKey(realm.throne.boss));
    }
}
