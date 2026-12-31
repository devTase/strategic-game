package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The university: its tree, its orders and the time that a research takes. */
class ResearchTest {
    private static final int P = Realm.PLAYER;

    @TempDir
    private Path folder;
    private final Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = realm.centre(P);

    @BeforeEach
    void aRichTown() {
        realm.rivals.clear();
        realm.taleAt = Integer.MAX_VALUE;
        lord.age = Age.FEUDAL;
        lord.known.fill();
        rich();
    }

    private void rich() {
        Arrays.fill(lord.stock, 100_000);
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply order(Order order) {
        return realm.execute(P, order);
    }

    private Reply start(Research research) {
        return order(new Order.StartStudy(research));
    }

    private Site university() {
        Site site = realm.raise(P, Structure.UNIVERSITY, centre.x + 9, centre.y + 9);
        site.level = 1;
        return site;
    }

    private int steps(Research research) {
        return lord.studies[research.ordinal()];
    }

    // --- The tree

    @Test
    void eachBranchIsATreeWithOneLargeResearchAtItsEnd() {
        Set<String> labels = new HashSet<>();
        for (Craft craft : Craft.values()) labels.add(craft.label);
        for (Branch branch : Branch.values()) {
            List<Research> all = Arrays.stream(Research.values()).filter(r -> r.branch == branch).toList();
            assertTrue(all.size() >= 12 && all.size() <= 15, branch + " " + all.size());
            assertEquals(1, all.stream().filter(r -> r.needs.isEmpty()).count(), "one start for " + branch);
            assertEquals(List.of(all.getLast()), all.stream().filter(Research::isLast).toList());
            Set<Research> open = new HashSet<>();
            all.forEach(r -> open.addAll(r.needs));
            assertEquals(all.size() - 1, open.size(), "each research of " + branch + " is on the way to the last one");
        }
        for (Research research : Research.values()) {
            assertTrue(labels.add(research.label), research.label + " is there two times");
            assertTrue(research.text.contains("#") && research.part > 0 && research.steps >= 1 && research.steps <= 5, research.label);
            assertTrue(research.needs.size() <= 2, research.label);
            for (Research before : research.needs) {
                // Each one comes after the ones that it needs, so there are no loops.
                assertTrue(before.ordinal() < research.ordinal() && before.branch == research.branch, research.label);
                assertTrue(before.age.compareTo(research.age) <= 0, research.label);
            }
            for (int step = 2; step <= research.steps; step++) {
                assertTrue(research.price(step).sum() > research.price(step - 1).sum() && research.ticks(step) > research.ticks(step - 1), research.label);
            }
        }
    }

    @Test
    void aTownCanCompleteEverythingAndNothingMore() {
        university();
        lord.age = Age.GOLDEN;
        Academy academy = new Academy(realm, lord);
        int done = 0;
        for (Research next = first(academy); next != null; next = first(academy)) {
            rich();
            assertTrue(start(next).ok(), next.label);
            academy.work(1_000_000);
            assertNull(lord.study);
            done++;
        }
        assertEquals(Arrays.stream(Research.values()).mapToInt(r -> r.steps).sum(), done);
        for (Research research : Research.values()) assertEquals("This research is complete.", start(research).text());
    }

    private static Research first(Academy academy) {
        return Arrays.stream(Research.values()).filter(r -> academy.obstacle(r) == null).findFirst().orElse(null);
    }

    /** What a complete branch adds to its main thing. */
    @Test
    void aCompleteBranchGivesAboutAThird() {
        assertEquals(35, sum(Research.FOOTWORK, Research.ART_OF_WAR, Research.CHAIN_OF_COMMAND));
        assertEquals(25, sum(Research.CROP_ROTATION, Research.LAND_OF_PLENTY));
        assertEquals(25, sum(Research.DEEP_SHAFTS, Research.GILDED_AGE));
        assertEquals(25, sum(Research.SPARRING, Research.AGE_OF_LEGENDS));
    }

    private static int sum(Research... all) {
        return Arrays.stream(all).mapToInt(r -> r.part * r.steps).sum();
    }

    // --- The orders

    @Test
    void aRefusedResearchChangesNothing() {
        double[] stock = lord.stock.clone();
        assertEquals("You need a university.", start(Research.DRILL_BOOKS).text());
        university();
        assertEquals("You need 2 more steps of Drill Books.", start(Research.FOOTWORK).text());
        assertEquals("You need the Age of Guilds.", start(Research.SADDLES).text());
        assertEquals("There is no research to stop.", order(new Order.StopStudy()).text());
        assertArrayEquals(stock, lord.stock);
        lord.studies[Research.DRILL_BOOKS.ordinal()] = 1;
        assertEquals("You need 1 more step of Drill Books.", start(Research.FOOTWORK).text());
        assertTrue(start(Research.DRILL_BOOKS).ok());
        assertEquals("The university works on Drill Books now.", start(Research.CROP_ROTATION).text());
        lord.study = null;
        Arrays.fill(lord.stock, 10);
        assertEquals("You need 110 more food and 50 more gold.", start(Research.HERO_TALES).text());
        assertNull(lord.study);
        assertEquals(10, lord.stock[0]);
    }

    @Test
    void theLastResearchNeedsAllStepsOfTheOnesBefore() {
        university();
        lord.age = Age.GOLDEN;
        lord.studies[Research.ORCHARDS.ordinal()] = 4;
        assertFalse(start(Research.LAND_OF_PLENTY).ok());
        lord.studies[Research.ORCHARDS.ordinal()] = 5;
        assertTrue(start(Research.LAND_OF_PLENTY).ok());
    }

    @Test
    void whoStopsGetsThePriceBack() {
        university();
        double[] stock = lord.stock.clone();
        assertTrue(start(Research.DEEP_SHAFTS).ok());
        assertEquals(stock[0] - 120, lord.stock[0]);
        assertTrue(order(new Order.StopStudy()).ok());
        assertArrayEquals(stock, lord.stock);
        assertEquals(0, steps(Research.DEEP_SHAFTS));
        assertTrue(start(Research.DEEP_SHAFTS).ok(), "it can start again");
    }

    @Test
    void aTownHasOneUniversityAndARivalHasNone() {
        int villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow().id;
        Order.Build build = new Order.Build(List.of(villager), Structure.UNIVERSITY, centre.x + 9, centre.y + 3);
        assertTrue(order(build).ok());
        assertEquals("A town can have only one of these.", order(new Order.Build(List.of(villager), Structure.UNIVERSITY, centre.x - 9, centre.y + 3)).text());
        Lord rival = realm.lords.get(1);
        rival.age = Age.GOLDEN;
        rival.known.fill();
        Arrays.fill(rival.stock, 100_000);
        Site home = realm.centre(1);
        int other = realm.units.values().stream().filter(u -> u.owner == 1 && u.kind == Kind.VILLAGER).findFirst().orElseThrow().id;
        assertEquals("You cannot build this.", realm.execute(1, new Order.Build(List.of(other), Structure.UNIVERSITY, home.x + 9, home.y + 3)).text());
        assertFalse(realm.execute(1, new Order.StartStudy(Research.DRILL_BOOKS)).ok());
        assertNull(Structure.UNIVERSITY.landmark(), "nobody needs it for the next age");
    }

    // --- The time

    @Test
    void aResearchTakesItsTimeAndTellsWhenItIsReady() {
        university();
        int prize = lord.prize;
        assertTrue(start(Research.CROP_ROTATION).ok());
        run(Research.CROP_ROTATION.ticks(1) - 20);
        assertEquals(0, steps(Research.CROP_ROTATION));
        run(40);
        assertEquals(1, steps(Research.CROP_ROTATION));
        assertNull(lord.study);
        assertEquals(prize + 1, lord.prize);
        assertEquals(Research.CROP_ROTATION.label, lord.prizes.getLast().title());
        assertTrue(lord.notices.stream().anyMatch(n -> n.text().equals("Crop Rotation: Farmers work 3% faster.")));
    }

    @Test
    void aBetterUniversityIsFaster() {
        Site home = university();
        Academy academy = new Academy(realm, lord);
        assertTrue(start(Research.CROP_ROTATION).ok());
        int slow = academy.left();
        home.level = 20;
        assertEquals(slow / 1.57, academy.left(), 2);
    }

    @Test
    void theResearchWaitsForANewUniversity() {
        Site home = university();
        assertTrue(start(Research.CROP_ROTATION).ok());
        realm.remove(home);
        run(2 * Research.CROP_ROTATION.ticks(1));
        assertNotNull(lord.study);
        university();
        run(Research.CROP_ROTATION.ticks(1) + 20);
        assertEquals(1, steps(Research.CROP_ROTATION));
    }

    @Test
    void itGoesOnWhileThePlayerIsAway() {
        university();
        lord.age = Age.GOLDEN;
        lord.studies[Research.DRILL_BOOKS.ordinal()] = 2;
        assertTrue(start(Research.FOOTWORK).ok());
        realm.rest(60);
        assertEquals(0, steps(Research.FOOTWORK));
        assertEquals(600, lord.study.left, 1);
        int prize = realm.rest(3600).prize();
        assertEquals(1, steps(Research.FOOTWORK));
        assertTrue(lord.prize > prize, "the page shows it when the player comes back");
    }

    // --- Saves and other towns

    @Test
    void anOldSaveStartsWithNothingAndCanLearn() throws IOException {
        for (int version = 2; version <= 9; version++) {
            Path place = Files.createDirectories(folder.resolve("v" + version));
            try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v" + version + ".sav.gz"))) {
                Files.copy(save, place.resolve("realm.sav"));
            }
            Storage storage = new Storage(place);
            Realm old = storage.loadRealm().orElseThrow();
            Lord town = old.lords.getFirst();
            assertEquals(Research.values().length, town.studies.length);
            assertEquals(0, Arrays.stream(town.studies).sum());
            town.studies[Research.SPYGLASS.ordinal()] = 2;
            town.study = new Study(Research.SPYGLASS, Price.FREE, 5000);
            for (int i = 0; i < 100; i++) old.advance();
            storage.saveRealm(old);
            Lord again = storage.loadRealm().orElseThrow().lords.getFirst();
            assertEquals(2, again.learned(Research.SPYGLASS));
            assertEquals(Research.SPYGLASS, again.study.research);
        }
    }

    @Test
    void theKnowledgeMovesWithTheTown() {
        lord.studies[Research.CRANES.ordinal()] = 3;
        university();
        assertTrue(start(Research.HERO_TALES).ok());
        run(100);
        double left = lord.study.left;
        Realm world = realm.widen(3, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
        Lord moved = world.lords.getFirst();
        assertEquals(3, moved.studies[Research.CRANES.ordinal()]);
        assertEquals(left, moved.study.left);
        assertTrue(new Academy(world, moved).isOpen());
        for (int i = 0; i < 600; i++) world.advance();
        assertEquals(1, moved.studies[Research.HERO_TALES.ordinal()]);
    }

    @Test
    void whatThePlayerKnowsDoesNotChangeTheRivals() {
        Realm plain = new Realm(8, Realm.SIZE, 3, Level.HARD);
        Realm wise = new Realm(8, Realm.SIZE, 3, Level.HARD);
        for (Research research : Research.values()) wise.lords.getFirst().studies[research.ordinal()] = research.steps;
        for (int i = 0; i < 6000; i++) {
            plain.advance();
            wise.advance();
        }
        for (int id = 1; id <= 3; id++) {
            Lord one = plain.lords.get(id);
            Lord two = wise.lords.get(id);
            assertArrayEquals(one.stock, two.stock);
            assertEquals(plain.score(one), wise.score(two));
            assertEquals(0, Arrays.stream(two.studies).sum());
        }
    }

    @Test
    void thePageGetsTheTreeOneTimeAndThenOnlyTheSteps() {
        university();
        Map<?, ?> rules = (Map<?, ?>) RealmView.rules(realm).get("study");
        assertEquals(Research.values().length, ((Map<?, ?>) rules.get("researches")).size());
        assertTrue(start(Research.HERO_TALES).ok());
        run(300);
        Map<?, ?> state = (Map<?, ?>) RealmView.state(realm, P, 0).get("study");
        assertEquals(true, state.get("isOpen"));
        List<?> now = (List<?>) state.get("now");
        assertEquals(Research.HERO_TALES, now.getFirst());
        assertEquals(300, (int) now.get(1), 10);
        assertEquals(.5, (double) now.get(2), .02);
        assertTrue(state.toString().length() < 300);
    }
}
