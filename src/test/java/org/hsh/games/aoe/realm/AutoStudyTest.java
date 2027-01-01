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
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The university that chooses its next research itself. */
class AutoStudyTest {
    private static final int P = Realm.PLAYER;
    private static final int MINUTE = 60 * Realm.TICKS_PER_SECOND;
    private static final Order ON = new Order.AutoStudy(true);

    @TempDir
    private Path folder;
    private final Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();

    @BeforeEach
    void aQuietTown() {
        realm.rivals.clear();
        realm.taleAt = Integer.MAX_VALUE;
        lord.age = Age.FEUDAL;
        lord.pass.until = 30;
        stock(0, 0, 0, 0);
    }

    private void stock(double... amounts) {
        System.arraycopy(amounts, 0, lord.stock, 0, amounts.length);
    }

    private static Site university(Realm realm) {
        Site centre = realm.centre(P);
        Site site = realm.raise(P, Structure.UNIVERSITY, centre.x + 9, centre.y + 9);
        site.level = 1;
        return site;
    }

    private static void run(Realm realm, int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private int steps() {
        return Arrays.stream(lord.studies).sum();
    }

    @Test
    void automaticResearchesAreRefusedWithoutAUniversity() {
        assertEquals("You need a university.", realm.execute(P, ON).text());
        assertFalse(lord.isAutoStudy);
        assertEquals(false, StudyView.state(realm, lord).get("isAuto"));
    }

    @Test
    void automaticStartsTheCheapestResearchThatTheTownCanPay() {
        university(realm);
        stock(120, 100, 0, 0);
        assertTrue(realm.execute(P, ON).ok());
        assertEquals(Research.CROP_ROTATION, lord.study.research);
        assertEquals(60, lord.stock[0]);
        assertEquals(0, lord.stock[1]);
        assertEquals(true, StudyView.state(realm, lord).get("isAuto"));
    }

    @Test
    void theCheapestOneComesBeforeTheOthersThatTheTownCanPay() {
        university(realm);
        stock(9000, 9000, 9000, 9000);
        lord.studies[Research.DRILL_BOOKS.ordinal()] = 1;
        lord.studies[Research.CROP_ROTATION.ordinal()] = 1;
        realm.execute(P, ON);
        int least = Arrays.stream(Research.values()).filter(r -> r != lord.study.research).filter(r -> r.age.compareTo(lord.age) <= 0)
                .filter(r -> r.needs.stream().allMatch(n -> lord.studies[n.ordinal()] >= r.needed(n))).filter(r -> lord.studies[r.ordinal()] < r.steps)
                .mapToInt(r -> r.price(lord.studies[r.ordinal()] + 1).sum()).min().orElseThrow();
        assertTrue(lord.study.paid.sum() <= least, lord.study.paid + " but there is one for " + least);
    }

    @Test
    void automaticWaitsForGoodsAndThenStarts() {
        university(realm);
        assertTrue(realm.execute(P, ON).ok());
        assertNull(lord.study);
        stock(60, 100, 0, 0);
        run(realm, Realm.TICKS_PER_SECOND);
        assertEquals(Research.CROP_ROTATION, lord.study.research);
    }

    @Test
    void offKeepsTheResearchThatGoesOnAndStartsNoOther() {
        university(realm);
        stock(9000, 9000, 9000, 9000);
        realm.execute(P, ON);
        Research first = lord.study.research;
        assertTrue(realm.execute(P, new Order.AutoStudy(false)).ok());
        assertEquals(first, lord.study.research);
        lord.study.left = 1;
        run(realm, 2 * Realm.TICKS_PER_SECOND);
        assertEquals(1, steps());
        assertNull(lord.study);
    }

    @Test
    void aStopAlsoStopsTheChoice() {
        university(realm);
        stock(9000, 9000, 9000, 9000);
        realm.execute(P, ON);
        assertTrue(realm.execute(P, new Order.StopStudy()).ok());
        assertFalse(lord.isAutoStudy);
        run(realm, 2 * Realm.TICKS_PER_SECOND);
        assertNull(lord.study);
    }

    @Test
    void itWaitsForANewUniversityWhenTheOldOneIsGone() {
        Site home = university(realm);
        realm.execute(P, ON);
        realm.remove(home);
        stock(9000, 9000, 9000, 9000);
        run(realm, 2 * Realm.TICKS_PER_SECOND);
        assertNull(lord.study);
        assertTrue(lord.isAutoStudy);
        university(realm);
        run(realm, Realm.TICKS_PER_SECOND);
        assertNotNull(lord.study);
    }

    @Test
    void automaticResearchesGoOnWhileThePlayerIsAway() {
        university(realm);
        stock(10_000, 10_000, 10_000, 10_000);
        realm.execute(P, new Order.StartStudy(Research.CROP_ROTATION));
        lord.study.left = MINUTE;
        realm.execute(P, ON);
        realm.rest(3600);
        assertTrue(lord.studies[Research.CROP_ROTATION.ordinal()] >= 1);
        assertTrue(steps() >= 5, steps() + " steps");
        assertTrue(lord.isAutoStudy);
    }

    /** The time of two researches one after the other is the sum of both, also in one long rest. */
    @Test
    void aRestGivesNoTimeTwice() {
        university(realm);
        stock(10_000, 10_000, 10_000, 10_000);
        realm.execute(P, new Order.StartStudy(Research.CROP_ROTATION));
        lord.study.left = MINUTE;
        realm.execute(P, ON);
        new Academy(realm, lord).work((int) Math.round((MINUTE + MINUTE / 2) / (1 + Passes.SPEED)));
        assertEquals(1, steps());
        assertEquals(lord.study.ticks - MINUTE / 2.0, lord.study.left, 1e-6);
    }

    @Test
    void automaticIsOffInASaveFromBefore() throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v9.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm old = new Storage(folder).loadRealm().orElseThrow();
        Lord town = old.lords.getFirst();
        university(old);
        town.study = null;
        town.pass.until = town.day + 30;
        Arrays.fill(town.stock, 1000);
        run(old, MINUTE);
        assertFalse(town.isAutoStudy);
        assertNull(town.study);
    }

    @Test
    void theSaveKeepsAutomatic() throws IOException {
        university(realm);
        realm.execute(P, ON);
        Storage storage = new Storage(folder);
        storage.saveRealm(realm);
        assertTrue(storage.loadRealm().orElseThrow().lords.getFirst().isAutoStudy);
    }

    private static Realm rich(boolean isAuto) {
        Realm realm = new Realm(7, Realm.SIZE, 3, Level.NORMAL);
        Lord lord = realm.lords.getFirst();
        lord.age = Age.FEUDAL;
        lord.pass.until = 30;
        Arrays.fill(lord.stock, 10_000);
        university(realm);
        lord.isAutoStudy = isAuto;
        return realm;
    }

    private static List<Object> rivals(Realm realm) {
        return IntStream.rangeClosed(1, 3).mapToObj(i -> (Object) Map.of("age", realm.lords.get(i).age, "stock", Arrays.toString(realm.lords.get(i).stock), "people", realm.people(i),
                "buildings", realm.sites.values().stream().filter(s -> s.owner == i).map(s -> s.structure + " " + s.level + " " + s.x + " " + s.y).toList())).toList();
    }

    @Test
    void automaticResearchesDoNotChangeTheRivals() {
        Realm with = rich(true);
        Realm without = rich(false);
        run(with, 10 * MINUTE);
        run(without, 10 * MINUTE);
        assertEquals(rivals(without), rivals(with));
        assertTrue(Arrays.stream(with.lords.getFirst().studies).sum() > 0);
        assertEquals(0, Arrays.stream(without.lords.getFirst().studies).sum());
    }
}
