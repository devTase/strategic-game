package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** What the player makes from other things: new things from parts, a better thing from four, and a better hero from some. */
final class Smithy {
    /** So many things of one category become one of the next. */
    static final int FUSE = 4;
    /** The cards that make one hero of the next category. The first card of a hero is the hero. */
    static final int[] RECYCLE = {4, 4, 5, 8};
    /** For each category of a new thing. */
    private static final int[] FIRST = {6, 12, 20, 30};
    private static final int[] SECOND = {0, 4, 8, 14};
    private static final int[] DUST = {0, 0, 1, 4};
    private static final int[] HEARTS = {0, 0, 0, 1};
    private static final int[] GOLD = {50, 150, 400, 1000};
    /** Star dust for new traits. */
    static final int[] REFORGE = {1, 1, 2, 3};

    private final Realm realm;
    private final Lord lord;

    Smithy(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
    }

    /** The parts for a new thing, in the order of {@link Part}. */
    static int[] parts(Slot slot, Rarity rarity) {
        int[] parts = new int[Part.values().length];
        int level = rarity.ordinal();
        parts[slot.first.ordinal()] += FIRST[level];
        parts[slot.second.ordinal()] += SECOND[level];
        parts[Part.DUST.ordinal()] += DUST[level];
        parts[Part.HEART.ordinal()] += HEARTS[level];
        return parts;
    }

    static int gold(Rarity rarity) {
        return GOLD[rarity.ordinal()];
    }

    Reply forge(Order.Forge o) {
        if (o.rarity() == Rarity.MYTHIC) return Reply.no("Nobody can make such a thing.");
        if (realm.census.sites(lord.id).stream().noneMatch(s -> s.isReady && s.structure == Structure.BLACKSMITH)) return Reply.no("You need a blacksmith.");
        int[] parts = parts(o.slot(), o.rarity());
        for (Part part : Part.values()) if (lord.parts[part.ordinal()] < parts[part.ordinal()]) return Reply.no("You need more: " + part.label + ".");
        Price gold = new Price(0, 0, gold(o.rarity()), 0);
        if (!lord.canPay(gold)) return Reply.no(lord.missing(gold));
        if (isFull(1)) return Reply.no("Your inventory is full.");
        lord.pay(gold);
        for (int i = 0; i < parts.length; i++) lord.parts[i] -= parts[i];
        make(o.slot(), o.rarity());
        return Reply.OK;
    }

    /** The new thing is for the same slot as the first one. */
    Reply fuse(Order.Fuse o) {
        List<Gear> things = lord.bag.stream().filter(g -> o.gears().contains(g.id())).toList();
        if (o.gears().size() != FUSE || things.size() != FUSE) return Reply.no("Choose " + FUSE + " things from your inventory.");
        Rarity rarity = things.getFirst().rarity();
        if (things.stream().anyMatch(g -> g.rarity() != rarity)) return Reply.no("All of them must have the same category.");
        if (rarity.ordinal() >= Rarity.LEGENDARY.ordinal()) return Reply.no("There is no better category for things.");
        Slot slot = things.stream().filter(g -> g.id() == o.gears().getFirst()).findFirst().orElseThrow().slot();
        lord.bag.removeAll(things);
        make(slot, Rarity.values()[rarity.ordinal() + 1]);
        return Reply.OK;
    }

    /** The same thing gets new traits. */
    Reply reforge(Order.Reforge o) {
        Gear gear = lord.bag.stream().filter(g -> g.id() == o.gear()).findFirst().orElse(null);
        if (gear == null) return Reply.no("This is not in your inventory.");
        int dust = REFORGE[gear.rarity().ordinal()];
        if (lord.parts[Part.DUST.ordinal()] < dust) return Reply.no("You need more: " + Part.DUST.label + ".");
        lord.parts[Part.DUST.ordinal()] -= dust;
        Gear fresh = gear.rolled(luck());
        // A common thing without a trait would be a loss.
        while (fresh.traits().isEmpty()) fresh = gear.rolled(luck());
        Gear next = fresh;
        lord.bag.replaceAll(g -> g == gear ? next : g);
        return Reply.OK;
    }

    /** {@code part} is null for all of them. */
    Reply sell(Order.SellParts o) {
        int gold = 0;
        for (Part part : Part.values()) {
            if (o.part() != null && o.part() != part) continue;
            gold += part.gold * lord.parts[part.ordinal()];
            lord.parts[part.ordinal()] = 0;
        }
        if (gold == 0) return Reply.no("You have no materials.");
        lord.stock[Stuff.GOLD.ordinal()] += gold;
        return Reply.OK;
    }

    /** Some heroes leave the town, and a better one comes, who learned the half of what the best of them knew. */
    Reply recycle(Order.Recycle o) {
        List<Hero> heroes = o.heroes().stream().distinct().map(lord::hero).toList();
        if (heroes.isEmpty() || heroes.contains(null)) return Reply.no("You do not have this hero.");
        Rarity rarity = heroes.getFirst().champion.rarity;
        String obstacle = obstacle(heroes, rarity);
        if (obstacle != null) return Reply.no(obstacle);
        List<Champion> next = next(Rarity.values()[rarity.ordinal() + 1]);
        if (next.isEmpty()) return Reply.no("You have all heroes of the next category, with all stars.");
        for (Hero hero : heroes) leave(hero);
        Champion champion = next.get(luck().nextInt(next.size()));
        realm.fortune.card(lord, champion);
        Hero hero = lord.hero(champion);
        hero.level = Math.max(hero.level, heroes.stream().mapToInt(h -> h.level).max().orElse(1) / 2);
        return Reply.OK;
    }

    private String obstacle(List<Hero> heroes, Rarity rarity) {
        if (rarity == Rarity.MYTHIC) return "Nobody is better than a mythic hero.";
        if (heroes.stream().anyMatch(h -> h.champion.rarity != rarity)) return "All of them must have the same category.";
        if (heroes.stream().anyMatch(h -> h.champion.isFromStory())) return "This hero came with the story, and stays.";
        if (heroes.stream().anyMatch(h -> h.unit != 0)) return "Send these heroes to the hall first.";
        if (lord.duel != null) return "Your people are in the arena.";
        int need = RECYCLE[rarity.ordinal()];
        if (heroes.stream().mapToInt(Hero::allCards).sum() < need) return "You need heroes with " + need + " cards together.";
        return isFull(heroes.stream().mapToInt(h -> h.gear.size()).sum()) ? "Your inventory is full." : null;
    }

    /** Who the town does not have yet, or else who can get one more star. */
    private List<Champion> next(Rarity rarity) {
        List<Champion> all = Arrays.stream(Champion.values()).filter(c -> c.rarity == rarity && !c.isFromStory()).toList();
        List<Champion> free = all.stream().filter(c -> lord.hero(c) == null).toList();
        return free.isEmpty() ? all.stream().filter(c -> lord.hero(c).cardsNeeded() > 0).toList() : free;
    }

    private void leave(Hero hero) {
        lord.bag.addAll(hero.gear.values());
        lord.heroes.remove(hero);
        for (Pet pet : lord.pets) if (pet.master == hero.champion) pet.master = null;
    }

    /** A thing from the story, for any slot. */
    void gift(Rarity rarity) {
        make(Slot.values()[luck().nextInt(Slot.values().length)], rarity);
    }

    private void make(Slot slot, Rarity rarity) {
        realm.fortune.thing(lord, new Gear(++lord.lastGear, slot, rarity, rarity.power + luck().nextInt(3), Trait.roll(rarity, luck())));
    }

    private boolean isFull(int more) {
        return lord.bag.size() + more > Fortune.BAG;
    }

    private Random luck() {
        return lord.luck(realm.ticks());
    }
}
