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

/** The packs of the shop: what they give, when they come back, and the gems that stay. */
class ShopTest {
    private static final int P = Realm.PLAYER;
    private static final long DAY = 20_000;
    private static final int MINUTE = 60 * Realm.TICKS_PER_SECOND;

    @TempDir
    private Path folder;
    private final Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();

    @BeforeEach
    void aQuietTown() {
        realm.rivals.clear();
        realm.taleAt = Integer.MAX_VALUE;
        realm.dawn(DAY);
        Arrays.fill(lord.stock, 0);
        for (int i = 0; i < 6; i++) put(realm, Structure.HOUSE, 6 + 3 * i);
    }

    private static Site put(Realm realm, Structure structure, int far) {
        Site centre = realm.centre(P);
        Site site = realm.raise(P, structure, centre.x + far, centre.y + far);
        site.level = 1;
        return site;
    }

    private Reply buy(Parcel parcel) {
        return realm.execute(P, new Order.BuyParcel(parcel));
    }

    private void refused(Parcel parcel, String why) {
        String stock = Arrays.toString(lord.stock);
        int gems = lord.gems;
        int people = realm.people(P);
        assertEquals(Reply.no(why), buy(parcel));
        assertEquals(stock, Arrays.toString(lord.stock));
        assertEquals(gems, lord.gems);
        assertEquals(people, realm.people(P));
    }

    private void stock(double food, double wood, double gold, double stone) {
        assertEquals(Arrays.toString(new double[]{food, wood, gold, stone}), Arrays.toString(lord.stock));
    }

    private static List<Object> offers(Realm realm) {
        Map<?, ?> shop = (Map<?, ?>) RealmView.state(realm, P, 0).get("shop");
        return ((List<?>) shop.get("packs")).stream().map(p -> (Object) ((Map<?, ?>) p).get("id")).toList();
    }

    private void leaveRoomFor(int people) {
        while (realm.room(P) - realm.people(P) > people) realm.add(P, Kind.VILLAGER, realm.centre(P).x - 1, realm.centre(P).y - 1);
        assertEquals(people, realm.room(P) - realm.people(P));
    }

    @Test
    void aLoadGivesOneResourceForGems() {
        lord.gems = 38;
        assertEquals(Reply.OK, realm.execute(P, new Order.BuyLoad(Stuff.STONE, Load.WAGON)));
        stock(0, 0, 0, 900);
        assertEquals(10, lord.gems);
        lord.age = Age.GUILDS;
        assertEquals(Reply.OK, realm.execute(P, new Order.BuyLoad(Stuff.FOOD, Load.CART)));
        assertEquals(Merchant.scaled(lord, 300), lord.stock[0]);
        assertTrue(lord.stock[0] > 300, "a load grows with the age");
        assertEquals(0, lord.gems);
    }

    @Test
    void aLoadWithoutTheGemsIsRefused() {
        lord.gems = 9;
        assertEquals(Reply.no("You need 1 more gems."), realm.execute(P, new Order.BuyLoad(Stuff.WOOD, Load.CART)));
        stock(0, 0, 0, 0);
        assertEquals(9, lord.gems);
        realm.remove(realm.centre(P));
        lord.gems = 90;
        assertEquals(Reply.no("You have no town center."), realm.execute(P, new Order.BuyLoad(Stuff.WOOD, Load.CART)));
        assertEquals(90, lord.gems);
    }

    @Test
    void aLargerLoadGivesMoreForEachGem() {
        for (int i = 1; i < Load.values().length; i++) {
            Load small = Load.values()[i - 1];
            Load large = Load.values()[i];
            assertTrue((double) large.amount / large.price > (double) small.amount / small.price, large.label);
        }
    }

    @Test
    void theBeginnerPackGivesAllAtOnce() {
        lord.age = Age.GUILDS;
        realm.centre(P).level = 9;
        lord.gems = 40;
        assertTrue(buy(Parcel.BEGINNER).ok());
        assertEquals(2, lord.prizes.size());
        // Each chest has some gold and gems too.
        Prize chest = lord.prizes.getLast();
        assertTrue(chest.hero() != null || chest.gear() != null);
        assertEquals(chest.gems(), lord.gems);
        stock(850, 850, 850 + chest.gold(), 850);
        assertEquals(realm.ticks() + 30 * MINUTE, lord.feastUntil);
    }

    @Test
    void theBeginnerPackComesOnlyOneTime() {
        lord.gems = 140;
        assertTrue(buy(Parcel.BEGINNER).ok());
        realm.dawn(DAY + 30);
        refused(Parcel.BEGINNER, "You have this pack already.");
        assertEquals(List.of(Parcel.BUILDER, Parcel.WAR), offers(realm));
    }

    @Test
    void theBeginnerPackEndsAtLevelTen() {
        lord.gems = 100;
        realm.centre(P).level = 10;
        refused(Parcel.BEGINNER, "This pack is only for towns below level 10.");
        assertEquals(List.of(Parcel.BUILDER, Parcel.WAR), offers(realm));
    }

    @Test
    void theConstructionPackMakesBuildingFaster() {
        Site rising = put(realm, Structure.HOUSE, -6);
        rising.levelAt = realm.ticks() + 900;
        int before = Upgrades.ticks(rising, lord, realm.ticks());
        double slow = workOfOneTick();
        lord.gems = 80;
        assertTrue(buy(Parcel.BUILDER).ok());
        assertEquals(0, lord.gems);
        stock(0, 1500, 0, 1000);
        assertEquals(realm.ticks() + 600, rising.levelAt);
        assertEquals(before / 1.5, Upgrades.ticks(rising, lord, realm.ticks()), 1);
        assertEquals(before, Upgrades.ticks(rising, lord, realm.ticks() + 30 * MINUTE));
        assertEquals(slow * 1.5, workOfOneTick(), .001);
    }

    /** How much one villager builds in one tick. */
    private double workOfOneTick() {
        Site centre = realm.centre(P);
        Arrays.fill(lord.stock, 1000);
        Site site = realm.raise(P, Structure.HOUSE, centre.x - 9, centre.y + 2);
        site.isReady = false;
        site.work = 0;
        Unit villager = realm.add(P, Kind.VILLAGER, site.x - .5, site.y + .5);
        villager.task = Task.BUILD;
        villager.target = site.id;
        for (int i = 0; i < 50 && site.work == 0; i++) realm.advance();
        double work = site.work;
        realm.remove(site);
        realm.remove(villager);
        Arrays.fill(lord.stock, 0);
        return work;
    }

    @Test
    void theWarPackBringsSoldiersAndDrums() {
        lord.age = Age.STEEL;
        leaveRoomFor(10);
        lord.gems = 100;
        assertTrue(buy(Parcel.WAR).ok());
        assertEquals(0, lord.gems);
        stock(2760, 0, 2760, 0);
        List<Unit> soldiers = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.HALBERDIER).toList();
        assertEquals(10, soldiers.size());
        Site centre = realm.centre(P);
        for (Unit soldier : soldiers) assertTrue(Math.hypot(soldier.x - centre.centreX(), soldier.y - centre.centreY()) < 12);
        assertEquals(realm.ticks() + 30 * MINUTE, lord.drumsUntil);
    }

    @Test
    void theWarPackNeedsRoomForTen() {
        lord.gems = 100;
        leaveRoomFor(9);
        refused(Parcel.WAR, "You need room for 10 more people.");
    }

    @Test
    void aPackIsRefusedBeforeSevenDays() {
        lord.gems = 160;
        assertTrue(buy(Parcel.BUILDER).ok());
        realm.dawn(DAY + 4);
        refused(Parcel.BUILDER, "This pack comes back in 3 days.");
        realm.dawn(DAY + 6);
        refused(Parcel.BUILDER, "This pack comes back in 1 day.");
    }

    @Test
    void aPackComesBackAfterSevenDays() {
        lord.gems = 160;
        assertTrue(buy(Parcel.BUILDER).ok());
        realm.dawn(DAY + 7);
        Arrays.fill(lord.stock, 0);
        lord.gems = 80;
        assertTrue(buy(Parcel.BUILDER).ok());
        assertEquals(0, lord.gems);
        stock(0, 1500, 0, 1000);
    }

    @Test
    void tooFewGemsBuyNoPack() {
        lord.gems = 70;
        refused(Parcel.BUILDER, "You need 10 more gems.");
    }

    @Test
    void aFeastAndDrumsGetLonger() {
        lord.feastUntil = lord.drumsUntil = realm.ticks() + 4 * MINUTE;
        lord.gems = 140;
        assertTrue(buy(Parcel.BEGINNER).ok());
        assertTrue(buy(Parcel.WAR).ok());
        assertEquals(realm.ticks() + 34 * MINUTE, lord.feastUntil);
        assertEquals(realm.ticks() + 34 * MINUTE, lord.drumsUntil);
    }

    @Test
    void aNewGameKeepsOnlyBoughtGems() {
        lord.gems = 220;
        for (Parcel parcel : Parcel.values()) assertTrue(buy(parcel).ok());
        lord.gems = 30;
        assertTrue(Till.give(realm, Bundle.HANDFUL).ok());
        assertEquals(110, lord.gems);
        Realm fresh = Persona.keep(realm, new Realm(8, Realm.SIZE, 1, Level.EASY));
        assertEquals(80, fresh.lords.getFirst().gems);
        assertEquals(List.of(Parcel.values()), offers(fresh));
    }

    /** The gems of the game go first, so the gems that the player paid for stay as long as they can. */
    @Test
    void spentGemsDoNotComeBackInANewGame() {
        Till.give(realm, Bundle.HANDFUL);
        lord.gems += 30;
        lord.gems -= 50;
        for (int i = 0; i < 2 * Realm.TICKS_PER_SECOND; i++) realm.advance();
        lord.gems += 500;
        Realm fresh = Persona.keep(realm, new Realm(8, Realm.SIZE, 1, Level.EASY));
        assertEquals(60, fresh.lords.getFirst().gems);
    }

    @Test
    void anOldSaveOpensWithUnusedPacks() throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v9.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm old = new Storage(folder).loadRealm().orElseThrow();
        old.centre(P).level = 3;
        int gems = old.lords.getFirst().gems;
        assertEquals(List.of(Parcel.values()), offers(old));
        assertEquals(gems, old.lords.getFirst().gems);
    }

    @Test
    void thePageSeesTheTimeOfTheFastBuilders() {
        lord.gems = 80;
        assertTrue(buy(Parcel.BUILDER).ok());
        assertEquals(30 * MINUTE, ((Map<?, ?>) RealmView.state(realm, P, 0).get("shop")).get("masons"));
    }

    @Test
    void theRivalsStayTheSameWithPacks() {
        Realm with = played(true);
        Realm without = played(false);
        for (int i : IntStream.rangeClosed(1, 3).toArray()) {
            assertEquals(without.lords.get(i).age, with.lords.get(i).age);
            assertEquals(Arrays.toString(without.lords.get(i).stock), Arrays.toString(with.lords.get(i).stock));
            assertEquals(without.people(i), with.people(i));
            assertEquals(buildings(without, i), buildings(with, i));
        }
    }

    private static long buildings(Realm realm, int owner) {
        return realm.sites.values().stream().filter(s -> s.owner == owner).count();
    }

    private static Realm played(boolean isBuyer) {
        Realm realm = new Realm(11, Realm.SIZE, 3, Level.NORMAL);
        realm.dawn(DAY);
        realm.lords.getFirst().gems = 80;
        if (isBuyer) assertTrue(realm.execute(P, new Order.BuyParcel(Parcel.BUILDER)).ok());
        for (int i = 0; i < 10 * MINUTE; i++) realm.advance();
        return realm;
    }
}
