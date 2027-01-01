package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The six toys of the events: each game, its limits and its points. */
class ToysTest extends FairScene {
    /** A toy of this event beside the town. */
    private Toy set(Jubilee event, boolean isLucky) {
        begin(event);
        Toy toy = new Toy(90, event, home.x + 12, home.y, isLucky, realm.ticks());
        fair().toys.set(0, toy);
        return toy;
    }

    private void assertEnd(boolean isFine, int spot, int points) {
        assertEquals(isFine, last().isFine());
        assertEquals(spot, last().spot());
        assertEquals(points, last().points());
        assertEquals(points, fair().points);
        assertEquals(30, last().loot());
    }

    private Toys toys() {
        return new Toys(realm, lord);
    }

    // --- Turnip

    @Test
    void aGoldenTurnipGivesFiveMorePoints() {
        Toy turnip = set(Jubilee.TABLE, true);
        for (int i = 0; i < 3; i++) touch(turnip, 0);
        assertEnd(true, 0, 20);
    }

    @Test
    void oneOfFiveToysIsLucky() {
        begin(Jubilee.TABLE);
        int lucky = 0;
        for (int i = 0; i < 500; i++) {
            if (toy().isLucky) lucky++;
            fair().toys.removeFirst();
            fair().isFresh = true;
            toys().check();
        }
        assertTrue(lucky > 70 && lucky < 130, "lucky " + lucky);
    }

    // --- Signpost

    @ParameterizedTest
    @CsvSource({"-20, 3, 0", "3, -20, 1", "20, 3, 2", "3, 20, 3"})
    void theSignpostIsRightWhenItPointsToTheTown(int dx, int dy, int quarter) {
        Toy post = set(Jubilee.MILESTONE, false);
        post.x = (int) home.centreX() + dx;
        post.y = (int) home.centreY() + dy;
        assertEquals(quarter, toys().home(post.x, post.y));
        post.turn = (quarter + 2) % 4;
        touch(post, 0);
        assertEquals((quarter + 3) % 4, post.turn);
        assertEquals(0, fair().points);
        touch(post, 0);
        assertEnd(false, 0, 15);
    }

    @Test
    void aNewSignpostPointsTheWrongWayAndStandsFarFromTheTown() {
        begin(Jubilee.MILESTONE);
        Set<Integer> turns = new HashSet<>();
        for (int i = 0; i < 60; i++) {
            Toy post = toy();
            int wrong = Math.floorMod(post.turn - toys().home(post.x, post.y), 4);
            assertNotEquals(0, wrong);
            turns.add(wrong);
            double gap = Math.hypot(post.x + .5 - home.centreX(), post.y + .5 - home.centreY());
            assertTrue(gap >= 20 && gap <= 45, "gap " + gap);
            fair().toys.removeFirst();
            fair().isFresh = true;
            toys().check();
        }
        assertEquals(Set.of(1, 2, 3), turns);
    }

    // --- Stone

    @ParameterizedTest
    @CsvSource({"0, true, 0", "2, true, 25", "3, false, 37", "12, false, 100", "23, true, 25", "25, true, 0", "27, true, -25", "28, false, -37", "50, true, 0"})
    void theStoneFallsWhereItIs(int ticks, boolean isFine, int spot) {
        Toy stone = set(Jubilee.HAMMER, false);
        stone.at = realm.ticks() - ticks;
        touch(stone, 0);
        assertEnd(isFine, spot, isFine ? 20 : 15);
    }

    // --- Stag

    @Test
    void theTracksGoToTheStag() {
        Toy tracks = set(Jubilee.HORNS, false);
        for (int i = 1; i <= 3; i++) {
            int x = tracks.x;
            int y = tracks.y;
            touch(tracks, 0);
            assertEquals(i, tracks.step);
            assertEquals(i == 3, Toys.isStag(tracks));
            double way = Math.hypot((double) tracks.x - x, (double) tracks.y - y);
            assertTrue(i == 3 ? way >= 1 && way <= 6 : way >= 4 && way <= 13, "way " + way);
            assertEquals(List.of(x, y), tracks.trail.subList(i * 2 - 2, i * 2));
        }
        assertEquals(0, fair().points);
        touch(tracks, 0);
        assertEnd(true, 0, 20);
    }

    @Test
    void theStagLooksForFiveSecondsAndThenItGoes() {
        Toy stag = set(Jubilee.HORNS, false);
        for (int i = 0; i < 3; i++) touch(stag, 0);
        int from = stag.at;
        while (realm.ticks() < from + 49) realm.advance();
        assertTrue(fair().toys.contains(stag));
        waitFor(() -> !fair().toys.contains(stag));
        assertTrue(realm.ticks() - from <= 50 + SECOND, "after " + (realm.ticks() - from));
        assertEnd(false, 0, 15);
        assertFalse(order(new FairOrder.Touch(90, 0)).ok());
    }

    @Test
    void aTouchThatComesTooLateDoesNotGreetTheStag() {
        Toy stag = set(Jubilee.HORNS, false);
        for (int i = 0; i < 3; i++) touch(stag, 0);
        stag.at = realm.ticks() - 50;
        assertEquals("The stag is gone.", order(new FairOrder.Touch(90, 0)).text());
        stag.at = realm.ticks() - 49;
        touch(stag, 0);
        assertEnd(true, 0, 20);
    }

    // --- Cups

    @Test
    void theRingGoesWithItsCup() {
        assertEquals(0, Toys.ring(List.of(0)));
        assertEquals(1, Toys.ring(List.of(0, 0)));
        assertEquals(0, Toys.ring(List.of(0, 1)));
        assertEquals(2, Toys.ring(List.of(0, 2)));
        assertEquals(0, Toys.ring(List.of(1, 0)));
        assertEquals(2, Toys.ring(List.of(1, 1)));
        assertEquals(1, Toys.ring(List.of(1, 2)));
        assertEquals(1, Toys.ring(List.of(2, 1)));
        assertEquals(0, Toys.ring(List.of(1, 1, 2)));
    }

    @ParameterizedTest
    @CsvSource({"0, true", "1, false", "2, false"})
    void thePlayerMustFindTheRing(int away, boolean isFine) {
        Toy cups = set(Jubilee.LANTERNS, false);
        touch(cups, 2);
        assertEquals(7, cups.moves.size());
        for (int i = 2; i < 7; i++) assertNotEquals(cups.moves.get(i - 1), cups.moves.get(i), "the same change two times does nothing");
        int ring = Toys.ring(cups.moves);
        assertEquals("There are only three cups.", order(new FairOrder.Touch(90, 3)).text());
        assertEquals("There are only three cups.", order(new FairOrder.Touch(90, -1)).text());
        assertEquals(0, fair().points);
        touch(cups, (ring + away) % 3);
        assertEnd(isFine, ring, isFine ? 20 : 15);
    }

    // --- Knight

    private Toy knight() {
        Toy knight = set(Jubilee.LANCE, false);
        knight.moves.addAll(List.of(0, 1, 2));
        return knight;
    }

    private void hit(Toy knight, int ticks, int side) {
        knight.at = realm.ticks() - ticks;
        touch(knight, side);
    }

    @Test
    void threeOpenHitsGiveAllPoints() {
        Toy knight = knight();
        hit(knight, 5, 1);
        hit(knight, 20, 2);
        hit(knight, 40, 0);
        assertEnd(true, 0, 20);
    }

    @Test
    void theShieldStopsAHitAndTheKnightStillFalls() {
        Toy knight = knight();
        hit(knight, 15, 0);
        assertEquals(0, knight.step);
        hit(knight, 16, 0);
        hit(knight, 32, 1);
        assertEquals(2, knight.step);
        hit(knight, 47, 1);
        assertEnd(false, 1, 15);
    }

    @ParameterizedTest
    @CsvSource({"16, 1, 1", "18, 1, 1", "19, 1, 0", "31, 1, 0", "32, 1, 1", "47, 2, 0", "48, 0, 1", "51, 0, 0"})
    void theShieldNeedsThreeTicksToStopAHit(int ticks, int side, int hits) {
        Toy knight = knight();
        hit(knight, ticks, side);
        assertEquals(hits, knight.step);
        assertEquals(hits == 0, knight.isStopped);
    }

    @Test
    void theKnightHasThreeSidesAndMovesHisShield() {
        begin(Jubilee.LANCE);
        assertEquals("The knight has no such side.", order(new FairOrder.Touch(toy().id, 3)).text());
        assertEquals("The knight has no such side.", order(new FairOrder.Touch(toy().id, -1)).text());
        for (Toy knight : fair().toys) {
            assertEquals(12, knight.moves.size());
            for (int i = 1; i < 12; i++) assertNotEquals(knight.moves.get(i - 1), knight.moves.get(i));
            assertTrue(knight.moves.stream().allMatch(s -> s >= 0 && s < 3));
        }
    }

    // --- All of them

    @ParameterizedTest
    @EnumSource(Jubilee.class)
    void eachToyGivesItsResourceAndMoreInALaterAge(Jubilee event) {
        Toy toy = set(event, false);
        if (event == Jubilee.LANCE) toy.moves.add(0);
        lord.age = Age.values()[2];
        int loot = Merchant.scaled(lord, 30);
        assertTrue(loot > 30);
        double before = stock(event.stuff);
        for (int i = 0; i < 40 && fair().points == 0; i++) order(new FairOrder.Touch(90, i % 3));
        assertEquals(before + loot, stock(event.stuff), .001);
        assertEquals(loot, last().loot());
        assertEquals(Map.of(Jubilee.TABLE, Stuff.FOOD, Jubilee.MILESTONE, Stuff.WOOD, Jubilee.HAMMER, Stuff.STONE, Jubilee.HORNS, Stuff.FOOD, Jubilee.LANTERNS, Stuff.GOLD, Jubilee.LANCE, Stuff.GOLD).get(event), event.stuff);
    }

    @Test
    void aMissingToyComesAfterTwoAndAHalfMinutes() {
        begin(Jubilee.TABLE);
        run(1000);
        fair().toys.removeFirst();
        fair().toys.removeFirst();
        int from = realm.ticks();
        waitFor(() -> fair().toys.size() == 2);
        assertTrue(realm.ticks() - from >= 1480 && realm.ticks() - from <= 1510, "after " + (realm.ticks() - from));
        int second = realm.ticks();
        waitFor(() -> fair().toys.size() == 3);
        assertEquals(1500, realm.ticks() - second);
        run(2000);
        assertEquals(3, fair().toys.size());
    }

    @Test
    void aNewDayBringsAllThreeToysAtOnce() {
        begin(Jubilee.TABLE);
        run(SECOND);
        fair().toys.clear();
        realm.dawn(DAY);
        run(SECOND);
        assertEquals(0, fair().toys.size(), "the same day");
        realm.dawn(DAY + 1);
        run(SECOND);
        assertEquals(3, fair().toys.size());
        assertEquals(3, fair().toys.stream().map(t -> t.id).distinct().count());
    }

    @Test
    void theToysStandApartOnOpenLand() {
        begin(Jubilee.TABLE);
        for (int i = 0; i < 100; i++) {
            for (Toy one : fair().toys) {
                assertTrue(lord.known.has(one.x, one.y));
                for (int y = one.y - 1; y <= one.y + 1; y++) for (int x = one.x - 1; x <= one.x + 1; x++) assertTrue(realm.terrain(x, y).canBuild && realm.nodeAt(x, y) == null && realm.siteAt(x, y) == null);
                for (Toy two : fair().toys) assertTrue(one == two || Math.hypot((double) one.x - two.x, (double) one.y - two.y) >= 6);
            }
            fair().toys.clear();
            fair().isFresh = true;
            toys().check();
        }
    }

    @Test
    void withoutKnownLandThereIsNoToy() {
        begin(Jubilee.MILESTONE);
        fair().toys.clear();
        lord.known = new Sight(realm.size);
        fair().isFresh = true;
        run(3 * SECOND);
        assertEquals(0, fair().toys.size());
        know();
        run(SECOND);
        assertEquals(3, fair().toys.size());
    }

    @Test
    void aToyGoesAwayFromANewBuildingAndKeepsItsSteps() {
        begin(Jubilee.TABLE);
        Toy turnip = toy();
        touch(turnip, 0);
        touch(turnip, 0);
        int x = turnip.x;
        int y = turnip.y;
        realm.raise(P, Structure.HOUSE, x, y);
        run(SECOND);
        assertTrue(turnip.x != x || turnip.y != y);
        assertEquals(2, turnip.step);
        touch(turnip, 0);
        assertEquals(1, fair().lastPlayed);
    }

    @Test
    void thePageHearsAboutTheLastSixGames() {
        begin(Jubilee.TABLE);
        for (int i = 0; i < 8; i++) {
            fair().toys.add(new Toy(100 + i, Jubilee.TABLE, home.x + 12, home.y, false, 0));
            for (int pull = 0; pull < 3; pull++) assertTrue(order(new FairOrder.Touch(100 + i, 0)).ok());
        }
        assertEquals(List.of(3, 4, 5, 6, 7, 8), fair().played.stream().map(Toy.Played::number).toList());
        assertEquals(107, last().toy());
    }
}
