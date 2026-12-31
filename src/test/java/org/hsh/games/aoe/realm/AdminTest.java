package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** What only an admin can do. */
class AdminTest {
    private static final int P = Realm.PLAYER;

    private static List<Site> town(Realm realm) {
        return realm.sites.values().stream().filter(s -> s.owner == P).toList();
    }

    private static boolean has(Realm realm, Structure structure) {
        return town(realm).stream().anyMatch(s -> s.structure == structure);
    }

    @Test
    void aHundredSoldiersComeAtOnce() {
        Realm realm = new Realm(7);
        for (Kind kind : Admin.kinds()) {
            assertTrue(Admin.levy(realm, kind).ok());
            List<Unit> group = realm.units.values().stream().filter(u -> u.owner == P && u.kind == kind).toList();
            assertTrue(group.size() >= Admin.LEVY, kind + ": " + group.size());
            assertTrue(group.stream().allMatch(u -> realm.isOpen(u.tileX(), u.tileY())), kind + " stands on closed ground");
        }
        assertFalse(Admin.levy(realm, Kind.VILLAGER).ok());
        assertFalse(Admin.levy(realm, Kind.GALLEON).ok());
        for (int i = 0; i < 50; i++) realm.advance();
    }

    @Test
    void theTownOfAnAdminHasRoomForEverybody() {
        Realm realm = new Realm(7);
        Admin.levy(realm, Kind.MILITIA);
        Admin.refill(realm);
        long before = villagers(realm);
        assertTrue(realm.execute(P, new Order.Train(realm.centre(P).id, Kind.VILLAGER)).ok());
        for (int i = 0; i < 600; i++) realm.advance();
        assertEquals(before + 1, villagers(realm));
    }

    private static long villagers(Realm realm) {
        return realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).count();
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 5, 7, 11})
    void theTownGetsEverything(long seed) {
        Realm realm = new Realm(seed);
        Lord lord = realm.lords.getFirst();
        lord.age = Age.FEUDAL;
        realm.execute(P, new Order.Advance(realm.centre(P).id));
        assertTrue(Admin.complete(realm).ok());
        assertTrue(lord.age.isLast());
        for (Structure structure : Structure.values()) {
            boolean isAtSea = structure == Structure.DOCK || structure == Structure.LIGHTHOUSE;
            Folk folk = Folk.of(structure);
            if (structure.age == null || structure == Structure.SPIKES || isAtSea || folk != null && folk != lord.folk) continue;
            assertTrue(has(realm, structure), "no " + structure);
        }
        for (Site site : town(realm)) {
            assertTrue(site.isReady && site.hp == site.most, site.structure + " is not complete");
            if (site.structure.perk() != null) assertEquals(Upgrades.MOST, site.level);
            assertEquals(site.structure.guards(), site.guards.size());
        }
        assertEquals(realm.room(P), lord.age.people + Upgrades.MOST / Upgrades.LEVELS_FOR_PERSON, "enough houses");
        isClosed(realm);
        int before = town(realm).size();
        for (int i = 0; i < 1000; i++) realm.advance();
        assertTrue(lord.age.isLast(), "the age that was in the queue does not come later");
        assertTrue(Admin.complete(realm).ok());
        assertTrue(town(realm).size() <= before + 2, "the second time there is nothing more to build");
    }

    /** Nobody without a key to the gates comes in, and the own people go out. */
    private static void isClosed(Realm realm) {
        Site centre = realm.centre(P);
        int door = realm.doorTo(centre, centre.centreX(), centre.centreY());
        int far = 45;
        assertEquals(0, edge(new Flood(realm.size, door, far, realm::isOpen), realm, door, far), "the wall has a hole");
        assertTrue(edge(new Flood(realm.size, door, far, (x, y) -> realm.isOpen(x, y, P)), realm, door, far) > 0, "nobody can go out");
    }

    private static long edge(Flood flood, Realm realm, int door, int far) {
        flood.atLeast(Integer.MAX_VALUE);
        long count = 0;
        for (int i = 0; i < flood.count(); i++) {
            int dx = Math.abs(flood.tile(i) % realm.size - door % realm.size);
            int dy = Math.abs(flood.tile(i) / realm.size - door / realm.size);
            if (Math.max(dx, dy) == far) count++;
        }
        return count;
    }
}
