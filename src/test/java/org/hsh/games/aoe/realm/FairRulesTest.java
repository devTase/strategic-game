package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** The limits of the events: what counts, the table, the prizes, and a town that goes to a different land. */
class FairRulesTest extends FairScene {
    private static Map<?, ?> view(Realm realm) {
        return (Map<?, ?>) FairView.add(new HashMap<>(), realm).get("fair");
    }

    private int open(Merit merit) {
        return fair().open[merit.ordinal()];
    }

    private Unit beside(int owner, Kind kind) {
        return realm.add(owner, kind, home.centreX() + 8, home.centreY());
    }

    private void defeat(Unit enemy, int by) {
        new Battle(realm).hit(enemy, 100_000, null, by, home.id);
    }

    // --- What counts

    @Test
    void theWildGivesPointsAndADeerIsNoEnemy() {
        begin(Jubilee.HORNS);
        defeat(beside(Realm.WILD, Kind.WOLF), P);
        defeat(beside(Realm.WILD, Kind.DEER), P);
        assertEquals(1, open(Merit.WILD));
        assertEquals(1, open(Merit.DEER));
        defeat(beside(Realm.WILD, Kind.WOLF), Realm.WILD);
        assertEquals(1, open(Merit.WILD));
        run(SECOND);
        assertEquals(8, fair().points);
    }

    @ParameterizedTest
    @CsvSource({"4, 96, 0", "5, 95, 1", "50, 50, 1", "0, 100, 0"})
    void aBossCountsForWhoDidAPartOfTheWork(int mine, int others, int bosses) {
        begin(Jubilee.HORNS);
        Unit boss = beside(Realm.WILD, Boss.values()[0].kind);
        boss.harm(P, mine);
        boss.harm(1, others);
        Fairs.hunt(realm, Realm.WILD, boss);
        assertEquals(bosses, open(Merit.BOSS));
        assertEquals(0, open(Merit.WILD));
    }

    @Test
    void anEnemyOfADifferentTownIsNotWild() {
        begin(Jubilee.HORNS);
        Unit own = beside(P, Kind.WOLF);
        Fairs.hunt(realm, P, own);
        assertEquals(0, open(Merit.WILD));
    }

    @Test
    void newLandCountsWhenSomebodySeesIt() {
        begin(Jubilee.MILESTONE);
        run(2 * SECOND);
        int before = open(Merit.LAND);
        realm.lookout.explore(lord, (int) home.centreX() + 75, (int) home.centreY(), 8);
        assertEquals(before, open(Merit.LAND), "a story shows this land");
        Unit scout = realm.add(P, Kind.SCOUT, home.centreX(), home.centreY());
        lord.known = new Sight(realm.size);
        scout.x += .01;
        run(2 * SECOND);
        int found = open(Merit.LAND) + 100 * fair().points - before;
        assertTrue(found > 100, "found " + found);
    }

    @Test
    void aLevelAndALoadCount() {
        begin(Jubilee.HAMMER);
        realm.upgrades.finish(home);
        assertEquals(1, open(Merit.LEVEL));
        Unit cart = beside(P, Kind.CART);
        cart.load = Stuff.GOLD;
        cart.amount = 10;
        realm.caravans.unload(cart);
        assertEquals(1, open(Merit.LOAD));
    }

    @Test
    void anAdminGetsNoPointsForWhatIsFree() {
        begin(Jubilee.HAMMER);
        run(SECOND);
        int points = fair().points;
        int[] open = fair().open.clone();
        Admin.refill(realm);
        assertTrue(Admin.complete(realm).ok());
        assertTrue(Admin.levy(realm, Kind.SPEARMAN).ok());
        assertArrayEquals(open, fair().open);
        assertEquals(points, fair().points);
    }

    @Test
    void whatTheTownDoesWithoutThePlayerGivesNoPoints() {
        begin(Jubilee.TABLE);
        int[] open = fair().open.clone();
        realm.rest(8 * 3600);
        lord.did(Duty.FOOD, 5000);
        assertArrayEquals(open, fair().open);
        run(SECOND);
        lord.did(Duty.FOOD, 100);
        run(SECOND);
        assertEquals(4, fair().points);
    }

    @Test
    void aTaskOfTheDayGives20Points() {
        begin(Jubilee.LANCE);
        Errand errand = lord.errands.getFirst();
        lord.deeds[errand.duty().ordinal()] = errand.from() + errand.amount();
        assertTrue(realm.execute(P, new Order.Claim(0)).ok());
        assertEquals(20, fair().points);
        fair().event = null;
        Fairs.earn(lord, 20);
        assertEquals(20, fair().points, "there is no event");
    }

    @Test
    void aLaterAgeNeedsMoreOfAResourceAndNotMoreBuildings() {
        begin(Jubilee.HAMMER);
        lord.age = Age.values()[3];
        Jubilee.Way build = Jubilee.HAMMER.ways.getFirst();
        Jubilee.Way stone = Jubilee.HAMMER.ways.get(2);
        assertEquals(1, build.share(lord));
        assertEquals(Merchant.scaled(lord, 50), stone.share(lord));
        assertTrue(stone.share(lord) > 50);
    }

    @Test
    void beforeTheFirstEventNothingCounts() {
        home.level = 2;
        realm.dawn(DAY);
        lord.did(Duty.FOOD, 500);
        run(SECOND);
        assertEquals(0, open(Merit.FOOD));
        String early = "Events begin with a town center of level 3.";
        assertEquals(early, take(1).text());
        assertEquals(early, order(new FairOrder.Touch(1, 0)).text());
    }

    // --- Prizes

    @Test
    void theStepsGiveTheirPrizes() {
        begin(Jubilee.TABLE);
        fair().points = 1000;
        lord.gems = 0;
        double food = stock(Stuff.FOOD);
        assertTrue(take(1).ok());
        assertTrue(stock(Stuff.FOOD) > food);
        assertTrue(take(5).ok());
        assertEquals(20, lord.gems);
        int prizes = lord.prize;
        assertTrue(take(3).ok());
        assertEquals(prizes + 1, lord.prize);
        assertEquals("There is no such step.", take(0).text());
        assertEquals("There is no such step.", take(7).text());
        assertTrue(fair().frames.isEmpty());
        assertTrue(take(6).ok());
        assertEquals(List.of(Jubilee.TABLE), List.copyOf(fair().frames));
        assertEquals(1, lord.decor.stored(Ornament.FEAST_TABLE));
    }

    @Test
    void thePlayerHearsAboutEachStepOneTime() {
        begin(Jubilee.TABLE);
        fair().points = 49;
        run(SECOND);
        assertEquals(0, heard());
        fair().points = 50;
        run(3 * SECOND);
        assertEquals(1, heard());
        fair().points = 300;
        run(SECOND);
        assertEquals(2, heard());
    }

    @Test
    void aSecondOrnamentOfAnEventBecomesGems() {
        begin(Jubilee.LANCE);
        assertTrue(Ornaments.give(realm, lord, Ornament.TROPHY_OF_LANCES));
        fair().points = 1000;
        lord.gems = 0;
        int chests = lord.prize;
        assertTrue(take(6).ok());
        List<Prize> prizes = lord.prizes.stream().filter(p -> p.number() > chests).toList();
        assertEquals("Trophy of Lances", prizes.getLast().title());
        assertEquals(20 + prizes.getFirst().gems(), lord.gems);
        assertEquals(1, lord.decor.stored(Ornament.TROPHY_OF_LANCES));
    }

    @Test
    void eachEventHasItsOwnOrnamentFromFarAway() {
        assertEquals(6, Arrays.stream(Jubilee.values()).map(j -> j.ornament).distinct().count());
        for (Jubilee event : Jubilee.values()) {
            assertEquals(Ornament.Group.AFAR, event.ornament.group);
            assertTrue(event.ornament.origin.text().endsWith(event.label), event.label);
        }
    }

    @Test
    void aToyLeavesTheOrnamentsFree() {
        begin(Jubilee.TABLE);
        Toy toy = fair().toys.getFirst();
        int x = toy.x;
        int y = toy.y;
        lord.decor.pieces.add(new Piece(lord.decor.nextId(), Ornament.FLOWER_BED, x, y));
        lord.decor.changed(realm);
        run(SECOND);
        assertTrue(toy.x != x || toy.y != y);
    }

    private long heard() {
        return news().stream().filter("A new prize waits in the event."::equals).count();
    }

    @ParameterizedTest
    @CsvSource({"1, 40, true, true", "2, 25, true, false", "3, 25, true, false", "4, 15, false, false", "10, 15, false, false", "11, 5, false, false", "21, 5, false, false"})
    void thePrizeForThePlace(int place, int gems, boolean hasChest, boolean isRoyal) {
        Fairs.Cup cup = Fairs.cup(place, 50);
        assertEquals(List.of(gems, hasChest, isRoyal), List.of(cup.gems(), cup.hasChest(), cup.isRoyal()));
        assertEquals(0, Fairs.cup(place, 49).gems());
        assertFalse(Fairs.cup(place, 49).hasChest());
    }

    @Test
    void theWinnerGetsARoyalChestAndSeesTheEndUntilItCloses() {
        begin(Jubilee.LANTERNS);
        fair().points = 200;
        Arrays.fill(fair().taken, true);
        lord.gems = 0;
        int prizes = lord.prize;
        realm.dawn(DAY + 7);
        assertEquals(prizes + 1, lord.prize);
        assertTrue(lord.gems >= 40);
        assertEquals(List.of(1, Jubilee.LANTERNS, 1, 1, 200, 40, true, true), view(realm).get("farewell"));
        assertTrue(order(new FairOrder.Close()).ok());
        assertNull(view(realm).get("farewell"));
    }

    @Test
    void workOfTheLastMinutesStillCounts() {
        begin(Jubilee.TABLE);
        lord.did(Duty.FOOD, 100);
        realm.dawn(DAY + 7);
        assertEquals(4, fair().farewell.points());
        assertEquals(0, fair().points);
        assertEquals(0, open(Merit.FOOD));
    }

    @Test
    void thePlayerWearsOnlyHisOwnFrames() {
        begin(Jubilee.TABLE);
        assertEquals("You do not have this frame yet.", order(new FairOrder.Wear(Jubilee.HORNS)).text());
        fair().frames.add(Jubilee.HORNS);
        assertTrue(order(new FairOrder.Wear(Jubilee.HORNS)).ok());
        assertEquals(Jubilee.HORNS, view(realm).get("frame"));
        assertTrue(order(new FairOrder.Wear(null)).ok());
        assertNull(view(realm).get("frame"));
    }

    // --- The days

    @Test
    void aClockThatGoesBackTakesNothingAndDoesNotMakeTheEventLonger() {
        begin(Jubilee.TABLE);
        realm.dawn(DAY + 3);
        fair().points = 70;
        realm.dawn(DAY - 5);
        assertEquals(Jubilee.TABLE, fair().event);
        assertEquals(70, fair().points);
        assertEquals(7, view(realm).get("days"));
        realm.dawn(DAY + 2);
        assertEquals(Jubilee.MILESTONE, fair().event);
    }

    @Test
    void theLastDayIsTheSeventh() {
        begin(Jubilee.TABLE);
        for (int day = 0; day < 7; day++) {
            realm.dawn(DAY + day);
            assertEquals(7 - day, view(realm).get("days"));
            assertEquals(Jubilee.TABLE, fair().event);
        }
    }

    // --- The table

    private Realm towns(int rivals) {
        Realm towns = new Realm(7, Realm.SIZE, rivals, Level.EASY);
        towns.centre(P).level = 3;
        towns.dawn(DAY);
        for (int i = 0; i < SECOND; i++) towns.advance();
        return towns;
    }

    @Test
    void theOtherTownsHaveEqualGapsAtTheEnd() {
        Realm towns = towns(3);
        Standings table = towns.lords.getFirst().fair.standings;
        assertEquals(List.of(0, 0, 0, 0), points(towns, table));
        table.grow(3);
        List<Integer> middle = points(towns, table);
        table.grow(1);
        assertEquals(middle, points(towns, table), "a day does not go back");
        table.grow(6);
        assertEquals(List.of(1480, 815, 150, 0), points(towns, table));
        table.grow(60);
        assertEquals(List.of(1480, 815, 150, 0), points(towns, table));
        for (int i = 0; i < 3; i++) assertTrue(middle.get(i) > 0 && middle.get(i) < 1480);
    }

    private static List<Integer> points(Realm towns, Standings table) {
        return table.places(towns, 0).stream().map(Standings.Place::points).toList();
    }

    @Test
    void withTheSamePointsThePlayerIsInFront() {
        Realm towns = towns(3);
        Standings table = towns.lords.getFirst().fair.standings;
        table.grow(6);
        assertEquals(1, table.place(towns, 1480));
        assertEquals(2, table.place(towns, 1479));
        assertEquals(3, table.place(towns, 150));
        assertEquals(4, table.place(towns, 149));
    }

    @Test
    void aTownThatFallsLeavesTheTable() {
        Realm towns = towns(3);
        Standings table = towns.lords.getFirst().fair.standings;
        towns.lords.get(2).isFallen = true;
        assertEquals(3, table.places(towns, 0).size());
        assertTrue(table.places(towns, 0).stream().noneMatch(p -> p.town() == 2));
        assertEquals(3, new Standings(towns, towns.lords.getFirst(), new Random(1)).places(towns, 0).size());
    }

    @Test
    void theGoalsOfTheOtherTowns() {
        assertEquals(1480, Standings.goal(0, 20));
        assertEquals(1410, Standings.goal(1, 20));
        assertEquals(150, Standings.goal(19, 20));
        assertEquals(1480, Standings.goal(0, 1));
    }

    // --- A different land, a new game and a save

    @Test
    void newLandMovesTheToysAndTheirTracks() {
        begin(Jubilee.HORNS);
        Toy tracks = toy();
        touch(tracks, 0);
        Toy other = fair().toys.getLast();
        fair().played.add(new Toy.Played(1, 1, Jubilee.HORNS, 50, 60, true, 0, 20, 30));
        List<Integer> before = List.of(tracks.x, tracks.y, other.x, other.y, tracks.trail.get(0), tracks.trail.get(1), 50, 60);
        realm.stretch(80, 16, realm.size + 80);
        List<Integer> after = List.of(tracks.x, tracks.y, other.x, other.y, tracks.trail.get(0), tracks.trail.get(1), last().x(), last().y());
        List<Integer> expected = new ArrayList<>();
        for (int i = 0; i < before.size(); i++) expected.add(before.get(i) + (i % 2 == 0 ? 80 : 16));
        assertEquals(expected, after);
    }

    @Test
    void aTownThatGoesToTheWorldKeepsItsPointsAndMeetsOtherTowns() {
        begin(Jubilee.TABLE);
        realm.dawn(DAY + 3);
        fair().points = 333;
        fair().taken[0] = true;
        fair().frames.add(Jubilee.LANCE);
        Realm world = realm.widen(5, Realm.WORLD, 24, Level.EASY);
        Fair fair = world.lords.getFirst().fair;
        for (int i = 0; i < SECOND; i++) world.advance();
        assertEquals(333, fair.points);
        assertEquals(List.of(1, 0, 0, 0, 0, 0), view(world).get("taken"));
        assertEquals(List.of(Jubilee.LANCE), view(world).get("frames"));
        List<Standings.Place> places = fair.standings.places(world, 0);
        assertEquals(21, places.size());
        assertTrue(places.subList(0, 20).stream().allMatch(p -> p.points() > 0));
        Site centre = world.centre(P);
        assertEquals(3, fair.toys.size());
        for (Toy toy : fair.toys) assertTrue(Math.hypot(toy.x - centre.centreX(), toy.y - centre.centreY()) < 31);
    }

    @Test
    void aNewGameKeepsTheFramesAndNotTheOrnaments() {
        begin(Jubilee.TABLE);
        fair().frames.add(Jubilee.TABLE);
        Ornaments.give(realm, lord, Ornament.FEAST_TABLE);
        fair().frame = Jubilee.TABLE;
        Realm fresh = Persona.keep(realm, new Realm(8, Realm.SIZE, 1, Level.EASY));
        Fair fair = fresh.lords.getFirst().fair;
        assertEquals(List.of(Jubilee.TABLE), List.copyOf(fair.frames));
        assertEquals(Jubilee.TABLE, fair.frame);
        assertTrue(fresh.lords.getFirst().decor.store.isEmpty());
        assertNull(fair.event);
    }

    @Test
    void theEventIsInTheSave() throws IOException, ClassNotFoundException {
        begin(Jubilee.LANCE);
        touch(toy(), 1);
        run(5);
        fair().points = 77;
        Realm copy = copy(realm);
        assertEquals(view(realm), view(copy));
        for (Realm one : List.of(realm, copy)) for (int i = 0; i < 1600; i++) one.advance();
        assertEquals(view(realm), view(copy), "the same chance goes on");
    }

    private static Realm copy(Realm realm) throws IOException, ClassNotFoundException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(realm);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return (Realm) in.readObject();
        }
    }

    // --- The page

    @Test
    void thePageKnowsTheRulesAndTheStateOfTheEvent() {
        begin(Jubilee.TABLE);
        Map<String, Object> rules = FairView.rules();
        assertEquals(Map.of("label", "The Long Table", "text", "The whole town cooks for one table that is too long for every house.", "toy", "Stubborn turnip", "frame", "Wheat Wreath", "ornament", "Feast Table", "stuff", 0),
                ((Map<?, ?>) rules.get("events")).get("TABLE"));
        assertEquals(Map.of("points", 15, "bonus", 5, "middle", .3, "swing", 50, "hold", 16, "late", 3, "look", 50), rules.get("toy"));
        assertEquals(20, rules.get("errand"));
        assertEquals(6, ((List<?>) rules.get("steps")).size());
        assertEquals(Map.of("last", 3, "gems", 25, "hasChest", true, "isRoyal", false), ((List<?>) rules.get("cups")).get(1));
        Map<?, ?> view = view(realm);
        assertEquals(List.of(List.of(Merit.FOOD, "Bring food home", 100, 4), List.of(Merit.WOOD, "Bring wood home", 100, 2)), view.get("ways"));
        assertEquals(30, view.get("loot"));
        assertEquals(List.of(List.of(0, "You", 0)), view.get("places"));
        Toy toy = toy();
        assertEquals(Map.of("id", toy.id, "event", Jubilee.TABLE, "x", toy.x, "y", toy.y, "isLucky", toy.isLucky, "step", 0, "turn", 0, "at", toy.at, "moves", List.of(), "trail", List.of()), ((List<?>) view.get("toys")).getFirst());
    }
}
