package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PathsTest {
    private static final int FROM = 30;
    private static final int ISLAND = 120;
    /** The sea around the island begins at this distance from its middle. */
    private static final int COAST = 6;
    private static final int WIDTH = 3;
    private Realm realm;
    private Paths paths;

    @BeforeEach
    void anIslandOnAnOpenMap() {
        realm = new Realm(1, Realm.SIZE, 1, Level.EASY);
        for (Node node : List.copyOf(realm.nodes.values())) realm.remove(node);
        for (Site site : List.copyOf(realm.sites.values())) realm.remove(site);
        for (int y = 0; y < realm.size; y++) {
            for (int x = 0; x < realm.size; x++) {
                int gap = Math.max(Math.abs(x - ISLAND), Math.abs(y - ISLAND));
                realm.land[y * realm.size + x] = gap >= COAST && gap < COAST + WIDTH ? Terrain.SEA : Terrain.GRASS;
            }
        }
        paths = new Paths(realm);
    }

    @Test
    void aSoldierFindsNoWayToAClosedPlace() {
        assertNull(find(ISLAND, false));
        assertNotNull(find(ISLAND - 20, false));
    }

    @Test
    void whoWantsToComeNearStopsInFrontOfAClosedPlace() {
        int[] way = find(ISLAND, true);
        int end = way[way.length - 1];
        assertEquals(COAST + WIDTH, Math.max(Math.abs(end % realm.size - ISLAND), Math.abs(end / realm.size - ISLAND)));
    }

    @Test
    void aSearchForAClosedPlaceIsShort() {
        assertTimeout(Duration.ofSeconds(2), () -> {
            for (int i = 0; i < 800; i++) find(ISLAND, i % 2 == 0);
        });
    }

    private int[] find(int goal, boolean nearest) {
        return paths.find(FROM + .5, FROM + .5, new Paths.Goal(goal, goal, goal, goal, 0), null, nearest, 1, true);
    }
}
