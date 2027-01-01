package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The merchant who visits the town of the player. The wares change after some time, and one of them is always cheap. */
final class Merchant {
    /** Gems to see new wares at once. */
    static final int RENEW = 5;
    private static final int STAY_TICKS = 7200;
    /** Loads and gifts become larger by this part with each age. */
    private static final double AGE = .35;
    private static final int LOAD = 250;
    private static final double LOAD_PRICE = 1.2;
    private static final int PURSE = 300;
    /** A thing costs this many times the gold that the player gets for it. */
    private static final int THING_PRICE = 8;
    /** Parts of 100 in the order of {@link Rarity}. */
    private static final int[] CARDS = {35, 40, 18, 7};
    private static final int[] THINGS = {0, 65, 27, 8};

    private final Realm realm;

    Merchant(Realm realm) {
        this.realm = realm;
    }

    /** One time each second. The rivals trade only on their market. */
    void check(Lord lord) {
        if (lord.id != Realm.PLAYER) return;
        boolean isNew = lord.wares.isEmpty() || realm.ticks() >= lord.waresUntil;
        // The first wares of a town have nothing for heroes. The hall changes that at once.
        boolean isHallNew = !isNew && lord.wares.stream().noneMatch(w -> w.goods() == Goods.CARD || w.goods() == Goods.THING) && realm.quests.hall(lord) != null;
        if (isNew || isHallNew) renew(lord);
    }

    void renew(Lord lord) {
        Random luck = lord.luck(realm.ticks());
        lord.wares.clear();
        List<Stuff> loads = new ArrayList<>(List.of(Stuff.FOOD, Stuff.WOOD, Stuff.STONE));
        Collections.shuffle(loads, luck);
        lord.wares.add(load(lord, loads.get(0), luck));
        if (realm.quests.hall(lord) != null) {
            lord.wares.add(luck.nextBoolean() ? load(lord, loads.get(1), luck) : purse(lord));
            lord.wares.add(thing(lord, luck));
            lord.wares.add(card(lord, luck));
            lord.wares.add(luck.nextInt(3) == 0 ? ware(lord, Goods.ROYAL, 0, Fortune.ROYAL_CHEST) : ware(lord, Goods.CHEST, asked(lord, Fortune.CHEST.gold()), 0));
            lord.wares.add(ware(lord, luck.nextBoolean() ? Goods.FEAST : Goods.DRUMS, 0, Goods.GEMS));
        } else {
            lord.wares.add(load(lord, loads.get(1), luck));
            lord.wares.add(load(lord, loads.get(2), luck));
            lord.wares.add(purse(lord));
            lord.wares.add(ware(lord, Goods.FEAST, 0, Goods.GEMS));
            lord.wares.add(ware(lord, Goods.DRUMS, 0, Goods.GEMS));
        }
        int best = luck.nextInt(lord.wares.size());
        int good = (best + 1 + luck.nextInt(lord.wares.size() - 1)) % lord.wares.size();
        lord.wares.set(best, lord.wares.get(best).cheaper(30 + 10 * luck.nextInt(3)));
        lord.wares.set(good, lord.wares.get(good).cheaper(10 + 5 * luck.nextInt(3)));
        lord.waresUntil = realm.ticks() + STAY_TICKS;
    }

    private static Ware ware(Lord lord, Goods goods, int gold, int gems) {
        return new Ware(++lord.lastWare, goods, null, null, null, 0, gold, gems, false);
    }

    /** The price in gold for a town that can haggle. */
    private static int asked(Lord lord, double gold) {
        return (int) Math.round(gold * (1 - lord.gain(Research.HAGGLING)));
    }

    private static Ware load(Lord lord, Stuff stuff, Random luck) {
        int amount = scaled(lord, (int) (LOAD * (.8 + .6 * luck.nextDouble())));
        int gold = asked(lord, amount / 100.0 * Rates.start()[stuff.ordinal()] * LOAD_PRICE);
        return new Ware(++lord.lastWare, Goods.LOAD, Price.only(stuff, amount), null, null, 0, gold, 0, false);
    }

    private static Ware purse(Lord lord) {
        return new Ware(++lord.lastWare, Goods.LOAD, Price.only(Stuff.GOLD, scaled(lord, PURSE)), null, null, 0, 0, Goods.GEMS, false);
    }

    private static Ware thing(Lord lord, Random luck) {
        Rarity rarity = roll(THINGS, luck);
        Slot slot = Slot.values()[luck.nextInt(Slot.values().length)];
        Gear gear = new Gear(++lord.lastGear, slot, rarity, rarity.power + luck.nextInt(3), Trait.roll(rarity, luck));
        return new Ware(++lord.lastWare, Goods.THING, null, gear, null, 0, asked(lord, (double) rarity.gold * THING_PRICE), 0, false);
    }

    private static Ware card(Lord lord, Random luck) {
        Rarity rarity = roll(CARDS, luck);
        List<Champion> all = Arrays.stream(Champion.values()).filter(c -> c.rarity == rarity && !c.isFromStory() && !isComplete(lord, c)).toList();
        if (all.isEmpty()) return thing(lord, luck);
        return new Ware(++lord.lastWare, Goods.CARD, null, null, all.get(luck.nextInt(all.size())), 0, 0, rarity.card, false);
    }

    /** True if one more card of this hero gives nothing. */
    private static boolean isComplete(Lord lord, Champion champion) {
        Hero hero = lord.hero(champion);
        return hero != null && hero.cardsNeeded() == 0;
    }

    private static Rarity roll(int[] parts, Random luck) {
        int roll = luck.nextInt(100);
        int index = 0;
        while (roll >= parts[index]) roll -= parts[index++];
        return Rarity.values()[index];
    }

    /** An amount for the first age becomes one for the age of the town. */
    static int scaled(Lord lord, int amount) {
        return (int) Math.round(amount * (1 + AGE * lord.age.ordinal()) / 10) * 10;
    }

    static Price scaled(Lord lord, Price price) {
        return new Price(scaled(lord, price.food()), scaled(lord, price.wood()), scaled(lord, price.gold()), scaled(lord, price.stone()));
    }

    /** Null if the town can have this, or the reason why not. */
    String obstacle(Lord lord, Ware ware) {
        if (ware.isSold()) return "You have this already.";
        if (lord.gems < ware.gems()) return "You need " + (ware.gems() - lord.gems) + " more gems.";
        Price gold = Price.only(Stuff.GOLD, ware.gold());
        if (!lord.canPay(gold)) return lord.missing(gold);
        if (ware.goods() == Goods.THING && lord.bag.size() >= Fortune.BAG) return "Your inventory is full.";
        if (ware.goods() == Goods.CARD && isComplete(lord, ware.hero())) return "This hero has all stars.";
        return null;
    }

    void sell(Lord lord, Ware ware) {
        lord.gems -= ware.gems();
        lord.pay(Price.only(Stuff.GOLD, ware.gold()));
        lord.wares.replaceAll(w -> w == ware ? w.sold() : w);
        lord.did(Duty.BUY, 1);
        switch (ware.goods()) {
            case LOAD -> lord.refund(ware.loot());
            case THING -> realm.fortune.thing(lord, ware.gear());
            case CARD -> realm.fortune.card(lord, ware.hero());
            case CHEST, ROYAL -> realm.fortune.open(lord, ware.goods() == Goods.ROYAL, -1, -1);
            case FEAST -> lord.feastUntil = Math.max(lord.feastUntil, realm.ticks()) + Goods.TICKS;
            case DRUMS -> lord.drumsUntil = Math.max(lord.drumsUntil, realm.ticks()) + Goods.TICKS;
        }
    }
}
