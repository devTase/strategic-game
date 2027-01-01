package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the player sees and gets from the unknown sea: the news, the fight on the page and the load. */
class SeaNewsTest extends SeaScene {
    private void sailTo(Mark mark) {
        Mark before = atlas().marks.stream().filter(m -> m.lines.contains(mark.id)).findFirst().orElseThrow();
        at(before, 5);
        does(new SeaOrder.Steer(mark.id));
        run(2 * MINUTE);
        assertEquals(mark.id, sea().mark);
    }

    private Colony colony() {
        Mark mark = new Mark(1, 1, 2, 0, Mark.Sign.ISLAND);
        mark.land = new Land(Isle.PALM, "Crumb", List.of(), 0);
        Colony colony = new Colony(++atlas().lastColony, mark, 1_000_000);
        atlas().colonies.add(colony);
        return colony;
    }

    private void meet(Leviathan monster) {
        at(monster(monster), 2);
        does(new SeaOrder.Engage());
    }

    private Map<?, ?> shownFight() {
        return (Map<?, ?>) view().get("fight");
    }

    // --- The news

    @Test
    void eachNewPointTellsWhatIsThere() {
        sailTo(mark(2, Mark.Sign.ISLAND));
        assertEquals(atlas().mark(sea().mark).land.name, last(Report.Type.ISLAND).title());
    }

    @Test
    void aNewPeopleSaysHello() {
        Mark mark = island(Isle.CORAL, 0, 3);
        mark.land.tribe = Tribe.HUMFOLK;
        sailTo(mark);
        assertEquals(Tribe.HUMFOLK.hello, last(Report.Type.TRIBE).text());
        does(new SeaOrder.GoHome());
        run(4 * MINUTE);
        stock(3000, 0, 0, 0);
        atlas().tribes.get(Tribe.HUMFOLK).trust = 95;
        does(new SeaOrder.Barter(Tribe.HUMFOLK));
        assertEquals(Tribe.HUMFOLK.thanks, last(Report.Type.TRADE).text());
        assertEquals(Tribe.HUMFOLK.label, last(Report.Type.FAMILY).title());
    }

    @Test
    void anEventAMonsterAndCalmWaterHaveTheirNews() {
        Mark event = mark(2, Mark.Sign.ISLAND);
        event.sign = Mark.Sign.EVENT;
        sailTo(event);
        assertEquals(event.incident.label, last(Report.Type.EVENT).title());
        Mark next = atlas().mark(event.lines.getFirst());
        next.sign = Mark.Sign.CALM;
        sea().phase = Expedition.Phase.WAITING;
        event.isDone = true;
        does(new SeaOrder.Steer(next.id));
        run(2 * MINUTE);
        assertEquals("Calm water", last(Report.Type.CALM).title());
        Mark beast = atlas().mark(next.lines.getFirst());
        beast.sign = Mark.Sign.MONSTER;
        beast.monster = Leviathan.YAWN;
        does(new SeaOrder.Steer(beast.id));
        run(2 * MINUTE);
        assertEquals(Leviathan.YAWN.text, last(Report.Type.MONSTER).text());
    }

    @Test
    void aLostFightAndAMonsterThatDivesHaveTheirNews() {
        meet(Leviathan.YAWN);
        for (int i = 0; i < Broadsides.START + Broadsides.LENGTH; i++) {
            sea().fight.health = 1;
            sea().hull = 1;
            realm.advance();
        }
        assertEquals(Leviathan.YAWN.label, last(Report.Type.DIVE).title());
        does(new SeaOrder.Engage());
        sea().hull = .01;
        run(MINUTE);
        assertEquals(Leviathan.YAWN.label, last(Report.Type.LOSS).title());
        run(4 * MINUTE);
        assertEquals("Back from the unknown sea", last(Report.Type.HOME).title());
        Notice home = lord.notices.stream().filter(n -> n.text().startsWith("Squad 1 is back")).findFirst().orElseThrow();
        assertEquals(Notice.Tone.ALARM, home.tone());
    }

    @Test
    void aColonyTellsOnlyOneTimeThatItIsReady() {
        Colony colony = colony();
        run(Colony.READY - SECOND);
        assertTrue(atlas().reports.isEmpty());
        run(SECOND);
        assertEquals("Crumb", last(Report.Type.COLONY).title());
        run(MINUTE);
        assertEquals(1, atlas().reports.size());
        assertFalse(hasNews("The storm on Crumb is over."));
        assertEquals(0, colony.left);
    }

    // --- The load

    @Test
    void theTownGetsTheGemsAndEachChestOfTheShip() {
        at(mark(4, Mark.Sign.ISLAND), 0);
        sea().gems = 7;
        sea().chests = 2;
        sea().royals = 1;
        lord.gems = 10;
        int prizes = lord.prize;
        does(new SeaOrder.GoHome());
        run(4 * MINUTE);
        assertNull(sea());
        List<Prize> shown = lord.prizes.stream().filter(p -> p.number() > prizes).toList();
        assertEquals(4, shown.size(), "the load and three chests");
        assertEquals(7, shown.getFirst().gems());
        assertEquals(10 + shown.stream().mapToInt(Prize::gems).sum(), lord.gems);
    }

    @Test
    void anEmptyShipHasNothingToShow() {
        at(mark(4, Mark.Sign.ISLAND), 0);
        int prizes = lord.prize;
        does(new SeaOrder.GoHome());
        run(4 * MINUTE);
        assertNull(sea());
        assertEquals(prizes, lord.prize);
    }

    @Test
    void fiveSoldiersAreEnough() {
        for (Unit unit : realm.quests.units(lord, 1).stream().filter(u -> u.hero == null).skip(5).toList()) realm.remove(unit);
        depart(3);
        assertEquals(6, sea().people.size());
    }

    // --- The time without the player

    @Test
    void aNewColonyAndAStormSendLessWhileThePlayerIsAway() {
        Colony colony = colony();
        Arrays.fill(lord.income, 0);
        Colonies colonies = new Colonies(realm, lord);
        colony.left = 0;
        double all = colonies.sent(Stuff.FOOD, 1200);
        colony.left = 5 * MINUTE;
        assertEquals(all * 3 / 4, colonies.sent(Stuff.FOOD, 1200), 1e-9);
        colony.left = 0;
        colony.stormLeft = 10 * MINUTE;
        assertEquals(all / 2, colonies.sent(Stuff.FOOD, 1200), 1e-9);
        assertEquals(0, colonies.sent(Stuff.FOOD, 300), 1e-9);
        colonies.rest(10 * MINUTE - 1);
        assertFalse(hasNews("The storm on Crumb is over."));
        colonies.rest(1);
        assertTrue(hasNews("The storm on Crumb is over."));
    }

    // --- The fight on the page

    @Test
    void thePageKnowsTheClockOfAFight() {
        meet(Leviathan.PINCHBOTTOM);
        assertEquals(Broadsides.START, shownFight().get("start"));
        assertEquals(Broadsides.LENGTH, shownFight().get("left"));
        assertEquals(1000, shownFight().get("health"));
        run(Broadsides.START + 2);
        assertEquals(0, shownFight().get("start"));
        assertEquals(Broadsides.LENGTH - 2, shownFight().get("left"));
        sea().fight.health = .5;
        assertEquals(500, shownFight().get("health"));
        does(new SeaOrder.Act(Helm.TURN));
        assertEquals(20, shownFight().get("rest"));
    }

    @Test
    void thePageShowsEachBlowForAShortTime() {
        meet(Leviathan.PINCHBOTTOM);
        for (int i = 0; i < 200 && sea().fight.beat < 0; i++) realm.advance();
        Map<?, ?> sign = (Map<?, ?>) shownFight().get("sign");
        assertEquals(18, sign.get("length"));
        run(18);
        List<?> hit = blow(Skirmish.Blow.Type.HIT);
        assertEquals(150, hit.get(2), "a part of 1,000 of the health of the ship");
        run(15);
        assertTrue(shownBlows().noneMatch(hit::equals));
    }

    private Stream<List<?>> shownBlows() {
        return ((List<?>) shownFight().get("blows")).stream().map(b -> (List<?>) b);
    }

    private List<?> blow(Skirmish.Blow.Type type) {
        return shownBlows().filter(b -> b.get(1) == type).findFirst().orElseThrow();
    }

    // --- The chart

    @Test
    void thePlacesOfAnIslandAreUnknownBeforeTheShipComes() {
        Mark mark = island(Isle.PALM, 1, 3);
        mark.land.tribe = Tribe.HUMFOLK;
        mark.isSeen = true;
        Map<?, ?> far = (Map<?, ?>) shown(mark).get("land");
        assertTrue(far == null || far.get("tribe") == null && ((List<?>) far.get("places")).isEmpty());
        mark.isFound = true;
        Map<?, ?> near = (Map<?, ?>) shown(mark).get("land");
        assertEquals(Tribe.HUMFOLK, near.get("tribe"));
        assertEquals(List.of(Nook.CAVE.label, Nook.CAVE.text, true, false), ((List<?>) near.get("places")).getFirst());
        assertEquals(List.of(Nook.DOOR.label, "", false, false), ((List<?>) near.get("places")).get(1));
    }

    @Test
    void eachSeedHasItsOwnSea() {
        List<List<String>> names = IntStream.of(3, 4, 5).mapToObj(seed -> {
            use(new Realm(seed, Realm.SIZE, 0, Level.NORMAL));
            return atlas().marks.stream().filter(m -> m.land != null).map(m -> m.land.name + m.land.nooks).toList();
        }).toList();
        assertNotEquals(names.get(0), names.get(1));
        assertNotEquals(names.get(1), names.get(2));
    }

    @Test
    void thePageKnowsTheWordsOfTheSea() {
        Map<String, Object> rules = SeaView.rules();
        for (String part : List.of("waters", "buildings", "helm", "isles", "monsters", "tribes")) assertTrue(rules.get(part) instanceof List<?> list ? !list.isEmpty() : !((Map<?, ?>) rules.get(part)).isEmpty(), part);
        assertEquals(Leviathan.YAWN.text, ((Map<?, ?>) ((Map<?, ?>) rules.get("monsters")).get("YAWN")).get("text"));
        assertEquals(Hut.WALL.label, ((Map<?, ?>) ((Map<?, ?>) rules.get("buildings")).get("WALL")).get("label"));
    }
}
