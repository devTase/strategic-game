package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The ring of light keeps the enemies away from the town of the player. */
class WardTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private Site centre;

    @BeforeEach
    void onlyThePlayerActs() {
        realm.rivals.clear();
        centre = realm.sites.values().stream().filter(s -> s.owner == P).findFirst().orElseThrow();
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply raise() {
        return realm.execute(P, new Order.RaiseWard());
    }

    private Unit enemy(int owner, Kind kind, int gap) {
        int tile = realm.freeTile(centre.x + gap, centre.y);
        return realm.add(owner, kind, tile % realm.size + .5, tile / realm.size + .5);
    }

    private double gap(Unit unit) {
        return Math.hypot(unit.x - centre.centreX(), unit.y - centre.centreY());
    }

    private int health() {
        return realm.sites.values().stream().filter(s -> s.owner == P).mapToInt(s -> (int) s.hp).sum()
                + realm.units.values().stream().filter(u -> u.owner == P).mapToInt(u -> (int) u.hp).sum();
    }

    @Test
    void theRingPushesEnemiesOut() {
        List<Unit> enemies = List.of(enemy(1, Kind.SPEARMAN, 6), enemy(Realm.WILD, Kind.BANDIT, 7));
        Unit villager = realm.units.values().stream().filter(u -> u.owner == P).findFirst().orElseThrow();
        double x = villager.x;
        assertTrue(raise().ok());
        for (Unit unit : enemies) assertTrue(gap(unit) > realm.ward.radius);
        assertEquals(x, villager.x);
    }

    @Test
    void nobodyInItIsHurt() {
        raise();
        int health = health();
        for (int i = 0; i < 6; i++) {
            int out = (int) realm.ward.radius + 3;
            Unit soldier = enemy(1, i % 2 == 0 ? Kind.SPEARMAN : Kind.ARCHER, out);
            realm.assault(soldier, centre.id);
            Unit ram = enemy(1, Kind.RAM, out);
            realm.execute(1, new Order.March(List.of(ram.id), centre.centreX(), centre.centreY()));
            enemy(Realm.WILD, Kind.BANDIT, out);
        }
        for (int i = 0; i < 100; i++) {
            run(10);
            for (Unit unit : realm.units.values()) if (realm.isEnemy(P, unit.owner) && unit.kind != Kind.DEER && !unit.kind.isShip()) assertFalse(realm.ward.covers(unit.x, unit.y), unit.kind.label);
        }
        assertEquals(health, health());
    }

    @Test
    void itStaysWarnsAndEnds() {
        raise();
        run(Wards.TICKS - 610);
        assertNotNull(realm.ward);
        run(20);
        assertTrue(lord.notices.stream().anyMatch(n -> n.text().contains("one minute")));
        run(600);
        assertNull(realm.ward);
    }

    @Test
    void theNextOneIsFreeOnlyAfterSomeTime() {
        lord.gems = Wards.GEMS + 3;
        assertTrue(raise().ok());
        assertEquals(Wards.GEMS + 3, lord.gems);
        assertTrue(raise().ok());
        assertEquals(3, lord.gems);
        assertEquals(realm.ticks() + 2 * Wards.TICKS, realm.ward.until);
        assertFalse(raise().ok());
        realm.ward.until = realm.ticks();
        run(10);
        assertNull(realm.ward);
        assertFalse(raise().ok(), "the town has not enough gems");
        assertEquals(3, lord.gems);
        run(Wards.REST);
        assertTrue(raise().ok());
        assertEquals(3, lord.gems);
    }

    @Test
    void theRedMoonWaits() {
        lord.age = Age.FEUDAL;
        realm.siege.start(lord, realm.night);
        run(30);
        raise();
        assertFalse(realm.siege.isNight());
        assertTrue(realm.units.values().stream().noneMatch(u -> u.horde > 0));
        realm.night.nextAt = realm.ticks() + 50;
        run(200);
        assertFalse(realm.siege.isNight());
        assertTrue(realm.night.nextAt >= realm.ward.until + Siege.WARNING);
    }

    @Test
    void anAttackOnATownBreaksIt() {
        raise();
        Site other = realm.sites.values().stream().filter(s -> s.owner == 1).findFirst().orElseThrow();
        int tile = realm.freeTile(other.x - 2, other.y);
        Unit soldier = realm.add(P, Kind.SPEARMAN, tile % realm.size + .5, tile / realm.size + .5);
        run(10);
        assertTrue(realm.execute(P, new Order.Attack(List.of(soldier.id), other.id)).ok());
        run(100);
        assertNull(realm.ward);
        assertTrue(realm.wardReadyAt > realm.ticks());
    }

    @Test
    void itGrowsWithTheTownAndMovesWithTheLand() {
        raise();
        double before = realm.ward.radius;
        int tile = realm.freeTile(centre.x + 18, centre.y);
        realm.raise(P, Structure.HOUSE, tile % realm.size, tile / realm.size);
        run(10);
        assertTrue(realm.ward.radius > before);
        Horizon.grow(realm, 80, 80, realm.units.values().stream().filter(u -> u.owner == P).findFirst().orElseThrow());
        assertTrue(realm.ward.covers(centre.centreX(), centre.centreY()));
        assertEquals(centre.centreX(), realm.ward.x);
    }

    @Test
    void ownPeopleWalkThroughIt() {
        raise();
        Unit scout = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.SCOUT).findFirst().orElseThrow();
        int tile = realm.freeTile(centre.x + 20, centre.y);
        realm.execute(P, new Order.Move(List.of(scout.id), tile % realm.size + .5, tile / realm.size + .5));
        run(300);
        assertTrue(gap(scout) > realm.ward.radius);
    }
}
