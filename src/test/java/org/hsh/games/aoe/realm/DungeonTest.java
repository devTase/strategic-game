package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The entrances, the rooms, the doors, the boss and the relics. */
class DungeonTest {
    private static final int P = Realm.PLAYER;
    private Realm realm;
    private Lord lord;
    private Node mine;

    @BeforeEach
    void start() {
        realm = new Realm(5, Realm.SIZE, 3, Level.NORMAL);
        lord = realm.lords.getFirst();
        mine = realm.nodes.values().stream().filter(n -> n.growth == Growth.OLD_MINE).findFirst().orElseThrow();
        lord.known.add(mine.x, mine.y);
    }

    private Reply order(Order order) {
        return realm.execute(P, order);
    }

    private Unit hero(Champion champion, int level) {
        Unit unit = near(Kind.HERO);
        unit.hero = new Hero(champion);
        unit.hero.level = level;
        unit.hero.unit = unit.id;
        unit.hp = unit.hero.hp();
        lord.heroes.add(unit.hero);
        return unit;
    }

    private Unit near(Kind kind) {
        int tile = realm.freeTile(mine.x + 2, mine.y + 2);
        return realm.add(P, kind, tile % realm.size + .5, tile / realm.size + .5);
    }

    private List<Integer> group(Kind kind, int count, int level) {
        List<Integer> ids = new ArrayList<>();
        ids.add(hero(Champion.values()[0], level).id);
        for (int i = 0; i < count; i++) ids.add(near(kind).id);
        return ids;
    }

    private Delve enter(List<Integer> ids) {
        assertTrue(order(new Order.Explore(ids, mine.id)).ok());
        for (int i = 0; i < 300 && lord.delve == null; i++) realm.advance();
        assertNotNull(lord.delve, "the group stands before the entrance for a long time");
        return lord.delve;
    }

    /** Plays until the end with the first door of each room. */
    private void play(Delve delve) {
        for (int i = 0; i < 20_000 && lord.delve != null && !delve.isWon; i++) {
            if (!delve.isFight()) assertTrue(order(new Order.OpenDoor(0)).ok());
            realm.advance();
        }
    }

    @Test
    void everyMapHasEntrancesAndTheFirstOneIsNearThePlayer() {
        for (long seed = 1; seed <= 4; seed++) {
            Realm map = new Realm(seed, Realm.SIZE, 3, Level.NORMAL);
            List<Node> dens = map.nodes.values().stream().filter(n -> Den.of(n.growth) != null).toList();
            assertTrue(dens.size() >= 4, "seed " + seed + " has " + dens.size());
            Site home = map.sites.values().stream().filter(s -> s.owner == P).findFirst().orElseThrow();
            assertTrue(dens.stream().anyMatch(n -> n.growth == Growth.OLD_MINE && Math.hypot(n.x - home.x, n.y - home.y) < 60));
            for (Node den : dens) assertTrue(map.sites.values().stream().noneMatch(s -> Math.hypot(s.centreX() - den.x, s.centreY() - den.y) < 12));
        }
    }

    @Test
    void timeInADungeonGoesFasterThanOnTheMap() {
        assertFalse(order(new Order.Hurry(3)).ok());
        int[] ticks = new int[2];
        int[] health = new int[2];
        for (int i = 0; i < 2; i++) {
            start();
            Delve delve = enter(group(Kind.ROYAL_KNIGHT, 11, 10));
            if (i == 1) assertTrue(order(new Order.Hurry(4)).ok());
            int before = realm.ticks();
            assertTrue(order(new Order.OpenDoor(0)).ok());
            while (delve.isFight() || delve.room < 2) {
                if (!delve.isFight()) assertTrue(order(new Order.OpenDoor(0)).ok());
                realm.advance();
            }
            ticks[i] = realm.ticks() - before;
            health[i] = delve.people.stream().mapToInt(u -> u.hp).sum();
        }
        assertTrue(ticks[1] <= ticks[0] / 3, ticks[0] + " and " + ticks[1]);
        assertEquals(health[0], health[1], "the fight itself is the same");
    }

    @Test
    void onlyAHeroLeadsTheWay() {
        Unit soldier = near(Kind.SPEARMAN);
        assertFalse(order(new Order.Explore(List.of(soldier.id), mine.id)).ok());
        Unit hero = hero(Champion.values()[0], 1);
        lord.known.remove(mine.x, mine.y);
        assertFalse(order(new Order.Explore(List.of(hero.id, soldier.id), mine.id)).ok(), "nobody knows this place");
        Node tree = realm.nodes.values().stream().filter(n -> n.growth == Growth.TREE).findFirst().orElseThrow();
        assertFalse(order(new Order.Explore(List.of(hero.id), tree.id)).ok());
        assertFalse(order(new Order.OpenDoor(0)).ok());
        assertFalse(order(new Order.WarCry()).ok());
        assertFalse(order(new Order.ClimbOut()).ok());
    }

    @Test
    void theGroupLeavesTheMapButStillCounts() {
        int people = realm.people(P);
        List<Integer> ids = group(Kind.KNIGHT, 14, 3);
        assertEquals(people + 14, realm.people(P));
        Delve delve = enter(ids);
        assertEquals(Depths.MOST, delve.people.size());
        assertEquals(people + 14, realm.people(P));
        assertTrue(delve.people.stream().noneMatch(u -> realm.units.containsKey(u.id)));
        assertNull(realm.nodes.get(mine.id), "nobody uses the same entrance again");
        assertTrue(order(new Order.ClimbOut()).ok());
        assertNull(lord.delve);
        assertTrue(delve.people.stream().allMatch(u -> realm.units.get(u.id) == u));
        assertNotEquals(Hero.AWAY, lord.heroes.getFirst().unit);
        assertTrue(lord.prizes.isEmpty(), "no room, no treasure");
        assertEquals(people + 14, realm.people(P));
    }

    @Test
    void aStrongGroupBeatsTheBossAndBringsARelic() {
        Delve delve = enter(group(Kind.ROYAL_KNIGHT, 11, 10));
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        play(delve);
        assertTrue(delve.isWon);
        assertEquals(delve.den.rooms, delve.room);
        assertFalse(order(new Order.OpenDoor(0)).ok(), "there are no more doors");
        assertTrue(order(new Order.ClimbOut()).ok());
        assertEquals(1, lord.relic(delve.den.relic));
        assertEquals(1, lord.dens);
        assertTrue(lord.stock[Stuff.GOLD.ordinal()] > gold);
        assertTrue(lord.prizes.stream().anyMatch(p -> p.relic() == delve.den.relic));
    }

    @Test
    void aWeakGroupDoesNotComeBack() {
        List<Integer> ids = group(Kind.MILITIA, 1, 1);
        Delve delve = enter(ids);
        delve.doors.clear();
        delve.doors.add(Chamber.HOARD);
        for (Unit unit : delve.people) unit.hp = 1;
        play(delve);
        assertNull(lord.delve);
        assertFalse(realm.units.containsKey(ids.getLast()));
        Hero hero = lord.heroes.getFirst();
        assertEquals(0, hero.unit, "a hero rests in the hall");
        assertTrue(hero.readyAt > realm.ticks());
    }

    @Test
    void whoRunsAwayLosesHalfOfTheTreasure() {
        Delve delve = enter(group(Kind.KNIGHT, 8, 5));
        delve.gold = 400;
        delve.gems = 6;
        delve.doors.clear();
        delve.doors.add(Chamber.FOES);
        assertTrue(order(new Order.OpenDoor(0)).ok());
        assertTrue(delve.isFight());
        assertFalse(order(new Order.OpenDoor(0)).ok(), "first the fight");
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        int gems = lord.gems;
        assertTrue(order(new Order.ClimbOut()).ok());
        assertEquals(gold + 200, lord.stock[Stuff.GOLD.ordinal()]);
        assertEquals(gems + 3, lord.gems);
    }

    @Test
    void theWarCryHealsAndHasALimit() {
        Delve delve = enter(group(Kind.KNIGHT, 4, 3));
        assertFalse(order(new Order.WarCry()).ok(), "only in a fight");
        delve.doors.clear();
        delve.doors.add(Chamber.HOARD);
        order(new Order.OpenDoor(0));
        for (Unit unit : delve.people) unit.hp = unit.maxHp() / 2;
        int hp = delve.people.stream().mapToInt(u -> u.hp).sum();
        delve.cries = 1;
        assertTrue(order(new Order.WarCry()).ok());
        assertTrue(delve.people.stream().mapToInt(u -> u.hp).sum() > hp);
        assertFalse(order(new Order.WarCry()).ok());
    }

    @Test
    void aTrapHurtsButNobodyDies() {
        Delve delve = enter(group(Kind.SPEARMAN, 6, 2));
        for (Unit unit : delve.people) unit.hp = 2;
        delve.doors.clear();
        delve.doors.add(Chamber.TRAP);
        order(new Order.OpenDoor(0));
        assertEquals(7, delve.people.size());
        assertTrue(delve.people.stream().allMatch(u -> u.hp >= 1));
        assertFalse(delve.doors.isEmpty());
    }

    @Test
    void aRelicMakesTheTownStronger() {
        Unit villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        int pace = realm.might.pace(villager, Stuff.GOLD, 1000);
        int wood = realm.might.pace(villager, Stuff.WOOD, 1000);
        lord.relics[Relic.LAMP.ordinal()] = 3;
        assertTrue(realm.might.pace(villager, Stuff.GOLD, 1000) < pace);
        assertEquals(wood, realm.might.pace(villager, Stuff.WOOD, 1000), "the lamp is only for mines");
        Unit soldier = near(Kind.KNIGHT);
        double blow = realm.might.blow(soldier, null);
        Arrays.fill(lord.relics, Relic.LEVELS);
        assertTrue(realm.might.blow(soldier, null) > blow);
    }

    @Test
    void aVisitGoesOnAfterASave(@TempDir Path folder) throws Exception {
        Delve delve = enter(group(Kind.KNIGHT, 5, 3));
        order(new Order.OpenDoor(0));
        new Storage(folder).saveRealm(realm);
        Realm copy = new Storage(folder).loadRealm().orElseThrow();
        Delve other = copy.lords.getFirst().delve;
        assertEquals(delve.room, other.room);
        assertEquals(delve.people.size(), other.people.size());
        for (int i = 0; i < 300; i++) {
            realm.advance();
            copy.advance();
        }
        Delve now = lord.delve;
        Delve then = copy.lords.getFirst().delve;
        assertEquals(now == null, then == null);
        if (now != null) assertEquals(now.people.stream().map(u -> u.hp).toList(), then.people.stream().map(u -> u.hp).toList());
    }

    @Test
    void newEntrancesTakeThePlaceOfTheOldOnes() {
        List<Node> dens = realm.nodes.values().stream().filter(n -> Den.of(n.growth) != null).toList();
        dens.forEach(realm::remove);
        for (int i = 0; i < 6000; i++) realm.advance();
        assertTrue(realm.nodes.values().stream().filter(n -> Den.of(n.growth) != null).count() >= 3);
    }
}
