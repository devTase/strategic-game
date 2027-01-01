package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What goes on at the places of the story while the player is there, and when he goes away. */
class StoryPlacesTest extends StoryScene {
    /** The thieves cannot come to the player, so only the time changes something. */
    private void hold(int seconds) {
        for (int i = 0; i < seconds; i++) {
            for (Unit foe : foes().all()) foe.heldUntil = realm.ticks() + 2 * SECOND;
            run(SECOND);
        }
    }

    @Test
    void theWavesComeAfterEachOther() {
        open(Chapter.KNIGHT, 2);
        Spot house = plot.target();
        guard(house.x, house.y, 1);
        hold(4);
        assertEquals(0, plot.wave);
        hold(2);
        assertEquals(1, plot.wave);
        assertTrue(hasNews("Wave 1 comes."));
        List<Unit> group = foes().all();
        assertEquals(5, group.size());
        for (Unit unit : group) assertTrue(house.gap(unit.x, unit.y) < 24, "gap " + house.gap(unit.x, unit.y));
        hold(Trials.WAVE_SECONDS - 3);
        assertEquals(1, plot.wave);
        hold(3);
        assertEquals(2, plot.wave);
        assertEquals(10, foes().all().size());
    }

    @Test
    void theLastThievesRunAwayAfterTheTime() {
        open(Chapter.KNIGHT, 2);
        Spot house = plot.target();
        guard(house.x, house.y, 1);
        plot.clock = 179;
        plot.wave = 3;
        foes().put(Kind.WAX_THIEF, 1, house.x + 12, house.y, 1);
        hold(5);
        assertEquals(2, plot.act, "the last one must fall, or run away");
        assertEquals(179, plot.done);
        hold(14);
        assertEquals(2, plot.act);
        hold(3);
        assertEquals(3, plot.act);
        assertTrue(foes().all().isEmpty());
    }

    @Test
    void whoLeavesThePlaceForTenSecondsStartsAgain() {
        open(Chapter.KNIGHT, 2);
        Spot house = plot.target();
        List<Unit> group = guard(house.x, house.y, 1);
        hold(8);
        int clock = plot.clock;
        go(group, home.centreX(), home.centreY() + 4);
        hold(8);
        assertEquals(clock, plot.clock, "the time stands still");
        assertEquals(1, plot.wave);
        hold(3);
        assertEquals(List.of(0, 0, 0), List.of(plot.clock, plot.wave, plot.done));
        assertTrue(foes().all().isEmpty());
        assertTrue(plot.isSet);
    }

    @Test
    void dameHesperHitsWhoComesToHerDoor() {
        open(Chapter.KNIGHT, 2);
        Spot house = plot.target();
        guard(house.x, house.y + 1, 1);
        plot.clock = 20;
        plot.wave = 1;
        Unit near = foes().put(Kind.WAX_THIEF, house.x + 1, house.y);
        Unit far = foes().put(Kind.WAX_THIEF, house.x + 6, house.y);
        near.most = near.hp = far.most = far.hp = 10_000;
        for (Unit unit : foes().all()) unit.frozenUntil = realm.ticks() + 20 * SECOND;
        realm.units.values().removeIf(u -> u.owner == P && u.kind == Kind.SWORDSMAN);
        Unit guard = guard(house.x - 6, house.y, 1).getFirst();
        guard.frozenUntil = realm.ticks() + 20 * SECOND;
        run(4 * SECOND);
        assertTrue(near.hp < 10_000 && near.hp >= 10_000 - 3 * 14, "health " + near.hp);
        assertEquals(10_000, far.hp);
        assertTrue(realm.ticks() - house.work <= 2 * SECOND);
    }

    @Test
    void theGuardsOfTheCartComeBackOnlyWhenNobodyIsThere() {
        open(Chapter.COLD_HEARTHS, 2);
        Spot cart = plot.target();
        foes().remove(foes().all().getFirst());
        foes().all().getFirst().hp = 1;
        hold(44);
        assertEquals(2, foes().count(Kind.WAX_THIEF));
        hold(2);
        assertEquals(3, foes().count(Kind.WAX_THIEF));
        assertTrue(foes().all().stream().allMatch(u -> u.hp == u.maxHp()), "they are new");
        foes().remove(foes().all().getFirst());
        List<Unit> group = guard(cart.x + 11, cart.y, 1);
        group.getFirst().frozenUntil = realm.ticks() + 100 * SECOND;
        hold(50);
        assertEquals(2, foes().count(Kind.WAX_THIEF));
    }

    @Test
    void theCartIsFreeOnlyWithoutItsGuards() {
        open(Chapter.COLD_HEARTHS, 2);
        Spot cart = plot.target();
        foes().clear();
        run(2 * SECOND);
        assertEquals(0, plot.done);
        realm.add(P, Kind.LURKER, cart.x, cart.y);
        run(SECOND);
        assertFalse(cart.isDone, "the lurker does not count");
        guard(cart.x + 1, cart.y, 1);
        run(SECOND);
        assertTrue(cart.isDone);
    }

    @Test
    void theDropsOfWaxGoOnAndOn() {
        open(Chapter.CANDLE_LORD, 2);
        List<Unit> group = guard(0, 0, 1);
        for (int i = 1; i < 4; i++) {
            Spot drop = plot.target();
            go(group, drop.x, drop.y);
            run(SECOND);
            assertEquals(i, plot.done);
            Spot next = plot.target();
            double gap = drop.gap(next.x, next.y);
            assertTrue(gap >= 9 && gap <= 18, "gap " + gap);
        }
        go(group, plot.target().x, plot.target().y);
        run(SECOND);
        assertEquals(3, plot.act);
    }

    @Test
    void theCatRunsAwayUntilTheLastTime() {
        open(Chapter.WARMEST_PLACE, 2);
        Spot cat = plot.target();
        List<Unit> group = guard(0, 0, 1);
        for (int i = 1; i < 3; i++) {
            double x = cat.x;
            double y = cat.y;
            go(group, x + 3, y);
            run(SECOND);
            assertEquals(i, plot.done);
            assertEquals(List.of(x, y), List.of(cat.fromX, cat.fromY));
            assertTrue(cat.gap(x, y) > 8);
            assertTrue(realm.ticks() - cat.since < SECOND);
        }
        go(group, cat.x + 4, cat.y);
        for (Unit unit : group) unit.frozenUntil = realm.ticks() + 10 * SECOND;
        run(SECOND);
        assertEquals(2, plot.act, "the last time somebody must touch it");
        go(group, cat.x, cat.y);
        run(SECOND);
        assertEquals(3, plot.act);
    }

    @Test
    void oonaLosesAndGetsHerHealthAndStandsUpWithAllOfIt() {
        open(Chapter.LONG_DARK, 2);
        Walk walk = plot.walk;
        Unit thief = foes().put(Kind.WAX_THIEF, walk.x + 1, walk.y);
        thief.frozenUntil = realm.ticks() + 100 * SECOND;
        run(SECOND);
        assertEquals(96, walk.health);
        run(25 * SECOND);
        assertEquals(0, walk.health);
        assertTrue(walk.isHurt);
        foes().clear();
        List<Unit> group = guard(walk.x + 1, walk.y, 1);
        run(9 * SECOND);
        assertEquals(90, walk.health);
        assertTrue(walk.isHurt && !walk.isLed);
        run(SECOND);
        assertEquals(100, walk.health);
        assertTrue(walk.isLed);
        go(group, walk.x + 30, walk.y);
        run(SECOND);
        assertFalse(walk.isLed);
    }

    @Test
    void oonaDoesNotWalkWhileAThiefIsNear() {
        open(Chapter.LONG_DARK, 2);
        Walk walk = plot.walk;
        Unit soldier = guard(walk.x + 1, walk.y, 1).getFirst();
        run(SECOND);
        assertTrue(walk.isLed);
        Unit thief = foes().put(Kind.WAX_THIEF, walk.x - 4, walk.y);
        thief.most = thief.hp = 1_000_000;
        thief.frozenUntil = soldier.frozenUntil = realm.ticks() + 100 * SECOND;
        run(SECOND);
        int step = walk.step;
        run(3 * SECOND);
        assertFalse(walk.isLed);
        assertEquals(step, walk.step);
        assertEquals(100, walk.health, "it is not near enough to hit her");
    }

    @Test
    void theWayOfOonaIsFarFromTheTown() {
        open(Chapter.LONG_DARK, 2);
        Spot start = plot.spots.stream().filter(s -> s.prop == Prop.MEETING).findFirst().orElseThrow();
        Spot hearth = plot.spots.stream().filter(s -> s.prop == Prop.HEARTH).findFirst().orElseThrow();
        assertTrue(start.gap(hearth.x, hearth.y) >= 25, "gap " + start.gap(hearth.x, hearth.y));
        for (int tile : plot.walk.way) {
            double gap = Math.hypot(home.centreX() - tile % realm.size, home.centreY() - tile / realm.size);
            assertTrue(gap >= 24, "gap " + gap);
        }
    }

    @Test
    void theLastThievesLetOonaGoAfterSomeSeconds() {
        open(Chapter.LONG_DARK, 2);
        Walk walk = plot.walk;
        walk.step = walk.way.length;
        walk.attacks = 3;
        foes().put(Kind.WAX_THIEF, walk.x + 15, walk.y).frozenUntil = realm.ticks() + 100 * SECOND;
        run(18 * SECOND);
        assertEquals(2, plot.act);
        assertEquals(99, plot.done);
        run(3 * SECOND);
        assertEquals(3, plot.act);
        assertNotNull(lord.plot);
        assertTrue(plot.spots.stream().noneMatch(s -> s.prop == Prop.MEETING));
    }

    @ParameterizedTest
    @ValueSource(longs = {2, 3, 5})
    void aPlaceIsOnOpenGroundFarFromEverybody(long seed) {
        Realm other = new Realm(seed, Realm.SIZE, 3, Level.NORMAL);
        Site centre = other.centre(P);
        Plot story = other.lords.getFirst().plot;
        Grounds grounds = new Grounds(other, story, centre);
        for (int i = 0; i < 20; i++) {
            double[] place = grounds.find(Prop.WAX_TOWN, List.of());
            assertNotNull(place);
            assertEquals(.5, place[0] % 1);
            for (Site site : other.sites.values()) {
                double least = site.owner == P ? 6 : 3;
                assertTrue(Math.hypot(site.centreX() - place[0], site.centreY() - place[1]) >= least - 1);
            }
            for (int dx = -3; dx <= 3; dx++) assertTrue(other.nodeAt((int) place[0] + dx, (int) place[1]) == null, "a tree");
            assertTrue(grounds.isGood(new Spot(Prop.WAX_TOWN, place[0], place[1], 0)));
        }
    }

    @Test
    void aSecondPlaceIsNotBesideTheFirstOne() {
        Grounds grounds = new Grounds(realm, plot, home);
        double[] one = grounds.find(Prop.BEACON, List.of());
        Spot first = new Spot(Prop.BEACON, one[0], one[1], 0);
        for (int i = 0; i < 20; i++) {
            double[] two = grounds.find(Prop.BEACON, List.of(first));
            assertNotEquals(List.of(one[0], one[1]), List.of(two[0], two[1]));
            assertTrue(first.gap(two[0], two[1]) >= 9, "gap " + first.gap(two[0], two[1]));
        }
    }

    @Test
    void aPlaceBelowABuildingIsLost() {
        Grounds grounds = new Grounds(realm, plot, home);
        assertFalse(grounds.isGood(new Spot(Prop.BEACON, home.centreX(), home.centreY(), 0)));
    }
}
