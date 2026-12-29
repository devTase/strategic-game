package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** The merchant, the gifts and the tasks of the day. */
class MerchantTest {
    private static final int P = Realm.PLAYER;
    private static final long DAY = 20_000;

    private final Realm realm = new Realm(7);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply order(Order order) {
        return realm.execute(P, order);
    }

    private void build() {
        realm.raise(P, Structure.HERO_HALL, centre.x + 6, centre.y + 2);
    }

    /** The only ware from now on. */
    private Ware ware(Goods goods, Price loot, Gear gear, Champion hero, int sale, int gold, int gems) {
        Ware ware = new Ware(++lord.lastWare, goods, loot, gear, hero, sale, gold, gems, false);
        lord.wares.clear();
        lord.wares.add(ware);
        return ware;
    }

    private Set<Integer> ids() {
        return lord.wares.stream().map(Ware::id).collect(Collectors.toSet());
    }

    /** Puts one task in the place of the first one. */
    private void errand(Duty duty, int amount) {
        lord.errands.set(0, new Errand(duty, lord.deeds[duty.ordinal()], amount, false));
    }

    @Test
    void theWaresChangeAfterSomeTime() {
        run(10);
        Set<Integer> first = ids();
        assertEquals(6, first.size());
        run(3000);
        assertEquals(first, ids());
        run(4300);
        assertTrue(ids().stream().noneMatch(first::contains));
        Set<Integer> second = ids();
        realm.rest(3600);
        assertTrue(ids().stream().noneMatch(second::contains), "the merchant also comes while the player is away");
    }

    @Test
    void theHallBringsWaresForHeroesAtOnce() {
        run(10);
        assertTrue(lord.wares.stream().allMatch(w -> w.gear() == null && w.hero() == null && w.goods() != Goods.CHEST && w.goods() != Goods.ROYAL));
        build();
        run(10);
        assertTrue(lord.wares.stream().anyMatch(w -> w.hero() != null || w.gear() != null));
        Set<Integer> ids = ids();
        run(100);
        assertEquals(ids, ids(), "but only one time");
    }

    @Test
    void eachBoardHasTwoSalesAndCorrectPrices() {
        build();
        for (Hero hero : lord.heroes) hero.stars = 5;
        for (int i = 0; i < 300; i++) {
            lord.age = Age.values()[i % Age.values().length];
            realm.merchant.renew(lord);
            assertEquals(6, lord.wares.size());
            assertEquals(2, lord.wares.stream().filter(w -> w.sale() > 0).count());
            assertEquals(1, lord.wares.stream().filter(w -> w.sale() >= 30).count());
            for (Ware ware : lord.wares) {
                assertTrue(ware.gold() > 0 ^ ware.gems() > 0, ware.toString());
                assertTrue(ware.gold() <= ware.fullGold() && ware.gems() <= ware.fullGems());
            }
        }
    }

    @Test
    void aLoadIsPaidAndComesOneTime() {
        lord.stock[Stuff.GOLD.ordinal()] = 100;
        double wood = lord.stock[Stuff.WOOD.ordinal()];
        Ware ware = ware(Goods.LOAD, Price.only(Stuff.WOOD, 300), null, null, 50, 240, 0);
        assertFalse(order(new Order.Buy(ware.id())).ok());
        assertEquals(100, lord.stock[Stuff.GOLD.ordinal()]);
        lord.stock[Stuff.GOLD.ordinal()] = 130;
        assertTrue(order(new Order.Buy(ware.id())).ok());
        assertEquals(10, lord.stock[Stuff.GOLD.ordinal()]);
        assertEquals(wood + 300, lord.stock[Stuff.WOOD.ordinal()]);
        lord.stock[Stuff.GOLD.ordinal()] = 1000;
        assertFalse(order(new Order.Buy(ware.id())).ok());
        assertFalse(order(new Order.Buy(-1)).ok());
        assertEquals(1000, lord.stock[Stuff.GOLD.ordinal()]);
    }

    @Test
    void aCardAndAThingAreWhatThePlayerSaw() {
        lord.gems = 100;
        assertTrue(order(new Order.Buy(ware(Goods.CARD, null, null, Champion.ISOLDE, 0, 0, 28).id())).ok());
        assertNotNull(lord.hero(Champion.ISOLDE));
        assertEquals(72, lord.gems, "a card from the merchant has no gems in it");
        lord.hero(Champion.ISOLDE).stars = 5;
        assertFalse(order(new Order.Buy(ware(Goods.CARD, null, null, Champion.ISOLDE, 0, 0, 28).id())).ok());
        assertEquals(72, lord.gems);
        Gear gear = new Gear(++lord.lastGear, Slot.BOOTS, Rarity.EPIC, 8);
        lord.stock[Stuff.GOLD.ordinal()] = 5000;
        while (lord.bag.size() < Fortune.BAG) lord.bag.add(new Gear(++lord.lastGear, Slot.CHARM, Rarity.COMMON, 2));
        Ware thing = ware(Goods.THING, null, gear, null, 0, 1000, 0);
        assertFalse(order(new Order.Buy(thing.id())).ok(), "the bag is full");
        lord.bag.removeFirst();
        assertTrue(order(new Order.Buy(thing.id())).ok());
        assertTrue(lord.bag.contains(gear));
        assertEquals(4000, lord.stock[Stuff.GOLD.ordinal()]);
    }

    @Test
    void newWaresCostGems() {
        run(10);
        Set<Integer> ids = ids();
        lord.gems = Merchant.RENEW - 1;
        assertFalse(order(new Order.Renew()).ok());
        assertEquals(ids, ids());
        lord.gems = Merchant.RENEW;
        assertTrue(order(new Order.Renew()).ok());
        assertEquals(0, lord.gems);
        assertTrue(ids().stream().noneMatch(ids::contains));
    }

    @Test
    void aFeastAndDrumsHelpForSomeTime() {
        lord.gems = 100;
        Unit villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        Unit soldier = realm.add(P, Kind.KNIGHT, centre.x - 1.5, centre.y - 1.5);
        Unit deer = realm.units.values().stream().filter(u -> u.kind == Kind.DEER).findFirst().orElseThrow();
        int pace = realm.might.pace(villager, Stuff.FOOD, 100);
        int damage = realm.might.damage(soldier, deer);
        assertTrue(order(new Order.Buy(ware(Goods.FEAST, null, null, null, 0, 0, 8).id())).ok());
        assertTrue(order(new Order.Buy(ware(Goods.DRUMS, null, null, null, 0, 0, 8).id())).ok());
        assertTrue(realm.might.pace(villager, Stuff.FOOD, 100) < pace * .8);
        assertTrue(realm.might.damage(soldier, deer) > damage);
        assertTrue(order(new Order.Buy(ware(Goods.FEAST, null, null, null, 0, 0, 8).id())).ok());
        assertEquals(2 * Goods.TICKS, lord.feastUntil - realm.ticks(), "a second feast makes the first one longer");
        lord.feastUntil = lord.drumsUntil = realm.ticks();
        assertEquals(pace, realm.might.pace(villager, Stuff.FOOD, 100));
        assertEquals(damage, realm.might.damage(soldier, deer));
    }

    @Test
    void eachDayHasOneGiftAndAMissedDayLosesNothing() {
        assertFalse(order(new Order.TakeGift()).ok(), "nobody told the town the day");
        double food = lord.stock[Stuff.FOOD.ordinal()];
        realm.dawn(DAY);
        assertTrue(order(new Order.TakeGift()).ok());
        assertEquals(food + 300, lord.stock[Stuff.FOOD.ordinal()]);
        assertFalse(order(new Order.TakeGift()).ok());
        realm.dawn(DAY);
        assertFalse(order(new Order.TakeGift()).ok());
        realm.dawn(DAY + 9);
        assertEquals(Gift.PURSE, Daily.next(lord));
        assertTrue(order(new Order.TakeGift()).ok());
        realm.dawn(DAY + 3);
        assertFalse(order(new Order.TakeGift()).ok(), "a clock that goes back brings no gift");
        realm.dawn(DAY + 4);
        assertTrue(order(new Order.TakeGift()).ok(), "but the next day does");
    }

    @Test
    void theGiftsStartAgainAfterTheLastOne() {
        int gems = lord.gems;
        for (Gift gift : Gift.values()) {
            realm.dawn(DAY + gift.ordinal());
            assertEquals(gift, Daily.next(lord));
            assertTrue(order(new Order.TakeGift()).ok());
        }
        assertTrue(lord.gems >= gems + 23);
        assertEquals(7, lord.prizes.size(), "the page shows each gift");
        realm.dawn(DAY + 30);
        assertEquals(Gift.HARVEST, Daily.next(lord));
    }

    @Test
    void aTaskPaysOneTimeAndAllThreeBringAChest() {
        realm.dawn(DAY);
        assertEquals(3, lord.errands.size());
        errand(Duty.WOOD, 50);
        lord.gems = 0;
        assertFalse(order(new Order.Claim(0)).ok());
        lord.did(Duty.WOOD, 60);
        assertTrue(order(new Order.Claim(0)).ok());
        assertFalse(order(new Order.Claim(0)).ok());
        assertFalse(order(new Order.Claim(3)).ok());
        assertFalse(order(new Order.Claim(-1)).ok());
        assertEquals(Duty.GEMS, lord.gems);
        assertTrue(lord.prizes.isEmpty());
        for (Errand errand : lord.errands) lord.did(errand.duty(), errand.amount());
        assertTrue(order(new Order.Claim(2)).ok());
        assertTrue(lord.prizes.isEmpty());
        assertTrue(order(new Order.Claim(1)).ok());
        assertEquals(1, lord.prizes.size());
    }

    @Test
    void theNextDayPaysWhatThePlayerForgot() {
        realm.dawn(DAY);
        errand(Duty.FOOD, 10);
        lord.did(Duty.FOOD, 10);
        lord.gems = 0;
        realm.dawn(DAY + 1);
        assertEquals(Duty.GEMS, lord.gems);
        assertTrue(lord.errands.stream().noneMatch(e -> e.isPaid() || Daily.isDone(lord, e)));
    }

    @Test
    void theTownCountsItsDeeds() {
        Steward steward = new Steward(realm);
        steward.play(12_000);
        for (Duty duty : List.of(Duty.FOOD, Duty.WOOD, Duty.BUILD, Duty.CHEST, Duty.SOLDIERS)) assertTrue(lord.deeds[duty.ordinal()] > 0, duty + " " + Arrays.toString(lord.deeds));
        Unit wolf = realm.add(Realm.WILD, Kind.WOLF, centre.x - 2.5, centre.y - 2.5);
        Unit knight = realm.add(P, Kind.KNIGHT, centre.x - 1.5, centre.y - 2.5);
        int fights = lord.deeds[Duty.FIGHT.ordinal()];
        order(new Order.Attack(List.of(knight.id), wolf.id));
        run(200);
        assertTrue(lord.deeds[Duty.FIGHT.ordinal()] > fights || realm.units.get(wolf.id) == null);
    }

    @Test
    void theTasksFitTheTown() {
        for (int i = 1; i <= 60; i++) {
            realm.dawn(DAY + i);
            assertTrue(lord.errands.stream().noneMatch(e -> e.duty() == Duty.FIGHT || e.duty() == Duty.MISSION || e.duty() == Duty.CHEST), "no rivals and no hall");
        }
    }

    @Test
    void theRivalsHaveNoMerchant() {
        Realm large = new Realm(3, Realm.SIZE, 1, Level.NORMAL);
        for (int i = 0; i < 50; i++) large.advance();
        assertEquals(6, large.lords.getFirst().wares.size());
        assertTrue(large.lords.getLast().wares.isEmpty());
        large.lords.getLast().gems = 50;
        assertFalse(large.execute(1, new Order.Renew()).ok());
    }
}
