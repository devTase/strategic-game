package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The scenarios of the events of the week. */
class FairTest extends FairScene {
    private static Map<?, ?> view(Realm realm) {
        return (Map<?, ?>) FairView.add(new HashMap<>(), realm).get("fair");
    }

    @Test
    void theFirstEventBeginsWhenTheTownCenterGetsLevel3() {
        home.level = 2;
        realm.dawn(DAY);
        run(3 * SECOND);
        assertNull(view(realm).get("event"));
        assertEquals("Events begin with a town center of level 3.", FairView.rules().get("early"));
        home.level = 3;
        run(SECOND);
        Map<?, ?> view = view(realm);
        assertEquals(Jubilee.TABLE, view.get("event"));
        assertEquals("The Long Table", Jubilee.TABLE.label);
        assertEquals(7, view.get("days"));
        assertEquals(0, view.get("points"));
        assertEquals(List.of(50, 150, 300, 500, 750, 1000), Fairs.STEPS.stream().map(Fairs.Goal::points).toList());
        assertEquals(3, fair().toys.size());
        for (Toy toy : fair().toys) {
            assertEquals(Jubilee.TABLE, toy.event);
            assertTrue(lord.known.has(toy.x, toy.y));
            double gap = Math.hypot(toy.x + .5 - home.centreX(), toy.y + .5 - home.centreY());
            assertTrue(gap >= 10 && gap <= 30, "gap " + gap);
        }
        assertTrue(news().contains("A new event begins: The Long Table."));
    }

    @Test
    void aTownThatHasFallenHasNoEvent() {
        begin(Jubilee.TABLE);
        assertFalse(((List<?>) view(realm).get("toys")).isEmpty());
        fair().played.add(new Toy.Played(1, 1, Jubilee.TABLE, 0, 0, true, 0, 20, 0));
        fair().farewell = new Fair.Farewell(1, Jubilee.TABLE, 1, 21, 100, 5, false, false);
        Map<?, ?> before = view(realm);
        assertNotNull(before.get("farewell"));
        assertFalse(((List<?>) before.get("played")).isEmpty());
        assertTrue(before.containsKey("points"));
        lord.isFallen = true;
        Map<?, ?> view = view(realm);
        assertFalse(view.containsKey("points"));
        assertNull(view.get("event"));
        assertNull(view.get("farewell"));
        assertEquals(List.of(), view.get("toys"));
        assertEquals(List.of(), view.get("played"));
    }

    @Test
    void onlyTheWorkOfTheEventGivesPoints() {
        begin(Jubilee.TABLE);
        lord.did(Duty.FOOD, 250);
        lord.did(Duty.GOLD, 300);
        for (int i = 0; i < 5; i++) new Battle(realm).hit(realm.add(Realm.WILD, Kind.WOLF, home.centreX() + 8, home.centreY()), 1000, null, P, home.id);
        assertEquals(5, lord.deeds[Duty.FIGHT.ordinal()]);
        run(SECOND);
        assertEquals(8, fair().points);
    }

    @Test
    void theThirdPullBringsAStubbornTurnipOutOfTheGroundOneTime() {
        begin(Jubilee.TABLE);
        Toy turnip = new Toy(90, Jubilee.TABLE, home.x + 12, home.y, false, realm.ticks());
        fair().toys.set(0, turnip);
        List<Toy> others = List.copyOf(fair().toys.subList(1, 3));
        touch(turnip, 0);
        touch(turnip, 0);
        assertEquals(0, fair().points);
        assertEquals(200, stock(Stuff.FOOD));
        touch(turnip, 0);
        assertEquals(15, fair().points);
        assertEquals(230, stock(Stuff.FOOD));
        assertEquals(others, fair().toys);
        assertEquals("This is not here any more.", order(new FairOrder.Touch(90, 0)).text());
        assertEquals(15, fair().points);
    }

    @Test
    void thePlayerTakesThePrizeOfAStepWithExactlyEnoughPoints() {
        begin(Jubilee.TABLE);
        fair().points = 150;
        fair().taken[0] = true;
        lord.gems = 40;
        assertEquals("You need 150 more points.", take(3).text());
        assertTrue(take(2).ok());
        assertEquals(50, lord.gems);
        assertEquals("You have this prize already.", take(2).text());
        assertEquals(50, lord.gems);
        assertEquals(List.of(1, 1, 0, 0, 0, 0), view(realm).get("taken"));
    }

    @Test
    void halfAnHourOn4OfThe7DaysGivesAllPrizesOfTheSteps() {
        begin(Jubilee.TABLE);
        Steward steward = new Steward(realm);
        for (int visit = 0; visit < 4; visit++) {
            realm.dawn(DAY + visit * 2);
            int games = fair().lastPlayed;
            for (int minute = 0; minute < 30; minute++) {
                steward.play(60 * SECOND);
                while (!fair().toys.isEmpty() && fair().lastPlayed < games + 10) touch(toy(), 0);
            }
            assertEquals(10, fair().lastPlayed - games);
            for (int i = 0; i < 3; i++) {
                Errand errand = lord.errands.get(i);
                lord.deeds[errand.duty().ordinal()] = errand.from() + errand.amount();
                assertTrue(realm.execute(P, new Order.Claim(i)).ok());
            }
        }
        run(SECOND);
        assertTrue(fair().points >= 1000, "points " + fair().points);
        for (int step = 1; step <= 6; step++) assertTrue(take(step).ok());
        assertEquals(List.of(Jubilee.TABLE), view(realm).get("frames"));
        assertEquals(1, lord.decor.stored(Ornament.FEAST_TABLE));
        assertEquals("Wheat Wreath", Jubilee.TABLE.frame);
        assertEquals("Feast Table", Jubilee.TABLE.ornament.label);
    }

    @Test
    void aFrameThatThePlayerAlreadyHasBecomes20Gems() {
        begin(Jubilee.TABLE);
        fair().points = 1000;
        fair().frames.add(Jubilee.TABLE);
        lord.gems = 100;
        lord.prizes.clear();
        int chests = lord.prize;
        assertTrue(take(6).ok());
        List<Prize> prizes = lord.prizes.stream().filter(p -> p.number() > chests).toList();
        assertEquals(2, prizes.size());
        Prize chest = prizes.getFirst();
        assertEquals("Wheat Wreath", prizes.getLast().title());
        assertEquals(120 + chest.gems(), lord.gems);
        assertEquals(List.of(Jubilee.TABLE), List.copyOf(fair().frames));
        assertEquals(1, lord.decor.stored(Ornament.FEAST_TABLE));
    }

    @Test
    void theEndOfAnEventGivesTheForgottenPrizesAndThePrizeOfThePlace() {
        Realm world = new Realm(7, Realm.WORLD, 24, Level.EASY);
        Lord me = world.lords.getFirst();
        world.lookout.explore(me, (int) world.centre(P).centreX(), (int) world.centre(P).centreY(), 50);
        world.centre(P).level = 3;
        world.dawn(DAY);
        for (int i = 0; i < SECOND; i++) world.advance();
        for (int day = 1; day < 7; day++) world.dawn(DAY + day);
        Fair fair = me.fair;
        fair.points = 860;
        me.gems = 100;
        for (int step = 0; step < 4; step++) fair.taken[step] = true;
        assertEquals(9, fair.standings.places(world, 860).stream().filter(p -> p.points() > 860).count());
        assertEquals(1, view(world).get("days"));
        world.dawn(DAY + 7);
        assertEquals(135, me.gems);
        assertTrue(fair.frames.isEmpty());
        Map<?, ?> view = view(world);
        assertEquals(Jubilee.MILESTONE, view.get("event"));
        assertEquals(7, view.get("days"));
        assertEquals(0, view.get("points"));
        assertEquals(List.of(1, Jubilee.TABLE, 10, 21, 860, 15, false, false), view.get("farewell"));
        List<Standings.Place> places = fair.standings.places(world, 0);
        assertEquals(21, places.size());
        assertTrue(places.stream().allMatch(p -> p.points() == 0));
        assertEquals(3, fair.toys.size());
        assertTrue(fair.toys.stream().allMatch(t -> t.event == Jubilee.MILESTONE));
    }

    @Test
    void theOtherTownsGetPointsInTheTableAndStayTheSameThemselves() {
        Realm with = new Realm(7, Realm.WORLD, 24, Level.NORMAL);
        Realm without = new Realm(7, Realm.WORLD, 24, Level.NORMAL);
        Lord me = with.lords.getFirst();
        for (Realm realm : List.of(with, without)) realm.dawn(DAY);
        with.centre(P).level = 3;
        for (Realm realm : List.of(with, without)) for (int i = 0; i < SECOND; i++) realm.advance();
        with.centre(P).level = 1;
        assertNull(without.lords.getFirst().fair.event);
        assertEquals(Jubilee.TABLE, me.fair.event);
        for (int day = 0; day < 3; day++) {
            for (Realm realm : List.of(with, without)) realm.dawn(DAY + day);
            for (int i = 0; i < 10 * 60 * SECOND; i++) {
                with.advance();
                without.advance();
            }
            assertEquals(others(without), others(with), "after day " + day);
        }
        List<Standings.Place> places = me.fair.standings.places(with, me.fair.points);
        assertEquals(21, places.size());
        assertEquals(P, places.getLast().town());
        assertEquals(0, places.getLast().points());
        assertEquals(20, new HashSet<>(places.subList(0, 20).stream().map(Standings.Place::town).toList()).size());
        assertTrue(places.subList(0, 20).stream().allMatch(p -> p.points() > 0));
    }

    private static String others(Realm realm) {
        StringBuilder all = new StringBuilder();
        for (Lord lord : realm.lords.subList(1, realm.lords.size())) all.append(lord.age).append(Arrays.toString(lord.stock)).append(realm.people(lord.id)).append(' ');
        for (Unit unit : realm.units.values()) all.append(unit.id).append(unit.kind).append(unit.x).append(',').append(unit.y).append(' ').append(unit.hp);
        for (Site site : realm.sites.values()) if (site.owner != P) all.append(site.id).append(site.structure).append(site.hp());
        return all.toString();
    }

    @Test
    void aPlayerWhoWasAwayFor30DaysFindsANewEventFromItsFirstDay() {
        begin(Jubilee.LANCE);
        realm.dawn(DAY + 2);
        lord.gems = 100;
        realm.rest(30 * 24 * 3600);
        realm.dawn(DAY + 32);
        run(SECOND);
        assertEquals(100, lord.gems);
        assertEquals(Jubilee.TABLE, fair().event);
        assertEquals(7, view(realm).get("days"));
        assertEquals(0, fair().points);
        assertNull(view(realm).get("farewell"));
        assertEquals(1, news().stream().filter(n -> n.equals("A new event begins: The Long Table.")).count());
    }

    @Test
    void aSaveFromBeforeTheEventsOpensWithItsFirstEvent() throws IOException, ClassNotFoundException {
        Realm old;
        try (ObjectInputStream in = new ObjectInputStream(new GZIPInputStream(open()))) {
            old = (Realm) in.readObject();
        }
        Lord me = old.lords.getFirst();
        assertNull(me.fair.event);
        old.centre(P).level = 4;
        me.deeds[Duty.FOOD.ordinal()] = 5000;
        long today = Math.max(DAY, me.day);
        old.dawn(today);
        me.chronicle.fame = 320;
        me.chronicle.from = today - 16;
        List<Object> before = List.of(me.heroes.size(), me.gems, old.census.sites(P).size(), me.name(), Persona.view(me));
        int days = Sagas.daysLeft(me);
        for (int i = 0; i < SECOND; i++) old.advance();
        assertEquals(Jubilee.TABLE, me.fair.event);
        assertEquals(7, view(old).get("days"));
        assertEquals(0, me.fair.points);
        assertEquals(12, days);
        assertEquals(12, Sagas.daysLeft(me));
        assertEquals(320, me.chronicle.fame);
        assertEquals(before, List.of(me.heroes.size(), me.gems, old.census.sites(P).size(), me.name(), Persona.view(me)));
    }

    private static InputStream open() {
        return FairTest.class.getResourceAsStream("/saves/realm-before-conquest.sav.gz");
    }

    // --- More rules

    @ParameterizedTest
    @EnumSource(Jubilee.class)
    void eachWayOfWorkGivesItsPoints(Jubilee event) {
        begin(event);
        for (Jubilee.Way way : event.ways) {
            int before = fair().points;
            fair().did(way.merit(), way.share(lord) - 1);
            run(SECOND);
            assertEquals(before, fair().points, way.merit() + " with one less");
            fair().did(way.merit(), 1 + way.share(lord));
            run(SECOND);
            assertEquals(before + 2 * way.points(), fair().points, way.merit().name());
        }
    }

    @Test
    void theEventsComeOneAfterTheOther() {
        begin(Jubilee.TABLE);
        for (int i = 1; i <= 6; i++) {
            realm.dawn(DAY + i * 7 - 1);
            assertEquals(Jubilee.values()[i - 1], fair().event);
            realm.dawn(DAY + i * 7);
            assertEquals(Jubilee.values()[i % 6], fair().event);
        }
    }
}
