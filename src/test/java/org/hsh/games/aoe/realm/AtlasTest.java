package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The chart of the unknown sea, its words, its saves and the rivals. */
class AtlasTest extends SeaScene {
    private static Atlas drawn(long seed, int seas) {
        Atlas atlas = new Atlas();
        atlas.luck = new Random(seed);
        for (int i = 0; i < seas; i++) new Charts(atlas).open();
        return atlas;
    }

    private static List<Mark> row(Atlas atlas, int sea, int row) {
        return atlas.marks.stream().filter(m -> m.sea == sea && m.row == row).toList();
    }

    private static long count(List<Mark> marks, Mark.Sign sign) {
        return marks.stream().filter(m -> m.sign == sign).count();
    }

    @Test
    void eachSeaHasTwentyFourPointsWithTheSameParts() {
        for (long seed = 0; seed < 60; seed++) {
            Atlas atlas = drawn(seed, 6);
            assertEquals(144, atlas.marks.size());
            for (int sea = 1; sea <= 6; sea++) {
                int number = sea;
                List<Mark> all = atlas.marks.stream().filter(m -> m.sea == number).toList();
                assertEquals(List.of(8L, 6L, 6L, 4L), Stream.of(Mark.Sign.EVENT, Mark.Sign.FIND, Mark.Sign.ISLAND, Mark.Sign.MONSTER).map(s -> count(all, s)).toList());
                assertEquals(0, count(row(atlas, sea, 1), Mark.Sign.ISLAND) + count(row(atlas, sea, 1), Mark.Sign.MONSTER));
                assertEquals(2, count(row(atlas, sea, 2), Mark.Sign.ISLAND));
                for (int row = 3; row <= 6; row++) assertEquals(1, count(row(atlas, sea, row), Mark.Sign.MONSTER));
                List<Land> lands = all.stream().filter(m -> m.land != null).map(m -> m.land).toList();
                assertEquals(sea <= 4 ? List.of(Tribe.values()[sea - 1]) : List.of(), lands.stream().filter(l -> l.tribe != null).map(l -> l.tribe).toList());
                assertTrue(lands.stream().allMatch(l -> l.kind.sea <= number && new HashSet<>(l.nooks).size() == 4 && l.treasure >= 0 && l.treasure < 4));
                for (Isle kind : Isle.values()) if (kind.sea == sea) assertTrue(lands.stream().anyMatch(l -> l.kind == kind), kind + " in sea " + sea);
                for (Leviathan monster : Leviathan.values()) if (monster.sea == sea) assertTrue(all.stream().anyMatch(m -> m.monster == monster));
                assertTrue(all.stream().filter(m -> m.monster != null).allMatch(m -> m.monster.sea <= number));
            }
        }
    }

    @Test
    void eachPointHasTwoOrThreeLinesAndAWayToIt() {
        for (long seed = 0; seed < 60; seed++) {
            Atlas atlas = drawn(seed, 3);
            for (Mark mark : atlas.marks) {
                boolean isLast = mark.depth() == 18;
                assertEquals(isLast ? 0 : new HashSet<>(mark.lines).size(), mark.lines.size());
                if (!isLast) assertTrue(mark.lines.size() >= 2 && mark.lines.size() <= 3);
                for (int next : mark.lines) {
                    assertEquals(mark.depth() + 1, atlas.mark(next).depth());
                    assertTrue(Math.abs(atlas.mark(next).column - mark.column) <= 3);
                }
                if (mark.depth() > 1) assertTrue(atlas.marks.stream().anyMatch(m -> m.lines.contains(mark.id)), "nobody can reach point " + mark.id);
                if (mark.depth() == 1) assertTrue(mark.lines.stream().anyMatch(n -> atlas.mark(n).sign == Mark.Sign.ISLAND));
            }
        }
    }

    @Test
    void theSameMapHasTheSameChart() {
        List<String> two = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            use(new Realm(17, Realm.SIZE, 3, Level.NORMAL));
            two.add(atlas().marks.stream().map(m -> m.sign + " " + m.lines + (m.land == null ? "" : m.land.name)).toList().toString());
        }
        assertEquals(two.getFirst(), two.getLast());
        use(new Realm(18, Realm.SIZE, 3, Level.NORMAL));
        assertNotEquals(two.getFirst(), atlas().marks.stream().map(m -> m.sign + " " + m.lines + (m.land == null ? "" : m.land.name)).toList().toString());
    }

    @Test
    void theFirstShipInTheLastRowOpensTheNextSea() {
        Mark last = mark(6, Mark.Sign.EVENT);
        Mark before = atlas().marks.stream().filter(m -> m.lines.contains(last.id)).findFirst().orElseThrow();
        at(before, 3);
        before.isDone = true;
        last.isSeen = true;
        does(new SeaOrder.Steer(last.id));
        run(3 * MINUTE);
        assertEquals(2, view().get("seas"));
        assertEquals(1, sea().royals);
        assertEquals("The Fog Shelf", last(Report.Type.SEA).title());
        Mark next = atlas().mark(last.lines.getFirst());
        assertEquals(2, next.sea);
        assertEquals(3 * MINUTE, ways().get(next.id));
        does(new SeaOrder.GoHome());
        assertEquals(3 * MINUTE, sea().left);
        int chests = lord.prize;
        run(3 * MINUTE);
        assertEquals(chests + 2, lord.prize, "the food and the royal chest");
        assertEquals(2, atlas().seas, "only the first ship opens it");
    }

    @Test
    void theSeasLookDifferentAndComeAgainAfterTheFifth() {
        assertEquals(List.of(Waters.NEAR_BLUE, Waters.FOG_SHELF, Waters.ICE_TEETH, Waters.WARM_DARK, Waters.EDGE, Waters.NEAR_BLUE), Stream.of(1, 2, 3, 4, 5, 6).map(Waters::of).toList());
        assertEquals(Tribe.CORKKEEPERS, Tribe.of(4));
        assertNull(Tribe.of(5));
    }

    // --- The words

    private static void isShort(String text) {
        assertTrue(text.length() <= 140, text);
        assertTrue(text.split("[.!?](?= |$)").length <= 2, text);
        assertTrue(text.endsWith(".") || text.endsWith("?"), text);
    }

    @Test
    void noTextHasMoreThanTwoShortSentences() {
        List<String> all = new ArrayList<>();
        for (Incident one : Incident.values()) {
            all.add(one.text);
            for (Incident.Way way : one.ways) {
                all.add(way.good().text());
                if (way.bad() != null) all.add(way.bad().text());
            }
            assertEquals(2, one.ways.size());
        }
        for (Flotsam one : Flotsam.values()) all.add(one.text);
        for (Nook one : Nook.values()) all.add(one.text);
        for (Waters one : Waters.values()) all.add(one.text);
        for (Leviathan one : Leviathan.values()) all.addAll(List.of(one.text, one.end));
        for (Tribe one : Tribe.values()) all.addAll(List.of(one.about, one.hello, one.thanks, one.friend));
        all.forEach(AtlasTest::isShort);
        assertEquals(12, Incident.values().length);
        assertEquals(5, Flotsam.values().length);
        assertEquals(16, Nook.values().length);
    }

    // --- What the page gets

    @Test
    void theChartHasOnlyWhatThePlayerKnows() {
        assertEquals(4, marks().size());
        for (Map<?, ?> mark : marks()) {
            assertEquals(1, mark.get("row"));
            assertNull(mark.get("label"));
            assertNull(mark.get("land"));
            assertEquals(List.of(), mark.get("lines"));
        }
        assertEquals(1, view().get("seas"));
    }

    @Test
    void theChartComesOnlyWhenItChanged() {
        long now = realm.revision;
        assertFalse(((Map<?, ?>) SeaView.add(new HashMap<>(), realm, now).get("sea")).containsKey("marks"));
        depart(3);
        run(MINUTE - SECOND);
        long before = realm.revision;
        assertFalse(((Map<?, ?>) SeaView.add(new HashMap<>(), realm, before).get("sea")).containsKey("marks"));
        run(SECOND);
        assertTrue(((Map<?, ?>) SeaView.add(new HashMap<>(), realm, before).get("sea")).containsKey("marks"));
    }

    @Test
    void theHarbourShowsWhoCanGo() {
        Map<?, ?> harbour = (Map<?, ?>) view().get("harbour");
        assertNull(harbour.get("hold"));
        assertEquals("You need 400 more gold.", harbour.get("rentHold"));
        assertEquals(100L, harbour.get("galleon"));
        List<?> squads = (List<?>) harbour.get("squads");
        assertEquals(4, squads.size());
        assertNull(((Map<?, ?>) squads.getFirst()).get("hold"));
        assertEquals(11, ((Map<?, ?>) squads.getFirst()).get("count"));
        assertEquals(Champion.ODO, ((Map<?, ?>) squads.getFirst()).get("leader"));
        assertEquals("Nobody is in this squad.", ((Map<?, ?>) squads.get(1)).get("hold"));
        depart(3);
        assertNull(view().get("harbour"));
    }

    @Test
    void theRulesHaveTheWordsOfAllThings() {
        Map<String, Object> rules = SeaView.rules();
        assertEquals(Isle.values().length, ((Map<?, ?>) rules.get("isles")).size());
        assertEquals(Leviathan.values().length, ((Map<?, ?>) rules.get("monsters")).size());
        assertEquals(Tribe.values().length, ((Map<?, ?>) rules.get("tribes")).size());
        assertEquals(List.of(3, 8), rules.get("barrels"));
        assertEquals(100, rules.get("barrel"));
        assertEquals(400, rules.get("rent"));
        assertEquals(6, rules.get("rows"));
        assertEquals(List.of(List.of("Strangers", 0), List.of("Guests", 25), List.of("Friends", 50), List.of("Family", 100)), rules.get("trust"));
    }

    @Test
    void theLastEightReportsStay() {
        for (int i = 0; i < 12; i++) atlas().tell(Report.Type.CALM, "Calm water", "", null, List.of());
        List<?> reports = (List<?>) view().get("reports");
        assertEquals(8, reports.size());
        assertEquals(12, ((Map<?, ?>) reports.getLast()).get("number"));
    }

    // --- Saves, a new land and the others

    @ParameterizedTest
    @ValueSource(strings = {"realm-v9", "realm-before-conquest"})
    void aSaveFromBeforeTheIslandsOpensWithAnEmptyChart(String name, @TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/" + name + ".sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm old = new Storage(folder).loadRealm().orElseThrow();
        double[] stock = old.lords.getFirst().stock.clone();
        int buildings = old.sites.size();
        int heroes = old.lords.getFirst().heroes.size();
        realm = old;
        lord = old.lords.getFirst();
        assertEquals(4, marks().size());
        assertTrue(marks().stream().allMatch(m -> m.get("row").equals(1)));
        assertEquals(List.of(), view().get("colonies"));
        assertNull(view().get("ship"));
        assertTrue(Arrays.equals(stock, lord.stock));
        assertEquals(buildings, realm.sites.size());
        assertEquals(heroes, lord.heroes.size());
        assertTrue(realm.sites.values().stream().allMatch(s -> s.bronze == 0));
        run(SECOND);
    }

    @Test
    void aSaveKeepsTheShipTheFightAndTheColonies(@TempDir Path folder) throws IOException {
        at(monster(Leviathan.BURBLEBACK), 2);
        does(new SeaOrder.Engage());
        run(200);
        atlas().tribes.put(Tribe.HUMFOLK, new Kinship());
        Map<?, ?> before = view();
        Storage storage = new Storage(folder);
        storage.saveRealm(realm);
        realm = storage.loadRealm().orElseThrow();
        lord = realm.lords.getFirst();
        assertEquals(before, view());
        assertEquals(Hero.AWAY, lord.heroes.getFirst().unit);
    }

    @Test
    void theChartTheShipAndTheColoniesGoWithTheTownToTheWorld() {
        Mark mark = island(Isle.PALM, 4, 0);
        at(mark, 2);
        stock(9000, 9000, 9000, 9000);
        does(new SeaOrder.Settle());
        sea().goods[2] = 500;
        int points = marks().size();
        realm = realm.widen(9, Realm.WORLD, 5, Level.NORMAL);
        lord = realm.lords.getFirst();
        assertEquals(points, marks().size());
        assertEquals(1, atlas().colonies.size());
        assertEquals(mark.id, sea().mark);
        int gold = stock().get(2);
        does(new SeaOrder.GoHome());
        run(MINUTE);
        assertNull(sea());
        assertEquals(gold + 500, stock().get(2), 30);
        assertEquals(11, realm.quests.units(lord, 1).size());
        Unit hero = realm.quests.units(lord, 1).stream().filter(u -> u.hero != null).findFirst().orElseThrow();
        assertSame(hero, realm.units.get(lord.heroes.getFirst().unit));
    }

    @Test
    void nobodyAndNothingOfAFallenTownComesBack() {
        depart(3);
        realm.remove(realm.centre(P));
        run(2 * MINUTE);
        if (!lord.isFallen) return;
        assertNull(sea());
        assertFalse(SeaView.add(new HashMap<>(), realm, 0).containsKey("sea"));
    }

    /** All points of the first sea, and two colonies. */
    private static void discover(Realm realm) {
        Lord lord = realm.lords.getFirst();
        new Expeditions(realm, lord);
        lord.atlas.marks.forEach(m -> m.isFound = m.isSeen = true);
        for (Mark mark : lord.atlas.marks.stream().filter(m -> m.land != null).limit(2).toList()) {
            Colony colony = new Colony(mark.id, mark, 6000);
            Arrays.fill(colony.levels, 1);
            colony.left = 0;
            lord.atlas.colonies.add(colony);
        }
    }

    /** Each person, building and good of the rivals. */
    private static String others(Realm realm) {
        StringBuilder all = new StringBuilder();
        for (Lord lord : realm.lords.subList(1, realm.lords.size())) all.append(lord.age).append(Arrays.toString(lord.stock)).append(realm.people(lord.id)).append(' ');
        for (Unit unit : realm.units.values()) if (unit.owner > 0) all.append(unit.id).append(unit.kind).append(unit.x).append(',').append(unit.y).append(' ').append(unit.hp);
        for (Site site : realm.sites.values()) if (site.owner > 0) all.append(site.id).append(site.structure).append(site.hp());
        return all.toString();
    }

    @Test
    void theRivalsStayTheSameWithIslandsAndColonies() {
        // All 30 minutes of a world with 99 rivals were the same too, but they need two and a half minutes of the real time.
        sameRivals(new Realm(7, Realm.SIZE, 3, Level.NORMAL), new Realm(7, Realm.SIZE, 3, Level.NORMAL), 30);
        sameRivals(new Realm(7, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL), new Realm(7, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL), 3);
    }

    private static void sameRivals(Realm without, Realm with, int minutes) {
        new Expeditions(without, without.lords.getFirst());
        discover(with);
        long nanos = 0;
        for (int minute = 1; minute <= minutes; minute++) {
            minute(without);
            nanos += minute(with);
            assertEquals(others(without), others(with), "after " + minute + " minutes");
        }
        assertEquals(2, with.lords.getFirst().atlas.colonies.size());
        assertTrue(minutes < 10 || with.lords.getFirst().atlas.colonies.stream().allMatch(c -> c.stormIn > 6000), "each of them had a storm");
        double each = nanos / (600.0 * minutes) / 1e6;
        assertTrue(each < 25, each + " ms for one tick");
    }

    private static long minute(Realm realm) {
        long start = System.nanoTime();
        for (int i = 0; i < MINUTE; i++) realm.advance();
        return System.nanoTime() - start;
    }

    @Test
    void theNewThingsOfEachSeaAreInTheDesign() {
        assertEquals(EnumSet.range(Ornament.PATCHWORK_MAST, Ornament.LETTER_TREE), EnumSet.copyOf(Arrays.stream(Tribe.values()).map(t -> t.keepsake).toList()));
        Set<Integer> seas = new HashSet<>();
        for (Isle kind : Isle.values()) seas.add(kind.sea);
        assertEquals(Set.of(1, 2, 3, 4, 5), seas);
    }
}
