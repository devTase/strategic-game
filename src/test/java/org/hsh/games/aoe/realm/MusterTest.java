package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** The window of the squads: numbers of soldiers, heroes and the smart choice. */
class MusterTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(7);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();

    private Reply order(Order order) {
        return realm.execute(P, order);
    }

    private Reply enlist(int squad, Kind kind, int count) {
        return order(new Order.Enlist(squad, kind, count));
    }

    private Site build(Structure structure, int dx, int dy) {
        return realm.raise(P, structure, centre.x + dx, centre.y + dy);
    }

    /** New soldiers, each one farther from the town center than the one before. */
    private List<Unit> soldiers(Kind kind, int count) {
        List<Unit> units = new ArrayList<>();
        for (int i = 0; i < count; i++) units.add(realm.add(P, kind, centre.x - .5 - i, centre.y + 1.5));
        return units;
    }

    private List<Unit> squad(int number) {
        return realm.quests.units(lord, number);
    }

    private Hero hero(Champion champion) {
        Hero hero = new Hero(champion);
        lord.heroes.add(hero);
        return hero;
    }

    @Test
    void theNearestFreeSoldiersJoinAtOnce() {
        List<Unit> militia = soldiers(Kind.MILITIA, 5);
        militia.getFirst().squad = 2;
        lord.squad(2).want(Kind.MILITIA, 1);
        assertTrue(enlist(1, Kind.MILITIA, 2).ok());
        assertEquals(militia.subList(1, 3), squad(1));
        assertEquals(List.of(militia.getFirst()), squad(2), "nobody leaves a different squad");
        assertTrue(enlist(1, Kind.MILITIA, 6).ok());
        assertEquals(4, squad(1).size());
        assertEquals(Map.of(Kind.MILITIA, 2), realm.missing(lord, lord.squad(1)));
    }

    @Test
    void theTownTrainsWhoIsMissing() {
        build(Structure.BARRACKS, -6, 6);
        assertTrue(enlist(1, Kind.MILITIA, 2).ok());
        assertTrue(order(new Order.Refill(1)).ok());
        assertTrue(realm.missing(lord, lord.squad(1)).isEmpty());
    }

    @Test
    void whenTheNumberGoesDownTheTrainingLeavesFirstThenTheFarthest() {
        Site barracks = build(Structure.BARRACKS, -6, 6);
        List<Unit> militia = soldiers(Kind.MILITIA, 3);
        assertTrue(enlist(1, Kind.MILITIA, 5).ok());
        assertTrue(order(new Order.Refill(1)).ok());
        assertTrue(enlist(1, Kind.MILITIA, 4).ok());
        assertEquals(3, squad(1).size());
        assertEquals(List.of(1, 0), barracks.queue.stream().map(Site.Item::squad).toList());
        assertTrue(enlist(1, Kind.MILITIA, 2).ok());
        assertEquals(List.of(0, 0), barracks.queue.stream().map(Site.Item::squad).toList());
        assertEquals(2, squad(1).size());
        assertEquals(0, militia.getLast().squad);
        assertTrue(enlist(1, Kind.MILITIA, 0).ok());
        assertTrue(squad(1).isEmpty());
        assertTrue(lord.squad(1).wish.isEmpty());
    }

    @Test
    void onlyKindsThatTheTownCanTrainOrHas() {
        assertFalse(enlist(9, Kind.MILITIA, 1).ok());
        assertFalse(enlist(1, Kind.VILLAGER, 1).ok());
        assertFalse(enlist(1, Kind.WOLF, 1).ok());
        assertFalse(enlist(1, Kind.MILITIA, -1).ok());
        assertFalse(enlist(1, Kind.MILITIA, Muster.MOST + 1).ok());
        assertTrue(enlist(1, Kind.KNIGHT, 1).text().contains(Kind.KNIGHT.age.label));
        lord.age = Age.FEUDAL;
        assertFalse(enlist(1, Kind.BERSERKER, 1).ok(), "a different people");
        soldiers(Kind.KNIGHT, 2);
        assertTrue(enlist(1, Kind.KNIGHT, 2).ok(), "they are there already");
        assertFalse(enlist(1, Kind.KNIGHT, 3).ok());
        assertEquals(2, squad(1).size());
    }

    @Test
    void aSquadOnAMissionOrInADungeonDoesNotChange() {
        lord.squad(1).journey = new Squad.Journey(null, new ArrayList<>(), 0);
        Delve delve = new Delve(1, Den.values()[0], 1, new ArrayList<>(), 0, 0);
        lord.delve = delve;
        Unit unit = soldiers(Kind.MILITIA, 1).getFirst();
        unit.squad = 2;
        delve.people.add(unit);
        for (int number = 1; number <= 2; number++) {
            assertFalse(enlist(number, Kind.MILITIA, 1).ok());
            assertFalse(order(new Order.Appoint(number, Champion.values()[0], true)).ok());
            assertFalse(order(new Order.PickBest(number, 5)).ok());
        }
    }

    @Test
    void aHeroOnTheMapAndOneInTheHallJoin() {
        build(Structure.HERO_HALL, 6, 2);
        Hero there = hero(Champion.values()[0]);
        Hero home = hero(Champion.values()[1]);
        assertTrue(order(new Order.Summon(there.champion)).ok());
        assertTrue(order(new Order.Appoint(2, there.champion, true)).ok());
        assertTrue(order(new Order.Appoint(2, home.champion, true)).ok());
        assertEquals(2, realm.units.get(there.unit).squad);
        assertEquals(2, home.squad);
        assertFalse(order(new Order.Appoint(1, home.champion, false)).ok(), "not in this squad");
        assertTrue(order(new Order.Appoint(2, there.champion, false)).ok());
        assertEquals(0, realm.units.get(there.unit).squad);
        assertFalse(order(new Order.Appoint(1, Champion.values()[2], true)).ok(), "not in this town");
        home.unit = Hero.AWAY;
        assertFalse(order(new Order.Appoint(1, home.champion, true)).ok(), "away");
    }

    @Test
    void theBestSquadHasAGoodMixAndTheStrongestHero() {
        lord.age = Age.FEUDAL;
        build(Structure.HERO_HALL, 6, 2);
        Hero weak = hero(Champion.values()[0]);
        Hero strong = hero(Champion.values()[1]);
        strong.level = 20;
        soldiers(Kind.MILITIA, 8);
        soldiers(Kind.ARCHER, 8);
        soldiers(Kind.SCOUT, 8);
        assertTrue(order(new Order.PickBest(1, 10)).ok());
        assertEquals(Map.of(Kind.MILITIA, 5, Kind.ARCHER, 3, Kind.SCOUT, 2), lord.squad(1).wish);
        assertEquals(11, squad(1).size());
        assertNotEquals(0, strong.unit);
        assertEquals(0, weak.unit, "this age leads one hero");
    }

    @Test
    void theBestSquadUsesWhoIsThereAndTrainsTheRest() {
        lord.age = Age.FEUDAL;
        build(Structure.BARRACKS, -6, 6);
        List<Unit> other = soldiers(Kind.SPEARMAN, 2);
        other.forEach(u -> u.squad = 2);
        lord.squad(2).want(Kind.SPEARMAN, 2);
        soldiers(Kind.ARCHER, 6);
        assertTrue(order(new Order.PickBest(1, 6)).ok());
        assertEquals(Map.of(Kind.ARCHER, 5, Kind.SCOUT, 1), lord.squad(1).wish, "free soldiers go before new ones, also the scout of the start");
        assertEquals(Map.of(Kind.SPEARMAN, 2), lord.squad(2).wish);
        assertEquals(other, squad(2));
        assertTrue(order(new Order.PickBest(1, 10)).ok());
        assertEquals(10, lord.squad(1).wish.values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(7, squad(1).size());
        assertEquals(Map.of(Kind.MILITIA, 3), realm.missing(lord, lord.squad(1)), "the front gets the rest");
    }

    @Test
    void theSameStateGivesTheSameSquad() {
        lord.age = Age.FEUDAL;
        soldiers(Kind.MILITIA, 4);
        soldiers(Kind.ARCHER, 4);
        assertTrue(order(new Order.PickBest(1, 7)).ok());
        List<Unit> first = squad(1);
        Map<Kind, Integer> wish = Map.copyOf(lord.squad(1).wish);
        assertTrue(order(new Order.PickBest(1, 7)).ok());
        assertEquals(first, squad(1));
        assertEquals(wish, lord.squad(1).wish);
        assertFalse(order(new Order.PickBest(1, 0)).ok());
        assertFalse(order(new Order.PickBest(1, Muster.LARGEST + 1)).ok());
        assertFalse(order(new Order.PickBest(0, 5)).ok());
    }

    @Test
    void randomOrdersKeepTheSquadsWhole() {
        lord.age = Age.KNIGHTS;
        build(Structure.BARRACKS, -6, 6);
        build(Structure.HERO_HALL, 6, 2);
        for (int i = 0; i < 4; i++) hero(Champion.values()[i]);
        soldiers(Kind.MILITIA, 6);
        Random random = new Random(3);
        for (int i = 0; i < 600; i++) {
            int squad = random.nextInt(6);
            order(switch (random.nextInt(4)) {
                case 0 -> new Order.Enlist(squad, Kind.values()[random.nextInt(Kind.values().length)], random.nextInt(12) - 1);
                case 1 -> new Order.Appoint(squad, Champion.values()[random.nextInt(6)], random.nextBoolean());
                case 2 -> new Order.PickBest(squad, random.nextInt(30));
                default -> new Order.Refill(squad);
            });
            realm.advance();
        }
        for (Squad squad : lord.squads) assertTrue(squad.wish.values().stream().allMatch(count -> count > 0));
        assertDoesNotThrow(() -> RealmView.state(realm, P, 0));
    }
}
