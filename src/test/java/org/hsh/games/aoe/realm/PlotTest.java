package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The story of the player: its order, its prizes, its words, and that nobody else feels it. {@link TrialsTest} has the missions on the map. */
class PlotTest {
    private static final int P = Realm.PLAYER;
    private static final int SECOND = Realm.TICKS_PER_SECOND;
    private static final int MINUTE = 60 * SECOND;

    private final Realm realm = new Realm(7, Realm.SIZE, 0, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private final Plot plot = lord.plot;
    private final Site home = realm.centre(P);

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private void soldiers(int count) {
        for (int i = 0; i < count; i++) realm.add(P, Kind.MILITIA, home.centreX() + 3 + i % 8 * .5, home.centreY() + 4 + i / 8 * .5);
    }

    private Map<String, Object> top() {
        return PlotView.goal(realm, lord);
    }

    private Unit foe(Kind kind) {
        return realm.plots.foes.all().stream().filter(u -> u.kind == kind).findFirst().orElseThrow();
    }

    /** One blow of a soldier of the player. */
    private void strike(Unit enemy, int damage) {
        Unit by = realm.add(P, Kind.SWORDSMAN, enemy.x + 1, enemy.y);
        realm.battle().hit(enemy, damage, by, P, by.id);
        realm.units.remove(by.id);
    }

    /** The missions of this chapter are complete, and its boss waits. */
    private void toBoss(Chapter chapter) {
        realm.plots.foes.clear();
        plot.leave();
        plot.chapter = chapter.ordinal();
        plot.act = Plot.ACTS;
        plot.hasBegun = true;
        run(SECOND);
        assertEquals(1, realm.plots.foes.count(chapter.boss.kind));
    }

    /** The last boss stands up two times. */
    private void defeat(Chapter chapter) {
        toBoss(chapter);
        for (int i = 0; i <= Plot.CANDLES && plot.chapter == chapter.ordinal(); i++) strike(foe(chapter.boss.kind), 100_000);
        assertEquals(chapter.ordinal() + 1, plot.chapter);
    }

    @Test
    void aNewPlayerCanStartTheFirstChapterAtOnce() {
        run(SECOND);
        Map<String, Object> view = PlotView.state(realm, lord);
        assertEquals(0, view.get("chapter"));
        assertEquals("The Cold Hearths", Chapter.values()[0].title);
        assertEquals(8, Chapter.values().length);
        Map<?, ?> step = (Map<?, ?>) view.get("step");
        assertEquals("Gather 500 wood in all", step.get("label"));
        assertEquals(0, step.get("done"));
        assertEquals(500, step.get("amount"));
        assertEquals("Send villagers to the berries", top().get("label"));
    }

    @Test
    void theMissionsComeInOrderAtTheTopAfterTheFirstGoals() {
        lord.goal = Goal.FEUDAL.ordinal();
        run(SECOND);
        lord.did(Duty.WOOD, 500);
        run(SECOND);
        assertEquals(1, plot.act);
        lord.did(Duty.FIGHT, 5);
        int gems = lord.gems;
        soldiers(8);
        run(SECOND);
        assertEquals(gems + Plots.GEMS, lord.gems);
        assertEquals("Free Snip from the wax cart", top().get("label"));
        run(10 * SECOND);
        assertEquals(2, plot.act, "the fourth one waits for the third one");
        assertEquals("Free Snip from the wax cart", top().get("label"));
        assertEquals(gems + Plots.GEMS, lord.gems);
    }

    @Test
    void aTownThatIsFarAheadDoesOnlyWhatTheStoryBrings() {
        lord.age = Age.GOLDEN;
        lord.goal = Goal.values().length;
        soldiers(40);
        lord.did(Duty.WOOD, 90_000);
        lord.did(Duty.FIGHT, 300);
        int gems = lord.gems;
        run(5 * SECOND);
        assertEquals(2, plot.act);
        assertEquals(0, plot.done);
        assertEquals(gems + 2 * Plots.GEMS, lord.gems);
        assertEquals(List.of(Moment.START, Moment.THIRD), plot.talks.stream().map(Plot.Talk::moment).toList());
        List<Unit> thieves = realm.plots.foes.all();
        assertEquals(3, thieves.size());
        assertTrue(thieves.stream().allMatch(u -> u.kind == Kind.WAX_THIEF && u.maxHp() == Kind.WAX_THIEF.hp), "as strong as for a town in the Dark Age");
    }

    @Test
    void theBossOfAChapterWaitsAtHisPlaceAfterHeWins() {
        toBoss(Chapter.COLD_HEARTHS);
        lord.goal = Goal.FEUDAL.ordinal();
        Unit rusk = foe(Kind.RUSK);
        double x = rusk.x;
        double y = rusk.y;
        Unit last = realm.add(P, Kind.MILITIA, x + 1, y);
        rusk.hp = rusk.maxHp() / 2;
        run(3 * SECOND);
        realm.remove(last);
        int gems = lord.gems;
        List<Integer> health = realm.census.sites(P).stream().map(Site::hp).toList();
        run(2 * MINUTE);
        assertEquals(rusk.maxHp(), rusk.hp);
        assertTrue(Math.hypot(rusk.x - x, rusk.y - y) < 2);
        assertEquals(0, plot.chapter);
        assertEquals("Defeat Captain Rusk", top().get("label"));
        assertEquals(health, realm.census.sites(P).stream().map(Site::hp).toList());
        assertEquals(gems, lord.gems);
    }

    @Test
    void dameHesperRookComesOnlyFromTheStory() {
        for (int i = 0; i < 1000; i++) realm.fortune.open(lord, true, -1, -1);
        assertTrue(lord.heroes.size() > 20);
        assertNull(lord.hero(Champion.HESPER));
        toBoss(Chapter.KNIGHT);
        int gems = lord.gems;
        strike(foe(Kind.GRABB), 100_000);
        assertNotNull(lord.hero(Champion.HESPER));
        assertEquals(Rarity.EPIC, Champion.HESPER.rarity);
        assertEquals(gems + 30, lord.gems);
        run(5 * SECOND);
        assertEquals(gems + 30, lord.gems, "one time only");
        assertEquals(3, plot.chapter);
        assertEquals("The Candle Lord", plot.now().title);
    }

    @Test
    void thePlayerCanSkipADialogueAndReadItAgain() {
        run(SECOND);
        assertEquals(1, plot.talks.size());
        assertEquals(new Line(Speaker.OONA, "Three villages went dark last night, child. Keep your fire alive, or we are the fourth."), Script.lines(Chapter.COLD_HEARTHS, Moment.START, true).getFirst());
        assertFalse(realm.execute(P, new Order.Listen(2)).ok(), "nobody said it yet");
        assertFalse(realm.execute(P, new Order.Listen(0)).ok());
        int tick = realm.ticks();
        assertTrue(realm.execute(P, new Order.Listen(1)).ok());
        run(SECOND);
        assertEquals(tick + SECOND, realm.ticks());
        Map<String, Object> view = PlotView.state(realm, lord);
        assertEquals(1, view.get("heard"));
        assertEquals(0, view.get("act"));
        assertEquals(List.of(List.of(0, Moment.START)), view.get("talks"), "the tab keeps it");
    }

    @Test
    void theStoryEndsAfterChapterEight() {
        lord.goal = Goal.RIVALS.ordinal();
        Realm war = new Realm(7, Realm.SIZE, 1, Level.NORMAL);
        assertTrue(Goal.RIVALS.amount(war) > 0);
        toBoss(Chapter.FIRST_HEARTH);
        assertEquals("Defeat Wendric Tallow", top().get("label"));
        int gems = lord.gems;
        int things = lord.bag.size();
        for (int left = Plot.CANDLES; left > 0; left--) {
            strike(foe(Kind.TALLOW_LAST), 100_000);
            assertFalse(plot.isOver());
            assertEquals(foe(Kind.TALLOW_LAST).maxHp() / 3, foe(Kind.TALLOW_LAST).hp);
        }
        strike(foe(Kind.TALLOW_LAST), 100_000);
        assertTrue(plot.isOver());
        assertNotNull(lord.hero(Champion.OONA));
        assertEquals(gems + 60, lord.gems);
        assertEquals(things + 1, lord.bag.size());
        assertEquals(Rarity.LEGENDARY, lord.bag.getLast().rarity());
        assertTrue(plot.spots.stream().anyMatch(s -> s.prop == Prop.BROTHER), "he lives, and sits at the fire");
        assertTrue(realm.fallen.stream().noneMatch(f -> f.kind() == Kind.TALLOW_LAST));
        int talks = plot.talks.size();
        run(MINUTE);
        assertEquals(talks, plot.talks.size());
        assertEquals(8, PlotView.state(realm, lord).get("chapter"));
        assertNull(PlotView.state(realm, lord).get("step"));
        assertTrue(realm.plots.foes.all().isEmpty());
        assertNull(top(), "a map without rivals has no goal after the monument");
        war.lords.getFirst().goal = Goal.RIVALS.ordinal();
        war.lords.getFirst().plot.chapter = 8;
        assertEquals("Destroy the town centers of your rivals", PlotView.goal(war, war.lords.getFirst()).get("label"));
    }

    @Test
    void aSaveFromBeforeTheStoryOpensWithTheFirstChapter(@TempDir Path folder) throws IOException {
        for (int version = 4; version <= 9; version++) {
            Path place = Files.createDirectory(folder.resolve("v" + version));
            try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v" + version + ".sav.gz"))) {
                Files.copy(save, place.resolve("realm.sav"));
            }
            Realm old = new Storage(place).loadRealm().orElseThrow();
            Lord player = old.lords.getFirst();
            assertEquals(0, player.plot.chapter);
            Age age = player.age;
            int heroes = player.heroes.size();
            int sites = old.census.sites(P).size();
            int fame = player.chronicle == null ? 0 : player.chronicle.fame;
            for (int i = 0; i < SECOND; i++) old.advance();
            assertEquals(Moment.START, player.plot.talks.getFirst().moment(), "version " + version);
            assertEquals(age, player.age);
            assertEquals(heroes, player.heroes.size());
            assertEquals(sites, old.census.sites(P).size());
            assertEquals(fame, player.chronicle == null ? 0 : player.chronicle.fame);
        }
    }

    @Test
    void theRivalsStayTheSameWithTheStory() {
        Realm without = new Realm(7, Realm.SIZE, 3, Level.NORMAL);
        Realm with = new Realm(7, Realm.SIZE, 3, Level.NORMAL);
        without.lords.getFirst().plot.chapter = Chapter.values().length;
        with.lords.getFirst().plot.act = 2;
        for (int i = 0; i < SECOND; i++) {
            without.advance();
            with.advance();
        }
        Spot cart = with.lords.getFirst().plot.target();
        int tile = with.freeTile((int) cart.x + 4, (int) cart.y);
        Unit rusk = with.plots.foes.put(Kind.RUSK, tile % with.size + .5, tile / with.size + .5);
        assertEquals(4, with.plots.foes.all().size());
        for (int minute = 1; minute <= 45; minute++) {
            for (int i = 0; i < MINUTE; i++) {
                without.advance();
                with.advance();
            }
            assertEquals(others(without), others(with), "after " + minute + " minutes");
        }
        assertEquals(4, with.plots.foes.all().size());
        assertEquals(rusk.maxHp(), rusk.hp);
        assertNull(rusk.harm);
    }

    /** All that is not from the story: each person, building and good of the rivals. */
    private static String others(Realm realm) {
        StringBuilder all = new StringBuilder();
        for (Lord lord : realm.lords.subList(1, realm.lords.size())) all.append(lord.age).append(Arrays.toString(lord.stock)).append(realm.people(lord.id)).append(' ');
        for (Unit unit : realm.units.values()) if (!unit.kind.isStory()) all.append(unit.id).append(unit.kind).append(unit.x).append(',').append(unit.y).append(' ').append(unit.hp);
        for (Site site : realm.sites.values()) all.append(site.id).append(site.structure).append(site.hp());
        return all.toString();
    }

    // --- More rules

    @Test
    void eachChapterGivesItsPrize() {
        for (Chapter chapter : Chapter.values()) {
            int gems = lord.gems;
            int things = lord.bag.size();
            int prizes = lord.prize;
            defeat(chapter);
            Chapter.Bounty bounty = chapter.bounty;
            assertTrue(lord.gems >= gems + chapter.boss.gems, chapter.title);
            assertTrue(lord.prize >= prizes + bounty.chests() + bounty.royals(), chapter.title);
            if (bounty.gear() != null) assertTrue(lord.bag.size() > things && lord.bag.stream().anyMatch(g -> g.rarity() == bounty.gear()), chapter.title);
            if (bounty.hero() != null) assertNotNull(lord.hero(bounty.hero()));
            if (bounty.beast() != null) assertNotNull(lord.pet(bounty.beast()));
        }
        assertTrue(plot.isOver());
        assertEquals(List.of(20, 25, 30, 35, 40, 45, 50, 60), Arrays.stream(Chapter.values()).map(c -> c.boss.gems).toList());
    }

    @Test
    void theFriendsOfTheStoryStayOutOfAllOtherLists() {
        assertFalse(Beast.of(Rarity.EPIC).contains(Beast.SOOT));
        for (int i = 0; i < 400; i++) {
            realm.fortune.card(lord, Rarity.EPIC, -1, -1);
            realm.fortune.card(lord, Rarity.LEGENDARY, -1, -1);
        }
        assertNull(lord.hero(Champion.HESPER));
        assertNull(lord.hero(Champion.OONA));
        defeat(Chapter.KNIGHT);
        Reply reply = realm.execute(P, new Order.Recycle(List.of(Champion.HESPER)));
        assertFalse(reply.ok());
        assertTrue(reply.text().contains("story"), reply.text());
    }

    @Test
    void eachLineIsShortAndEachChapterSpeaksAtItsImportantMoments() {
        for (Chapter chapter : Chapter.values()) {
            for (Moment moment : Moment.values()) {
                assertFalse(Script.lines(chapter, moment, true).isEmpty(), chapter + " " + moment);
                for (boolean hasTower : new boolean[]{true, false}) {
                    for (Line line : Script.lines(chapter, moment, hasTower)) {
                        assertTrue(line.text().length() <= Line.MOST, line.text());
                        long sentences = Arrays.stream(line.text().split("[.!?]+( |$)")).filter(s -> !s.isBlank()).count();
                        assertTrue(sentences <= 2, line.text());
                    }
                }
            }
            assertTrue(Script.lines(chapter, Moment.BOSS, true).stream().map(Line::speaker).findFirst().orElseThrow().compareTo(Speaker.SNIP) > 0, "the boss speaks first");
        }
    }

    @Test
    void oneLineChangesWithTheBlackTower() {
        assertTrue(Script.lines(Chapter.WAX_TOWN, Moment.THIRD, true).toString().contains("demons of the tower"));
        String without = Script.lines(Chapter.WAX_TOWN, Moment.THIRD, false).toString();
        assertTrue(without.contains("cellar") && !without.contains("tower"));
    }

    @Test
    void theSecondBossesGiveUpWithoutAFall() {
        toBoss(Chapter.CANDLE_LORD);
        Unit tallow = foe(Kind.TALLOW);
        strike(tallow, tallow.maxHp() * 6 / 10);
        assertEquals(3, plot.chapter);
        strike(tallow, tallow.maxHp() / 8);
        assertEquals(4, plot.chapter, "he goes away with some of his health");
        assertTrue(plot.spots.stream().anyMatch(s -> s.prop == Prop.TALLOW));
        assertTrue(realm.fallen.stream().noneMatch(f -> f.kind() == Kind.TALLOW));
        run(Plots.EXIT_TICKS + 2 * SECOND);
        assertTrue(plot.spots.stream().noneMatch(s -> s.prop == Prop.TALLOW));
    }

    @Test
    void aSaveInTheMiddleOfTheStoryGoesOn(@TempDir Path folder) throws IOException {
        toBoss(Chapter.WAX_TOWN);
        Storage storage = new Storage(folder);
        storage.saveRealm(realm);
        Realm later = storage.loadRealm().orElseThrow();
        for (int i = 0; i < 5 * SECOND; i++) later.advance();
        assertEquals(3, later.plots.foes.all().size());
        assertEquals(5, later.lords.getFirst().plot.chapter);
        assertEquals(plot.target().x, later.lords.getFirst().plot.target().x);
    }

    @Test
    void theRivalsHaveNoStoryAndAFallenTownNeither() {
        Realm war = new Realm(5, Realm.SIZE, 2, Level.EASY);
        for (int i = 0; i < 3 * SECOND; i++) war.advance();
        assertFalse(war.lords.get(1).plot.hasBegun);
        assertTrue(war.lords.getFirst().plot.hasBegun);
        toBoss(Chapter.COLD_HEARTHS);
        realm.remove(home);
        run(3 * SECOND);
        assertNull(top());
    }

    @Test
    void aTownThatMovesToTheWorldKeepsItsChapterAndGetsANewPlace() {
        Realm small = new Realm(5, Realm.SIZE, 1, Level.EASY);
        small.lords.getFirst().plot.chapter = 1;
        small.lords.getFirst().plot.act = 2;
        for (int i = 0; i < SECOND; i++) small.advance();
        assertEquals(3, small.lords.getFirst().plot.spots.size());
        Realm world = small.widen(9, Realm.WORLD, Realm.WORLD_RIVALS, Level.EASY);
        Plot moved = world.lords.getFirst().plot;
        assertEquals(1, moved.chapter);
        assertTrue(world.units.values().stream().noneMatch(u -> u.kind.isStory()));
        for (int i = 0; i < 10 * SECOND; i++) world.advance();
        assertEquals(3, moved.spots.size());
        Site centre = world.centre(P);
        for (Spot spot : moved.spots) assertTrue(spot.gap(centre.centreX(), centre.centreY()) <= 60);
        assertEquals(1, moved.talks.stream().filter(t -> t.moment() == Moment.THIRD).count(), "nobody says it two times");
    }
}
