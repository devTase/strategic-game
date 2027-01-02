package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/** The soldiers whom the player puts on walls, gates and the castle. */
class GarrisonTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(7);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = realm.centre(P);
    private final List<Site> line = new ArrayList<>();

    /** Six pieces of a wall in a row, with open land on both sides. */
    @BeforeEach
    void build() {
        lord.age = Age.KNIGHTS;
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        int tile = open();
        for (int i = 0; i < 6; i++) line.add(realm.raise(P, Structure.WALL, tile % realm.size + i, tile / realm.size));
    }

    private int open() {
        for (int far = 9; far < 30; far++) for (int i = 0; i < 60; i++) {
            int x = (int) (centre.centreX() + Math.cos(i) * far);
            int y = (int) (centre.centreY() + Math.sin(i) * far);
            if (IntStream.range(0, 10 * 13).allMatch(n -> realm.isOpen(x - 2 + n % 10, y - 6 + n / 10))) return y * realm.size + x;
        }
        return fail("no place");
    }

    private Unit soldier(Kind kind) {
        return realm.add(P, kind, line.getFirst().x + .5, line.getFirst().y + 2.5);
    }

    private Reply send(Site site, Unit... units) {
        return realm.execute(P, new Order.Enter(List.of(units).stream().map(u -> u.id).toList(), site.id));
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    /** A strong enemy that stands still, so many tiles in front of the wall. */
    private Unit enemy(double far) {
        Unit unit = realm.add(Realm.WILD, Kind.STONE_GIANT, line.getFirst().centreX(), line.getFirst().centreY() - far);
        unit.wait = 100_000;
        unit.frozenUntil = 100_000;
        return unit;
    }

    @Test
    @DisplayName("A group goes along the wall, one soldier for each piece first")
    void aGroupGoesAlongTheWall() {
        Unit[] group = IntStream.range(0, 8).mapToObj(i -> soldier(Kind.ARCHER)).toArray(Unit[]::new);
        int people = realm.people(P);
        assertTrue(send(line.getFirst(), group).ok());
        run(120);
        assertEquals(List.of(2, 2, 1, 1, 1, 1), line.stream().map(s -> s.guards.size()).toList());
        assertEquals(people, realm.people(P));
        for (Unit unit : group) assertFalse(realm.units.containsKey(unit.id));
    }

    @Test
    @DisplayName("Nobody stands on a wall of wood, and the places have an end")
    void whatIsRefused() {
        Unit[] group = IntStream.range(0, 13).mapToObj(i -> soldier(Kind.SPEARMAN)).toArray(Unit[]::new);
        assertEquals("Only soldiers on foot can guard a tower.", send(line.getFirst(), soldier(Kind.KNIGHT)).text());
        assertEquals("Nobody can guard this building.", send(centre, group).text());
        lord.age = Age.FEUDAL;
        assertEquals("Nobody can stand on a wall of wood.", send(line.getFirst(), group).text());
        assertEquals(Task.IDLE, group[0].task);
        lord.age = Age.KNIGHTS;
        assertTrue(send(line.getFirst(), group).ok());
        run(150);
        assertEquals(12, line.stream().mapToInt(s -> s.guards.size()).sum());
        Unit last = List.of(group).stream().filter(u -> realm.units.containsKey(u.id)).findFirst().orElseThrow();
        assertEquals("All places up there are taken.", send(line.get(2), last).text());
        assertEquals("Nobody is up there.", realm.execute(P, new Order.Leave(line.get(2).id, last.id)).text());
    }

    @Test
    @DisplayName("An archer on a wall shoots farther, with his own bow, and a wall alone does not shoot")
    void anArcherShootsFarther() {
        Unit enemy = enemy(Kind.ARCHER.reach + 1.5);
        run(60);
        assertEquals(enemy.maxHp(), enemy.hp);
        send(line.getFirst(), soldier(Kind.ARCHER));
        int shots = 0;
        for (int i = 0; i < 130; i++) {
            realm.advance();
            shots += (int) realm.shots.stream().filter(s -> s.tick() == realm.ticks() && s.by() == Kind.ARCHER).count();
        }
        assertTrue(enemy.hp < enemy.maxHp());
        assertTrue(shots >= 4 && shots <= 7, "the pace of his own bow: " + shots);
        enemy.y = line.getFirst().centreY() - 9.5;
        int hp = enemy.hp;
        run(60);
        assertEquals(hp, enemy.hp, "too far away");
    }

    @Test
    @DisplayName("A soldier without a bow hits only who is at the foot of the wall")
    void aSwordHitsAtTheFootOfTheWall() {
        send(line.getFirst(), soldier(Kind.SWORDSMAN));
        Unit enemy = enemy(3.5);
        run(80);
        assertEquals(1, line.getFirst().guards.size());
        assertEquals(enemy.maxHp(), enemy.hp);
        enemy.y = line.getFirst().centreY() - 1.4;
        run(60);
        assertTrue(enemy.hp < enemy.maxHp());
    }

    @Test
    @DisplayName("Soldiers in the castle fight too, and its own arrows stay the same")
    void soldiersInTheCastleFight() {
        for (Site wall : line) realm.remove(wall);
        Site castle = realm.raise(P, Structure.CASTLE, line.getFirst().x, line.getFirst().y - 2);
        int alone = harm(castle);
        for (int i = 0; i < 14; i++) castle.guards.add(realm.add(P, Kind.SWORDSMAN, 0, 0));
        assertEquals(alone, harm(castle), "swords do not reach so far");
        castle.guards.clear();
        Unit[] group = IntStream.range(0, 14).mapToObj(i -> realm.add(P, Kind.CROSSBOWMAN, castle.centreX(), castle.y + 5.5)).toArray(Unit[]::new);
        assertTrue(send(castle, group).ok());
        run(120);
        assertEquals(12, castle.guards.size());
        assertTrue(harm(castle) > 2 * alone);
    }

    /** What an enemy loses in ten seconds. */
    private int harm(Site castle) {
        Unit enemy = realm.add(Realm.WILD, Kind.STONE_GIANT, castle.centreX() + 6, castle.centreY());
        enemy.frozenUntil = 1_000_000;
        int sum = 0;
        for (int i = 0; i < 100; i++) {
            realm.advance();
            sum += enemy.maxHp() - enemy.hp;
            enemy.hp = enemy.maxHp();
        }
        realm.remove(enemy);
        return sum;
    }

    @Test
    @DisplayName("All soldiers come down on the side of the town, and also when the wall falls")
    void theyComeDownOnTheSideOfTheTown() {
        Unit[] group = IntStream.range(0, 6).mapToObj(i -> soldier(Kind.ARCHER)).toArray(Unit[]::new);
        send(line.getFirst(), group);
        run(120);
        realm.remove(line.getFirst());
        assertEquals(1, List.of(group).stream().filter(u -> realm.units.containsKey(u.id)).count());
        assertTrue(realm.execute(P, new Order.Leave(line.get(3).id, Garrison.ALL_WALLS)).ok());
        boolean isBelow = centre.centreY() > line.get(3).centreY();
        for (Unit unit : group) {
            assertTrue(realm.units.containsKey(unit.id));
            assertEquals(isBelow, unit.y > line.get(3).centreY());
        }
        assertEquals("Nobody is up there.", realm.execute(P, new Order.Leave(line.get(3).id, Garrison.ALL_WALLS)).text());
    }

    @Test
    @DisplayName("The town sees farther with a soldier on the wall, and the page knows who is there")
    void theTownSeesFarther() {
        Site wall = line.getFirst();
        assertEquals(wall.structure.sight, Garrison.sight(wall));
        send(wall, soldier(Kind.ARCHER));
        run(80);
        assertEquals(Kind.ARCHER.sight + 1, Garrison.sight(wall));
        Map<?, ?> site = ((Collection<?>) RealmView.state(realm, P, 0).get("sites")).stream().map(s -> (Map<?, ?>) s).filter(s -> s.get("id").equals(wall.id)).findFirst().orElseThrow();
        assertEquals(1, ((List<?>) site.get("guards")).size());
    }
}
