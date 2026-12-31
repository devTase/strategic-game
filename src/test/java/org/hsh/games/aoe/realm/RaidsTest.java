package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The computer players fight for the black tower. */
class RaidsTest {
    private static final int MINUTE = 60 * Realm.TICKS_PER_SECOND;

    private static Realm world(long seed) {
        return new Realm(seed, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
    }

    /** A near town with an army at home, which is ready to go. */
    private static int arm(Realm realm, int count) {
        int owner = realm.rivals.stream().map(Rival::id).min((a, b) -> Double.compare(gap(realm, a), gap(realm, b))).orElseThrow();
        realm.lords.get(owner).age = Age.KNIGHTS;
        Site home = realm.centre(owner);
        for (int i = 0; i < count; i++) {
            int tile = realm.freeTile(home.x - 4 + i % 10, home.y + 7 + i / 10);
            realm.add(owner, i % 2 == 0 ? Kind.KNIGHT : Kind.CROSSBOWMAN, tile % realm.size + .5, tile / realm.size + .5);
        }
        return owner;
    }

    private static double gap(Realm realm, int owner) {
        return realm.throne.gap(realm.centre(owner).centreX(), realm.centre(owner).centreY());
    }

    @Test
    void nobodyGoesBeforeTheTimeOfTheAttacks() {
        Realm realm = world(2);
        arm(realm, 150);
        for (int i = 0; i < MINUTE / 2; i++) realm.advance();
        assertNull(realm.throne.raid);
        assertTrue(realm.throne.raidAt >= 20 * MINUTE);
    }

    /** The time of the first attacks comes, and only this town thinks. */
    private static void later(Realm realm, int owner) {
        List<Rival> mind = realm.rivals.stream().filter(r -> r.id() == owner).toList();
        realm.rivals.clear();
        while (realm.ticks() < Level.NORMAL.firstAttack) realm.advance();
        realm.rivals.addAll(mind);
        realm.throne.raidAt = 0;
    }

    private static Realm small(long seed) {
        return new Realm(seed, Realm.WORLD, 12, Level.NORMAL);
    }

    @Test
    void aStrongTownTakesTheTowerAndSomeStayAtHome() {
        Realm realm = small(2);
        int owner = arm(realm, 170);
        later(realm, owner);
        for (int i = 0; i < 12 * MINUTE && realm.throne.holder < 0; i++) {
            realm.advance();
            if (realm.throne.raid != null) assertTrue(realm.throne.raid.lord == owner && realm.throne.raid.people.size() < 140, "a part stays at home");
        }
        assertEquals(owner, realm.throne.holder);
        assertTrue(realm.lords.getFirst().notices.stream().anyMatch(n -> n.text().contains("black tower")), "the player hears it");
        for (int i = 0; i < 20; i++) realm.advance();
        assertNotEquals(null, realm.throne.boon, "it chooses a power");
        assertTrue(!realm.throne.garrison.isEmpty() && realm.throne.garrison.size() <= 14);
    }

    @Test
    void theSameSeedGivesTheSameThrone() {
        Realm one = small(7);
        Realm two = small(7);
        for (Realm realm : List.of(one, two)) {
            later(realm, arm(realm, 150));
            for (int i = 0; i < 4 * MINUTE; i++) realm.advance();
        }
        assertEquals(one.throne.holder, two.throne.holder);
        assertEquals(one.throne.luck.nextInt(), two.throne.luck.nextInt());
        assertEquals(one.units.values().stream().mapToDouble(u -> u.x + 7 * u.y).sum(), two.units.values().stream().mapToDouble(u -> u.x + 7 * u.y).sum());
    }
}
