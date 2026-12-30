package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The walls that the computer players build around their towns. */
class RingTest {
    private static Site centre(Realm realm, int owner) {
        return realm.sites.values().stream().filter(s -> s.owner == owner && s.structure == Structure.TOWN_CENTER).findFirst().orElse(null);
    }

    private static List<Site> own(Realm realm, int owner, Structure structure) {
        return realm.sites.values().stream().filter(s -> s.owner == owner && s.structure == structure && s.isReady).toList();
    }

    private static void run(Realm realm, int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    /** True if somebody of this owner can walk from the town to the land around it, and breaks nothing. */
    private static boolean isOpen(Realm realm, Site centre, int owner) {
        int door = realm.freeTile(centre.x + 1, centre.y + centre.structure.size);
        int[][] far = {{0, -32}, {32, 0}, {0, 32}, {-32, 0}};
        for (int[] way : far) {
            int tile = realm.freeTile(Math.clamp(centre.x + way[0], 2, realm.size - 3), Math.clamp(centre.y + way[1], 2, realm.size - 3));
            Paths.Goal goal = new Paths.Goal(tile % realm.size, tile / realm.size, tile % realm.size, tile / realm.size, 0);
            if (new Paths(realm).find(door % realm.size + .5, door / realm.size + .5, goal, null, false, owner, false) != null) return true;
        }
        return false;
    }

    private static Realm oldTown(int minutes, Level level) {
        Realm realm = new Realm(41, Realm.SIZE, 3, level);
        run(realm, minutes * 600);
        return realm;
    }

    @ParameterizedTest
    @EnumSource(Level.class)
    void rivalsOfAllLevelsCloseTheirTownButNotTheirOwnPeople(Level level) {
        Realm realm = oldTown(24, level);
        Set<Integer> closed = new TreeSet<>();
        // A war can open a wall again, so each town must be closed one time, and not all at the same minute.
        for (int minute = 24; minute < 45 && closed.size() < 3; minute++) {
            run(realm, 600);
            for (int id = 1; id <= 3; id++) {
                Site centre = centre(realm, id);
                if (centre == null || isOpen(realm, centre, Realm.PLAYER)) continue;
                closed.add(id);
                assertTrue(own(realm, id, Structure.WALL).size() > 30, level + " " + id);
                assertTrue(own(realm, id, Structure.GATE).size() >= 2, level + " " + id);
                assertTrue(isOpen(realm, centre, id), "its own people walk through the gates");
            }
        }
        assertTrue(closed.size() >= 2, closed + " are closed for enemies");
    }

    /** The first town that is closed for the player, or 0. */
    private static int closedTown(Realm realm) {
        for (int id = 1; id <= 3; id++) if (centre(realm, id) != null && !isOpen(realm, centre(realm, id), Realm.PLAYER)) return id;
        return 0;
    }

    @Test
    void aRivalClosesAHoleAndRepairsAPiece() {
        // In the winter the ice is a way into a town at a river, so this is in the spring.
        Realm realm = oldTown(24, Level.NORMAL);
        // A war can open a wall again, so this waits for the first town that is closed.
        for (int minute = 24; minute < 45 && (realm.isFrozen || closedTown(realm) == 0); minute++) run(realm, 600);
        assertFalse(realm.isFrozen);
        int id = closedTown(realm);
        assertTrue(id > 0, "one town is closed");
        List<Site> walls = own(realm, id, Structure.WALL);
        Site gone = walls.getFirst();
        Site hurt = walls.getLast();
        realm.remove(gone);
        hurt.hp = hurt.most / 3.0;
        // Only the builders count here, not the next war.
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        run(realm, 2400);
        assertNotNull(realm.siteAt(gone.x, gone.y));
        assertTrue(hurt.hp > hurt.most * .9 || !realm.sites.containsKey(hurt.id));
    }

    @Test
    void aRivalPaysForItsWall() {
        Realm realm = new Realm(41, Realm.SIZE, 1, Level.HARD);
        Lord lord = realm.lords.get(1);
        for (int i = 0; i < 9000; i++) {
            int before = (int) realm.sites.values().stream().filter(s -> s.owner == 1 && s.structure == Structure.WALL).count();
            double wood = lord.stock[Stuff.WOOD.ordinal()];
            realm.advance();
            int more = (int) realm.sites.values().stream().filter(s -> s.owner == 1 && s.structure == Structure.WALL).count() - before;
            assertTrue(more <= 0 || lord.stock[Stuff.WOOD.ordinal()] <= wood - more * Structure.WALL.price(lord.age).wood() + 20);
            for (double amount : lord.stock) assertTrue(amount >= 0);
        }
        assertFalse(own(realm, 1, Structure.GATE).isEmpty());
    }

    @Test
    void theRingIsClosedAtEachDistance() {
        Realm realm = new Realm(3, Realm.SIZE, 1, Level.EASY);
        Site centre = centre(realm, 0);
        for (int radius = Ring.NEAREST; radius <= Ring.FARTHEST; radius++) {
            Ring ring = new Ring(realm, centre, radius);
            for (int i = 0; i < ring.sides.size(); i++) {
                int[] end = ring.sides.get(i).getLast();
                assertArrayEquals(end, ring.sides.get((i + 1) % ring.sides.size()).getFirst());
                assertTrue(ring.touches(end[0], end[1], 1));
            }
            assertFalse(ring.touches(centre.x, centre.y, centre.structure.size));
        }
    }

    @Test
    void rivalsInAnOldGameBuildAWallToo(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v6.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm old = new Storage(folder).loadRealm().orElseThrow();
        run(old, 7200);
        assertTrue(old.sites.values().stream().anyMatch(s -> s.owner > 0 && s.structure == Structure.GATE && s.isReady));
        assertTrue(old.sites.values().stream().anyMatch(s -> s.owner > 0 && s.structure == Structure.WALL));
    }
}
