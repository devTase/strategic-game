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

/** The monthly pass: its price, its days, and all that it gives. */
class CrownPassTest {
    private static final int P = Realm.PLAYER;
    private static final long DAY = 20_000;
    private static final int SECOND = Realm.TICKS_PER_SECOND;

    @TempDir
    private Path folder;
    private final Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();

    @BeforeEach
    void aQuietTown() {
        realm.rivals.clear();
        realm.taleAt = Integer.MAX_VALUE;
        realm.dawn(DAY);
        lord.age = Age.FEUDAL;
        stock(0);
    }

    private void stock(double each) {
        Arrays.fill(lord.stock, each);
    }

    private Reply buy() {
        lord.gems = Math.max(lord.gems, Passes.PRICE);
        return realm.execute(P, new Order.BuyPass());
    }

    private static Site put(Realm realm, Structure structure, int far) {
        Site centre = realm.centre(P);
        Site site = realm.raise(P, structure, centre.x + far, centre.y + far);
        site.level = 1;
        return site;
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Object view(String key) {
        return ((Map<?, ?>) RealmView.state(realm, P, 0).get("pass")).get(key);
    }

    private boolean heard(String text) {
        return lord.notices.stream().anyMatch(n -> n.text().equals(text));
    }

    // --- The price and the days

    @Test
    void thePassCostsGemsAndLastsThirtyDays() {
        lord.gems = Passes.PRICE + 7;
        assertTrue(realm.execute(P, new Order.BuyPass()).ok());
        assertEquals(7, lord.gems);
        assertEquals(30L, view("days"));
        realm.dawn(DAY + 29);
        assertEquals(1L, view("days"));
        assertTrue(Passes.isActive(lord));
        realm.dawn(DAY + 30);
        assertEquals(0L, view("days"));
        assertFalse(Passes.isActive(lord));
        assertTrue(heard("Your Crown Pass has ended."));
    }

    @Test
    void withTooFewGemsNothingChanges() {
        lord.gems = Passes.PRICE - 1;
        assertEquals("You need 1 more gems.", realm.execute(P, new Order.BuyPass()).text());
        assertEquals(Passes.PRICE - 1, lord.gems);
        assertFalse(Passes.isActive(lord));
    }

    @Test
    void aRenewalIsRefusedBeforeTheLastSevenDays() {
        buy();
        realm.dawn(DAY + 22);
        assertEquals("You can renew the Crown Pass in its last 7 days.", buy().text());
        assertEquals(Passes.PRICE, lord.gems);
        realm.dawn(DAY + 23);
        assertTrue(buy().ok());
        assertEquals(37L, view("days"));
    }

    @Test
    void theEndIsToldOneTime() {
        buy();
        realm.dawn(DAY + 40);
        lord.notices.clear();
        realm.dawn(DAY + 41);
        assertFalse(heard("Your Crown Pass has ended."));
    }

    @Test
    void aWrongClockGivesNoPassForYears() {
        buy();
        realm.dawn(DAY - 3000);
        assertEquals(30L, view("days"));
        realm.dawn(DAY - 2999);
        assertEquals(2 * Passes.GEMS, lord.pass.gems);
    }

    // --- The gems of each day

    @Test
    void missedDaysKeepTheirGemsAlsoAfterTheEnd() {
        buy();
        assertEquals(Passes.GEMS, view("gems"));
        assertTrue(realm.execute(P, new Order.TakePassGems()).ok());
        assertEquals(Passes.GEMS, lord.gems);
        assertEquals("The next gems come tomorrow.", realm.execute(P, new Order.TakePassGems()).text());
        realm.dawn(DAY + 3);
        assertEquals(3 * Passes.GEMS, view("gems"));
        realm.dawn(DAY + 100);
        assertTrue(realm.execute(P, new Order.TakePassGems()).ok());
        assertEquals(Passes.DAYS * Passes.GEMS, lord.gems);
        assertEquals(Passes.NEEDED, realm.execute(P, new Order.TakePassGems()).text());
    }

    @Test
    void aRenewalGivesEachDayItsGemsOneTime() {
        buy();
        realm.dawn(DAY + 25);
        buy();
        realm.dawn(DAY + 200);
        assertEquals(2 * Passes.DAYS * Passes.GEMS, lord.pass.gems);
    }

    /** The pass must cost more than the gems that it gives, or nobody would pay for it. */
    @Test
    void thePassCostsMoreThanItsGems() {
        int road = Step.ALL.stream().mapToInt(Step::gems).sum();
        assertTrue(Passes.PRICE > Passes.DAYS * Passes.GEMS + road);
    }

    // --- Automatic

    @Test
    void bothSwitchesNeedThePass() {
        put(realm, Structure.UNIVERSITY, 9);
        assertEquals("You need the Crown Pass.", realm.execute(P, new Order.AutoStudy(true)).text());
        assertEquals("You need the Crown Pass.", realm.execute(P, new Order.AutoRaise(true)).text());
        assertFalse(lord.isAutoStudy);
        assertFalse(lord.pass.isAutoRaise);
        buy();
        assertTrue(realm.execute(P, new Order.AutoStudy(true)).ok());
        assertTrue(realm.execute(P, new Order.AutoRaise(true)).ok());
    }

    @Test
    void theTownRaisesTheCheapestBuildingThatItCanPay() {
        realm.centre(P).level = Upgrades.last(Age.FEUDAL);
        Site house = put(realm, Structure.HOUSE, 9);
        Site barracks = put(realm, Structure.BARRACKS, 13);
        buy();
        realm.execute(P, new Order.AutoRaise(true));
        assertEquals(0, house.levelAt);
        Price price = Upgrades.price(house, lord.age);
        assertTrue(price.sum() < Upgrades.price(barracks, lord.age).sum());
        lord.refund(price);
        run(SECOND);
        assertTrue(house.levelAt > 0);
        assertEquals(0, barracks.levelAt);
        stock(5000);
        run(SECOND);
        assertTrue(barracks.levelAt > 0);
    }

    @Test
    void automaticNeverStartsTheNextAge() {
        for (Structure landmark : Age.FEUDAL.landmarks()) put(realm, landmark, 9 + 5 * landmark.ordinal() % 20);
        realm.centre(P).level = Upgrades.last(Age.FEUDAL);
        buy();
        stock(90_000);
        realm.execute(P, new Order.AutoRaise(true));
        run(60 * SECOND);
        assertEquals(Age.FEUDAL, lord.age);
        assertTrue(realm.centre(P).queue.isEmpty());
    }

    @Test
    void theEndStopsBothSwitchesAndARenewalBringsThemBack() {
        realm.centre(P).level = Upgrades.last(Age.FEUDAL);
        put(realm, Structure.UNIVERSITY, 9);
        Site house = put(realm, Structure.HOUSE, 15);
        buy();
        realm.execute(P, new Order.AutoStudy(true));
        realm.execute(P, new Order.AutoRaise(true));
        realm.dawn(DAY + 30);
        stock(5000);
        run(2 * SECOND);
        assertNull(lord.study);
        assertEquals(0, house.levelAt);
        assertEquals(false, view("isAutoRaise"));
        assertEquals(false, StudyView.state(realm, lord).get("isAuto"));
        buy();
        run(3 * SECOND);
        assertNotNull(lord.study);
        assertTrue(house.levelAt > 0);
        assertEquals(true, view("isAutoRaise"));
    }

    @Test
    void workThatGoesOnSurvivesTheEnd() {
        put(realm, Structure.UNIVERSITY, 9);
        stock(5000);
        buy();
        realm.execute(P, new Order.AutoStudy(true));
        Research research = lord.study.research;
        realm.dawn(DAY + 30);
        lord.study.left = 1;
        run(SECOND);
        assertEquals(1, lord.studies[research.ordinal()]);
    }

    // --- Faster

    @Test
    void levelsResearchesAndVillagersAreFaster() {
        put(realm, Structure.UNIVERSITY, 9);
        Site house = put(realm, Structure.HOUSE, 15);
        Unit villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        int ticks = Upgrades.ticks(house, lord, realm.ticks());
        double speed = new Academy(realm, lord).speed();
        int pace = realm.might.pace(villager, Stuff.WOOD, 1000);
        buy();
        assertEquals(ticks / 1.2, Upgrades.ticks(house, lord, realm.ticks()), 1);
        assertEquals(speed + .2, new Academy(realm, lord).speed(), 1e-9);
        assertTrue(realm.might.pace(villager, Stuff.WOOD, 1000) < pace);
    }

    private double night(boolean hasPass, int daysAfterTheEnd) {
        Realm town = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
        Lord own = town.lords.getFirst();
        town.dawn(DAY);
        if (hasPass) own.pass.until = DAY - daysAfterTheEnd;
        own.income[Stuff.WOOD.ordinal()] = 10;
        double before = own.stock[Stuff.WOOD.ordinal()];
        town.rest(24 * 3600);
        return own.stock[Stuff.WOOD.ordinal()] - before;
    }

    @Test
    void theVillagersWorkSixteenHoursWithoutThePlayer() {
        assertEquals(2 * night(false, 0), night(true, -5), 1e-6);
        assertEquals(2 * night(false, 0), night(true, 0), 1e-6);
        assertEquals(night(false, 0), night(true, 1), 1e-6);
    }

    // --- The saga

    @Test
    void prizesOfTheSagaCountTwoTimes() {
        buy();
        lord.chronicle.fame = Step.fame(Step.ALL.size());
        int gems = lord.gems;
        realm.execute(P, new Order.TakeStep(3));
        assertEquals(gems + 2 * Step.ALL.get(2).gems(), lord.gems);
        int prizes = lord.prize;
        realm.execute(P, new Order.TakeStep(1));
        assertEquals(prizes + 2, lord.prize);
        int eggs = lord.eggs.size();
        realm.execute(P, new Order.TakeStep(5));
        assertEquals(eggs + 1, lord.eggs.size());
    }

    // --- Saves, new games and the others

    @Test
    void aNewGameKeepsThePass() {
        buy();
        Realm fresh = Persona.keep(realm, new Realm(8, Realm.SIZE, 1, Level.EASY));
        fresh.dawn(DAY + 1);
        assertTrue(Passes.isActive(fresh.lords.getFirst()));
    }

    @Test
    void aSaveKeepsThePass() throws IOException {
        buy();
        Storage storage = new Storage(folder);
        storage.saveRealm(realm);
        assertEquals(DAY + 30, storage.loadRealm().orElseThrow().lords.getFirst().pass.until);
    }

    @Test
    void aSaveFromBeforeHasNoPass() throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v9.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm old = new Storage(folder).loadRealm().orElseThrow();
        old.dawn(DAY);
        old.advance();
        assertFalse(Passes.isActive(old.lords.getFirst()));
        assertEquals(0, old.lords.getFirst().pass.gems);
        assertTrue(old.lords.getFirst().notices.stream().noneMatch(n -> n.text().contains("Crown Pass")));
    }

    private static Realm town(boolean hasPass) {
        Realm realm = new Realm(7, Realm.SIZE, 3, Level.NORMAL);
        Lord lord = realm.lords.getFirst();
        lord.age = Age.FEUDAL;
        realm.centre(P).level = Upgrades.last(Age.FEUDAL);
        put(realm, Structure.HOUSE, 9);
        Arrays.fill(lord.stock, 10_000);
        if (hasPass) lord.pass.until = 30;
        lord.pass.isAutoRaise = true;
        for (int i = 0; i < 600 * SECOND; i++) realm.advance();
        return realm;
    }

    @Test
    void thePassDoesNotChangeTheRivals() {
        Realm with = town(true);
        Realm without = town(false);
        for (int i : IntStream.rangeClosed(1, 3).toArray()) {
            assertEquals(Arrays.toString(without.lords.get(i).stock), Arrays.toString(with.lords.get(i).stock));
            assertEquals(without.people(i), with.people(i));
        }
        assertTrue(with.sites.values().stream().filter(s -> s.owner == P).mapToInt(s -> s.level).sum() > without.sites.values().stream().filter(s -> s.owner == P).mapToInt(s -> s.level).sum());
    }

    @Test
    void thePageHearsAboutEachPrivilege() {
        Map<?, ?> rules = (Map<?, ?>) RealmView.rules(realm).get("pass");
        assertEquals(Passes.PRICE, rules.get("price"));
        assertEquals(Privilege.values().length, ((List<?>) rules.get("gives")).size());
    }
}
