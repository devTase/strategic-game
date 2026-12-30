package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The nights of the red moon and the defences against them. */
class SiegeTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private Site centre;

    @BeforeEach
    void onlyThePlayerActs() {
        realm.rivals.clear();
        lord.age = Age.FEUDAL;
        centre = realm.sites.values().stream().filter(s -> s.owner == P).findFirst().orElseThrow();
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private List<Unit> horde() {
        return realm.units.values().stream().filter(u -> u.horde > 0).toList();
    }

    private Site near(Structure structure, int gap) {
        for (int radius = gap; radius < 30; radius++) {
            for (int y = centre.y - radius; y <= centre.y + radius; y++) {
                for (int x = centre.x - radius; x <= centre.x + radius; x++) {
                    if (Math.max(Math.abs(x - centre.x), Math.abs(y - centre.y)) == radius && realm.obstacle(lord, structure, x, y) == null) return realm.raise(P, structure, x, y);
                }
            }
        }
        throw new AssertionError("No place");
    }

    @Test
    void noNightInTheFirstAge() {
        lord.age = Age.DARK;
        run(50);
        assertEquals(0, realm.night.nextAt);
        lord.age = Age.FEUDAL;
        run(10);
        assertTrue(realm.night.nextAt >= 15_000);
    }

    @Test
    void theTownHearsAboutTheNightBeforeItComes() {
        realm.night.nextAt = realm.ticks() + Siege.WARNING + 20;
        run(40);
        assertTrue(realm.night.isWarned);
        assertFalse(realm.siege.isNight());
        run(Siege.WARNING);
        assertTrue(realm.siege.isNight());
        run(20);
        assertFalse(horde().isEmpty());
        for (Unit unit : horde()) assertTrue(Math.hypot(unit.x - centre.centreX(), unit.y - centre.centreY()) > 15);
    }

    @Test
    void wavesComeOneAfterTheOtherAndTheTownGetsItsPrize() {
        realm.siege.start(lord, realm.night);
        int waves = realm.night.waves;
        int gems = lord.gems;
        for (int i = 0; i < 6000 && realm.siege.isNight(); i++) {
            realm.advance();
            for (Unit unit : horde()) realm.remove(unit);
        }
        assertFalse(realm.siege.isNight());
        assertEquals(waves, lord.bestNight);
        assertTrue(lord.gems >= gems + 2 * waves);
        assertTrue(realm.night.nextAt > realm.ticks());
    }

    @Test
    void theHordeAttacksTheTownButNeverTheTownCenter() {
        Site house = near(Structure.HOUSE, 6);
        Site barracks = near(Structure.BARRACKS, 9);
        for (Unit unit : List.copyOf(realm.units.values())) if (unit.owner == Realm.WILD) realm.units.remove(unit.id);
        realm.siege.start(lord, realm.night);
        for (int i = 0; i < 9000 && realm.siege.isNight(); i++) {
            realm.advance();
            for (Unit unit : horde()) assertFalse(unit.task == Task.FIGHT && unit.target == centre.id);
        }
        assertFalse(realm.siege.isNight(), "The morning always comes");
        assertTrue(horde().isEmpty());
        assertFalse(lord.isFallen);
        assertTrue(house.hp < house.most || barracks.hp < barracks.most || !realm.sites.containsKey(house.id));
    }

    @Test
    void theNightGrowsWithTheTown() {
        realm.siege.start(lord, realm.night);
        int few = realm.night.waves;
        realm.night.waves = 0;
        lord.age = Age.GOLDEN;
        realm.night.count = 6;
        realm.siege.start(lord, realm.night);
        assertTrue(realm.night.waves > few);
        assertTrue(Siege.strength(Age.GOLDEN) > Siege.strength(Age.FEUDAL));
    }

    @Test
    void spikesHurtOnlyEnemiesAndBreak() {
        Site spikes = near(Structure.SPIKES, 8);
        Unit friend = realm.add(P, Kind.MONK, spikes.centreX(), spikes.centreY());
        run(20);
        assertEquals(friend.maxHp(), friend.hp);
        realm.units.remove(friend.id);
        Unit enemy = realm.add(Realm.WILD, Kind.TROLL, spikes.centreX(), spikes.centreY());
        run(6);
        assertTrue(enemy.hp < enemy.maxHp());
        assertTrue(spikes.hp < spikes.most);
        for (int i = 0; i < 400 && realm.sites.containsKey(spikes.id); i++) {
            enemy.x = spikes.centreX();
            enemy.y = spikes.centreY();
            enemy.hp = enemy.maxHp();
            realm.advance();
        }
        assertFalse(realm.sites.containsKey(spikes.id));
    }

    @Test
    void hotOilHurtsAGroup() {
        Site oil = near(Structure.OIL_CAULDRON, 10);
        Unit one = realm.add(Realm.WILD, Kind.TROLL, oil.centreX() + 1, oil.centreY());
        Unit two = realm.add(Realm.WILD, Kind.TROLL, oil.centreX() + 1.2, oil.centreY() + .4);
        run(12);
        assertTrue(one.hp < one.maxHp());
        assertTrue(two.hp < two.maxHp());
    }

    @Test
    void aCauldronTakesThePlaceOfAWallAndAWallOfSpikesIsALine() {
        Site wall = near(Structure.WALL, 8);
        lord.stock[1] = lord.stock[3] = 1000;
        List<Integer> villagers = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).map(u -> u.id).toList();
        assertTrue(realm.execute(P, new Order.Build(villagers, Structure.OIL_CAULDRON, wall.x, wall.y)).ok());
        assertEquals(Structure.OIL_CAULDRON, realm.siteAt(wall.x, wall.y).structure);
        assertFalse(realm.execute(P, new Order.Wall(villagers, 5, 5, 6, 5, Structure.HOUSE)).ok());
        int before = (int) realm.sites.values().stream().filter(s -> s.structure == Structure.SPIKES).count();
        assertTrue(realm.execute(P, new Order.Wall(villagers, centre.x - 6, centre.y + 7, centre.x + 6, centre.y + 7, Structure.SPIKES)).ok());
        assertTrue(realm.sites.values().stream().filter(s -> s.structure == Structure.SPIKES).count() > before + 3);
    }
}
