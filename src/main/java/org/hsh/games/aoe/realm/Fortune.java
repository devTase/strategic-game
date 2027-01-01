package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** The chests of the game. */
final class Fortune {
    static final Price CHEST = new Price(0, 0, 400, 0);
    static final int ROYAL_CHEST = 30;
    static final int BAG = 60;
    /** For a computer player. */
    private static final int RIVAL_BAG = 24;
    /** Parts of 100 for a card of a hero. The other chests have a thing. */
    private static final int CARDS = 40;
    /** Only the player finds mythic heroes: one in so many chests of each type. */
    static final int MYTHIC = 1500;
    static final int MYTHIC_ROYAL = 120;
    private static final int MAX_PRIZES = 12;

    private final Realm realm;
    private final Random random;

    Fortune(Realm realm) {
        this(realm, realm.random);
    }

    /** Chests with a different chance do not change the game of the others. */
    Fortune(Realm realm, Random random) {
        this.realm = realm;
        this.random = random;
    }

    void open(Lord lord, boolean isRoyal, double x, double y) {
        if (lord.id == Realm.PLAYER && lord.luck(realm.ticks()).nextInt(isRoyal ? MYTHIC_ROYAL : MYTHIC) == 0) {
            callMythic(lord, x, y);
            return;
        }
        Rarity rarity = rarity(isRoyal);
        if (random.nextInt(100) < CARDS) card(lord, rarity, x, y);
        else thing(lord, rarity, x, y);
    }

    private Rarity rarity(boolean isRoyal) {
        int roll = random.nextInt(100);
        for (Rarity rarity : Rarity.values()) {
            roll -= isRoyal ? rarity.royal : rarity.normal;
            if (roll < 0) return rarity;
        }
        return Rarity.COMMON;
    }

    /** One card of a hero. A town gets its first hero in this way. */
    void card(Lord lord, Rarity rarity, double x, double y) {
        List<Champion> all = Arrays.stream(Champion.values()).filter(c -> c.rarity == rarity && !c.isFromStory()).toList();
        card(lord, all.get(random.nextInt(all.size())), true, x, y);
    }

    /** A mythic hero. One that the town does not have is better. */
    void callMythic(Lord lord, double x, double y) {
        List<Champion> all = Arrays.stream(Champion.values()).filter(c -> c.rarity == Rarity.MYTHIC).toList();
        List<Champion> free = all.stream().filter(c -> lord.hero(c) == null).toList();
        List<Champion> choice = free.isEmpty() ? all : free;
        card(lord, choice.get(lord.luck(realm.ticks()).nextInt(choice.size())), true, x, y);
    }

    /** A card that the player bought. */
    void card(Lord lord, Champion champion) {
        card(lord, champion, false, -1, -1);
    }

    /** A new hero, or a star for one that the town has. For a hero with all stars there is a royal chest. */
    void star(Lord lord, Champion champion) {
        Hero hero = lord.hero(champion);
        if (hero != null && hero.cardsNeeded() == 0) {
            open(lord, true, -1, -1);
            return;
        }
        if (hero != null) hero.cards = hero.cardsNeeded() - 1;
        card(lord, champion);
    }

    private void card(Lord lord, Champion champion, boolean isChest, double x, double y) {
        Hero hero = lord.hero(champion);
        boolean isNew = hero == null;
        boolean isStar = !isNew && hero.addCard();
        if (isNew) lord.heroes.add(new Hero(champion));
        give(lord, champion, isNew, isStar, null, isChest);
        lord.tell(Notice.Tone.GOOD, isNew ? champion.label + " " + champion.title + " joins you." : isStar ? champion.label + " has a new star." : "A card of " + champion.label + ".", x, y);
    }

    private void thing(Lord lord, Rarity rarity, double x, double y) {
        Slot slot = Slot.values()[random.nextInt(Slot.values().length)];
        Gear gear = new Gear(++lord.lastGear, slot, rarity, rarity.power + random.nextInt(3));
        thing(lord, lord.id == Realm.PLAYER ? gear.rolled(lord.luck(realm.ticks())) : gear, true, x, y);
    }

    /** A thing that the player bought. */
    void thing(Lord lord, Gear gear) {
        thing(lord, gear, false, -1, -1);
    }

    private void thing(Lord lord, Gear gear, boolean isChest, double x, double y) {
        if (lord.bag.size() < (lord.id == Realm.PLAYER ? BAG : RIVAL_BAG)) lord.bag.add(gear);
        else lord.stock[Stuff.GOLD.ordinal()] += gear.rarity().gold;
        give(lord, null, false, false, gear, isChest);
        lord.tell(Notice.Tone.GOOD, lord.bag.contains(gear) ? "You find: " + gear.name() + "." : "Your inventory is full. You sell: " + gear.name() + ".", x, y);
    }

    private void give(Lord lord, Champion hero, boolean isNew, boolean isStar, Gear gear, boolean isChest) {
        if (!isChest) {
            show(lord, new Prize(++lord.prize, hero, isNew, isStar, gear, 0, 0, null, false, 0, null, null, null));
            return;
        }
        int more = lord.heroes.stream().anyMatch(h -> h.unit > 0 && h.champion.talent == Talent.GOLDHAND) ? 2 : 1;
        int gold = (int) Math.round((20 + 5 * random.nextInt(9)) * more * (1 + lord.gain(Research.TREASURE_LORE)));
        int gems = (1 + random.nextInt(4)) * more;
        lord.stock[Stuff.GOLD.ordinal()] += gold;
        lord.gems += gems;
        show(lord, new Prize(++lord.prize, hero, isNew, isStar, gear, gold, gems, null, false, 0, null, null, null));
    }

    /** What a squad brings from a mission. */
    void reward(Lord lord, Offer offer, boolean isLost, int fallen) {
        if (!isLost) {
            lord.refund(offer.loot());
            lord.gems += offer.gems();
        }
        show(lord, new Prize(++lord.prize, null, false, false, null, 0, 0, offer, isLost, fallen, null, null, null));
    }

    /** Tells about a gift that the town has already. */
    void show(Lord lord, String title, Price loot, int gems) {
        show(lord, new Prize(++lord.prize, null, false, false, null, 0, gems, null, false, 0, title, loot, null));
    }

    /** What a group brings from a dungeon. */
    void show(Lord lord, String title, Price loot, int gems, boolean isLost, int fallen) {
        show(lord, new Prize(++lord.prize, null, false, false, null, 0, gems, null, isLost, fallen, title, loot, null));
    }

    void relic(Lord lord, Relic relic) {
        show(lord, new Prize(++lord.prize, null, false, false, null, 0, 0, null, false, 0, null, null, relic));
    }

    static void show(Lord lord, Prize prize) {
        lord.prizes.addLast(prize);
        while (lord.prizes.size() > MAX_PRIZES) lord.prizes.removeFirst();
    }

    /** New chests on open ground, far from the towns. */
    void hide(int count) {
        for (int i = 0; i < count; i++) {
            for (int attempt = 0; attempt < 40; attempt++) {
                int x = 4 + random.nextInt(realm.size - 8);
                int y = 4 + random.nextInt(realm.size - 8);
                if (!isFree(x, y) || realm.sites.values().stream().anyMatch(s -> s.owner >= 0 && Math.hypot(s.x - x, s.y - y) < 14)) continue;
                realm.grow(Growth.CHEST, x, y);
                break;
            }
        }
    }

    /** One chest near a point, for the first way of a new hero. */
    void hide(double x, double y) {
        for (int attempt = 0; attempt < 40; attempt++) {
            int tx = (int) x + random.nextInt(7) - 3;
            int ty = (int) y + random.nextInt(7) - 3;
            if (!isFree(tx, ty)) continue;
            realm.grow(Growth.CHEST, tx, ty);
            return;
        }
    }

    private boolean isFree(int x, int y) {
        return realm.isOpen(x, y) && !realm.thrones.isTaken(x, y) && realm.terrain(x, y).canBuild && realm.nodeAt(x, y) == null && realm.siteAt(x, y) == null;
    }
}
