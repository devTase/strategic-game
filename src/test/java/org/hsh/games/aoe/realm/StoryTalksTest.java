package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** When somebody speaks, what the player gets, and what the page knows about the story. */
class StoryTalksTest extends StoryScene {
    private static final Chapter FIRST = Chapter.COLD_HEARTHS;

    private List<Moment> said() {
        return plot.talks.stream().map(Plot.Talk::moment).toList();
    }

    private Map<?, ?> step() {
        return (Map<?, ?>) PlotView.state(realm, lord).get("step");
    }

    private Map<?, ?> spot(Spot spot) {
        return (Map<?, ?>) ((List<?>) PlotView.state(realm, lord).get("spots")).get(plot.spots.indexOf(spot));
    }

    private static List<Double> place(Spot spot) {
        return List.of(RealmView.round(spot.x), RealmView.round(spot.y));
    }

    /** One blow that ends this enemy. */
    private void defeat(Kind kind) {
        Unit enemy = foes().all().stream().filter(u -> u.kind == kind).findFirst().orElseThrow();
        Unit by = realm.add(P, Kind.SWORDSMAN, enemy.x + 1, enemy.y);
        realm.battle().hit(enemy, 100_000, by, P, by.id);
        realm.units.remove(by.id);
    }

    @Test
    void eachPartOfAChapterHasItsWords() {
        run(SECOND);
        assertEquals(List.of(Moment.START), said());
        lord.did(Duty.WOOD, 500);
        run(SECOND);
        assertEquals(List.of(Moment.START, Moment.SECOND), said());
        for (int i = 0; i < 8; i++) realm.add(P, Kind.MILITIA, home.centreX() + 4 + i * .5, home.centreY() + 5);
        run(SECOND);
        foes().clear();
        List<Unit> group = guard(0, 0, 1);
        run(SECOND);
        assertEquals(List.of(Moment.START, Moment.SECOND, Moment.THIRD), said());
        foes().clear();
        go(group, plot.target().x, plot.target().y);
        run(SECOND);
        assertEquals(List.of(Moment.THIRD, Moment.DONE, Moment.FOURTH), said().subList(2, 5));
        lord.did(Duty.FIGHT, 5);
        run(2 * SECOND);
        defeat(Kind.RUSK);
        assertEquals(List.of(Moment.BOSS, Moment.FALL), said().subList(5, 7));
        run(SECOND);
        assertEquals(new Plot.Talk(Chapter.SMOKE, Moment.START), plot.talks.getLast());
    }

    @Test
    void aMissionGivesGemsAndNews() {
        int gems = lord.gems;
        lord.did(Duty.WOOD, 500);
        run(SECOND);
        assertEquals(gems + 5, lord.gems);
        assertTrue(hasNews("Gather 500 wood in all: complete. +5 gems."));
    }

    @Test
    void aMissionThatIsDoneStartsTheNextOneFromNothing() {
        open(Chapter.KNIGHT, 2);
        plot.done = plot.clock = 200;
        plot.wave = 3;
        foes().clear();
        List<Unit> group = guard(plot.target().x, plot.target().y, 1);
        run(SECOND);
        assertEquals(3, plot.act);
        assertEquals(List.of(0, 0, 0), List.of(plot.done, plot.clock, plot.wave));
        assertFalse(plot.isSet);
        assertTrue(plot.spots.getFirst().isDone);
        assertEquals(1, group.size());
    }

    @Test
    void theFirstBossRunsAwayAndIsGoneAfterSomeSeconds() {
        open(FIRST, Plot.ACTS);
        int gems = lord.gems;
        defeat(Kind.RUSK);
        assertTrue(lord.gems >= gems + FIRST.boss.gems, "its chest can have some more");
        assertTrue(hasNews("Chapter complete: " + FIRST.title + ". +" + FIRST.boss.gems + " gems."));
        assertEquals(List.of(Prop.RUSK), plot.spots.stream().map(s -> s.prop).toList());
        assertTrue(plot.spots.getFirst().isDone);
        run(6 * SECOND);
        assertEquals(1, plot.spots.size());
        run(SECOND);
        assertTrue(plot.spots.isEmpty());
    }

    @Test
    void nobodyBuildsOnAPlaceOfTheStory() {
        open(Chapter.SMOKE, 2);
        Spot beacon = plot.target();
        int x = (int) beacon.x;
        int y = (int) beacon.y;
        assertTrue(realm.plots.isTaken(P, x, y));
        assertTrue(realm.plots.isTaken(P, x + 2, y));
        assertFalse(realm.plots.isTaken(P, x + 3, y));
        assertFalse(realm.plots.isTaken(1, x, y), "the others can build there");
        beacon.isDone = true;
        assertFalse(realm.plots.isTaken(P, x, y));
    }

    @Test
    void thePlayerHearsOnlyWhatSomebodySaid() {
        run(SECOND);
        assertEquals("Nobody said this.", realm.plots.listen(0).text());
        assertEquals("Nobody said this.", realm.plots.listen(2).text());
        assertEquals("", realm.plots.listen(1).text());
        assertEquals(1, PlotView.state(realm, lord).get("heard"));
        plot.say(FIRST, Moment.SECOND);
        realm.plots.listen(2);
        realm.plots.listen(1);
        assertEquals(2, plot.heard, "it does not go back");
    }

    @Test
    void thePageShowsWhichBeaconIsNextAndHowItBurns() {
        open(Chapter.SMOKE, 2);
        Spot one = plot.spots.getFirst();
        Spot two = plot.spots.get(1);
        guard(one.x, one.y, 1);
        run(4 * SECOND);
        assertEquals(.1 * one.work, spot(one).get("work"));
        assertTrue(one.work >= 3);
        assertEquals(true, spot(one).get("isNext"));
        assertEquals(false, spot(two).get("isNext"));
        assertEquals(0., spot(two).get("work"));
        assertEquals(realm.ticks() - one.since, spot(one).get("age"));
        assertEquals(place(one), spot(one).get("place"));
        assertEquals(place(one), step().get("place"));
        assertEquals("", step().get("unit"));
    }

    @Test
    void thePageShowsTheTimeToHoldAPlace() {
        open(Chapter.KNIGHT, 2);
        Spot house = plot.target();
        assertEquals("seconds", step().get("unit"));
        assertEquals(180, step().get("amount"));
        house.work = realm.ticks() - 7;
        assertEquals(7., spot(house).get("work"));
    }

    @Test
    void thePageShowsOonaOnHerWay() {
        open(Chapter.LONG_DARK, 2);
        Walk walk = plot.walk;
        walk.health = 40;
        walk.isHurt = true;
        Map<?, ?> view = (Map<?, ?>) PlotView.state(realm, lord).get("walk");
        List<Double> place = List.of(RealmView.round(walk.x), RealmView.round(walk.y));
        assertEquals(Map.of("place", place, "health", .4, "isHurt", true, "isWalking", false), view);
        assertEquals("percent", step().get("unit"));
        assertEquals(place, step().get("place"));
    }

    @Test
    void aMissionInTheTownHasNoPlace() {
        run(SECOND);
        lord.did(Duty.WOOD, 200);
        assertNull(step().get("place"));
        assertEquals(200, step().get("done"));
        assertNull(PlotView.state(realm, lord).get("walk"));
        open(FIRST, Plot.ACTS);
        assertEquals("Defeat Captain Rusk", step().get("label"));
        assertEquals(1, step().get("amount"));
        assertNotNull(step().get("place"));
    }

    @Test
    void thePageKnowsAllWordsFromTheStart() {
        List<?> chapters = (List<?>) PlotView.rules(realm).get("chapters");
        assertEquals(8, chapters.size());
        Map<?, ?> first = (Map<?, ?>) chapters.getFirst();
        assertEquals(FIRST.boss.kind, first.get("boss"));
        assertEquals(FIRST.boss.army, first.get("army"));
        assertEquals(FIRST.boss.gems, first.get("gems"));
        List<?> fall = (List<?>) ((Map<?, ?>) first.get("lines")).get("FALL");
        assertEquals(List.of(Speaker.RUSK, "Remember this day! I let you win."), fall.getFirst());
        Map<?, ?> bounty = (Map<?, ?>) first.get("bounty");
        assertEquals(FIRST.bounty.chests(), bounty.get("chests"));
        assertEquals(FIRST.bounty.royals(), bounty.get("royals"));
    }

    @Test
    void theTopShowsTheGoalsOfTheTownAgainAfterTheStory() {
        run(SECOND);
        plot.chapter = Chapter.values().length;
        lord.goal = Goal.GOLDEN.ordinal();
        assertEquals(Goal.GOLDEN.label, PlotView.goal(realm, lord).get("label"));
        assertNull(PlotView.state(realm, lord).get("step"));
        lord.goal = Goal.values().length;
        assertNull(PlotView.goal(realm, lord));
        lord.isFallen = true;
        assertNull(PlotView.goal(realm, lord));
    }
}
