package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What comes back in the story: places that are lost, guards who fell, and a mission without a place. */
class StoryReturnTest extends StoryScene {
    private static final int LOOK = 30 * SECOND;

    private void block(Spot spot) {
        realm.land[(int) spot.y * realm.size + (int) spot.x] = Terrain.WATER;
    }

    @Test
    void aPlaceThatIsLostComesAgainSomewhereElse() {
        open(Chapter.COLD_HEARTHS, 2);
        Spot cart = plot.target();
        List<Unit> before = foes().all();
        block(cart);
        run(LOOK);
        assertFalse(plot.spots.contains(cart));
        run(6 * SECOND);
        assertNotNull(plot.target());
        assertTrue(plot.target().gap(cart.x, cart.y) > 0);
        assertEquals(3, foes().count(Kind.WAX_THIEF));
        for (Unit unit : before) assertNull(realm.units.get(unit.id));
        assertEquals(1, plot.talks.size(), "nobody says the same thing again");
    }

    @Test
    void aPlaceStaysWhileThePlayerIsThere() {
        open(Chapter.COLD_HEARTHS, 2);
        Spot cart = plot.target();
        guard(cart.x + 10, cart.y, 1).getFirst().frozenUntil = Integer.MAX_VALUE;
        block(cart);
        run(LOOK);
        assertEquals(cart, plot.target());
    }

    @Test
    void aBeaconThatBurnsAlreadyDoesNotMoveTheOthers() {
        open(Chapter.SMOKE, 2);
        Spot one = plot.spots.getFirst();
        List<Spot> others = List.copyOf(plot.spots.subList(1, 3));
        one.isDone = true;
        plot.done = 1;
        block(one);
        run(LOOK);
        assertEquals(others, plot.spots);
        assertTrue(plot.isSet);
    }

    @ParameterizedTest
    @CsvSource({"COLD_HEARTHS, 2", "SMOKE, 2", "KNIGHT, 2", "WAX_TOWN, 2", "LONG_DARK, 2", "FIRST_HEARTH, 2", "COLD_HEARTHS, 4"})
    void aMapWithoutRoomWaitsForAPlace(Chapter chapter, int act) {
        Terrain[] land = realm.land.clone();
        Arrays.fill(realm.land, Terrain.WATER);
        plot.chapter = chapter.ordinal();
        plot.act = act;
        plot.hasBegun = true;
        realm.plots.advance();
        run(SECOND);
        assertFalse(plot.isSet);
        assertTrue(plot.spots.isEmpty());
        assertTrue(plot.foes.isEmpty());
        assertNull(plot.walk);
        assertTrue(plot.talks.isEmpty());
        System.arraycopy(land, 0, realm.land, 0, land.length);
        run(6 * SECOND);
        assertTrue(plot.isSet);
        assertEquals(1, plot.talks.size());
    }

    @Test
    void theGuardsOfABossAndOfTheWaxTownComeBack() {
        open(Chapter.WAX_TOWN, 2);
        foes().remove(foes().all().stream().filter(u -> u.kind == Kind.WAX_THIEF).findFirst().orElseThrow());
        run(47 * SECOND);
        assertEquals(8, foes().count(Kind.WAX_THIEF));
        assertEquals(5, foes().count(Kind.WAX_HOUSE));
        foes().clear();
        plot.leave();
        open(Chapter.WAX_TOWN, Plot.ACTS);
        Kind guard = Chapter.WAX_TOWN.boss.guard;
        foes().remove(foes().all().stream().filter(u -> u.kind == guard).findFirst().orElseThrow());
        run(47 * SECOND);
        assertEquals(2, foes().count(guard));
        assertEquals(1, foes().count(Kind.REGENT));
    }

    @Test
    void theTownOfWaxKeepsTheHousesThatAreGone() {
        open(Chapter.WAX_TOWN, 2);
        foes().remove(foes().all().stream().filter(u -> u.kind == Kind.WAX_HOUSE).findFirst().orElseThrow());
        run(SECOND);
        assertEquals(1, plot.done);
        block(plot.target());
        run(LOOK + 6 * SECOND);
        assertEquals(4, foes().count(Kind.WAX_HOUSE));
        assertEquals(1, plot.done);
    }

    @Test
    void aBossWhoDisappearsComesAgain() {
        open(Chapter.WAX_TOWN, Plot.ACTS);
        Spot lair = plot.target();
        for (Unit unit : foes().all()) if (unit.kind == Kind.REGENT) foes().remove(unit);
        run(2 * SECOND);
        assertEquals(1, foes().count(Kind.REGENT));
        assertEquals(2, foes().count(Chapter.WAX_TOWN.boss.guard), "the old guards are gone");
        assertFalse(plot.spots.contains(lair));
    }

    @Test
    void whoFellElsewhereIsForgottenEachSecond() {
        open(Chapter.COLD_HEARTHS, 2);
        int id = plot.foes.getFirst();
        realm.units.remove(id);
        run(SECOND);
        assertFalse(plot.foes.contains(id));
        assertEquals(2, plot.foes.size());
    }

    @Test
    void thePlayerSeesAPlaceBeforeHeGoesThere() {
        open(Chapter.KNIGHT, 2);
        Spot house = plot.target();
        assertTrue(lord.known.has((int) house.x + 5, (int) house.y));
        assertFalse(lord.known.has((int) house.x + 9, (int) house.y));
    }

    @Test
    void onlySoldiersHoldAPlace() {
        open(Chapter.KNIGHT, 2);
        Spot house = plot.target();
        realm.add(P, Kind.VILLAGER, house.x, house.y);
        run(3 * SECOND);
        assertEquals(0, plot.clock);
        assertFalse(house.isDone);
    }

    @Test
    void theThievesWhoAttackOonaHaveTheirNews() {
        open(Chapter.LONG_DARK, 2);
        plot.walk.step = plot.walk.way.length / 2;
        run(SECOND);
        assertTrue(plot.walk.attacks >= 1);
        assertTrue(hasNews("Wax thieves attack Oona."));
        assertEquals(4 * plot.walk.attacks, foes().count(Kind.WAX_THIEF));
    }

    @Test
    void oonaStandsInTheMiddleOfEachTileOfHerWay() {
        Walk walk = new Walk(new int[]{10 * 100 + 12, 10 * 100 + 13}, 10.5, 10.5);
        walk.isLed = true;
        for (int i = 0; i < 30 && walk.step == 0; i++) walk.go(100);
        assertEquals(List.of(12.5, 10.5), List.of(walk.x, walk.y));
        assertEquals(27, (walk.x - 10.5) / Walk.SPEED, .5);
        assertEquals(.5, walk.part());
        walk.go(100);
        assertEquals(12.5 + Walk.SPEED, walk.x, 1e-9);
    }

    @Test
    void theMoveToANewLandForgetsAllPlaces() {
        open(Chapter.SMOKE, 2);
        plot.spots.getFirst().isDone = true;
        plot.foes.add(-5);
        Random luck = plot.luck(realm, home);
        plot.move();
        assertTrue(plot.spots.isEmpty());
        assertTrue(plot.foes.isEmpty());
        assertFalse(plot.isSet);
        assertNotSame(luck, plot.luck(realm, home), "the new land has its own chance");
    }

    @Test
    void theStoryOfTheTowerIsOnlyOnAMapWithTheTower() {
        assertNull(realm.throne);
        assertTrue(PlotView.rules(realm).toString().contains("in a cellar below the wax"));
        assertFalse(PlotView.rules(realm).toString().contains("demons of the tower"));
    }
}
