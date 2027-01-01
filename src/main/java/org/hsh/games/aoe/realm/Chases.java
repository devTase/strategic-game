package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.List;

/** The enormous boss of a clan: when it comes and goes, the attacks of the members, and what each town gets. */
final class Chases {
    /** Real days before a boss goes away. */
    static final int DAYS = 7;
    /** After a longer time without the player only so many days count. */
    static final int LONGEST = 30;
    /** Attacks for each real day: the player, and each other town. */
    static final int ATTACKS = 3;
    static final int OTHERS = 2;
    /** Health for each town of the clan, in the Feudal Age and before. */
    private static final int HEALTH = 10_000;
    /** A normal attack of a town in the Feudal Age, and how different two of them are. */
    private static final int BLOW = 1000;
    private static final double SPREAD = .3;
    /** Health, damage and gold for each later age. */
    private static final double AGE = .3;
    /** The prize for all of the damage. */
    private static final int GOLD = 2000;
    private static final int GEMS = 100;
    private static final double ROYAL_PART = .2;
    private static final double CHEST_PART = .05;
    /** Points for the clan. */
    private static final int POINTS = 5;
    private static final int WIN = 100;
    /** On the first day the members attack one after the other. */
    private static final int PAUSE = 900;
    private static final int MORE = 1800;
    private static final int MOST_FALLS = 3;

    private final Realm realm;
    private final Lord lord;
    private final Fellowship all;

    Chases(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        this.all = lord.fellowship;
    }

    // --- The boss

    /** A new boss for the clan, with all attacks of this day. */
    void begin() {
        int health = all.clan.towns.stream().mapToInt(t -> health(realm.lords.get(t))).sum();
        Behemoth boss = Behemoth.values()[all.chases % Behemoth.values().length];
        all.chase = new Chase(++all.chases, boss, health, DAYS, (int) Math.round(GOLD * factor(lord.age, 0)), GEMS);
        all.strikeAt = realm.ticks() + PAUSE;
        refill();
    }

    private void refill() {
        all.left.clear();
        for (int town : all.clan.towns) all.left.put(town, attacks(town));
    }

    private int attacks(int town) {
        return town == lord.id ? ATTACKS : OTHERS;
    }

    private static double factor(Age age, int least) {
        return 1 + AGE * Math.max(least, age.ordinal() - Age.FEUDAL.ordinal());
    }

    private static int health(Lord town) {
        return (int) Math.round(HEALTH * factor(town.age, 0));
    }

    /** A new member makes the boss stronger, so nobody gets an easy prize with a clan that grows. */
    void welcome(Lord town) {
        if (all.chase == null) return;
        all.chase.most += health(town);
        all.chase.health += health(town);
        all.left.put(town.id, OTHERS);
    }

    // --- The attacks

    /** The damage of a normal attack of a town in this age. */
    static double blow(Age age) {
        return BLOW * factor(age, -1);
    }

    /** One time each second. */
    void check() {
        boolean isBusy = all.ordeal != null && !all.ordeal.isOver;
        if (all.chase == null || isBusy || realm.ticks() < all.strikeAt) return;
        all.strikeAt = realm.ticks() + PAUSE + all.luck.nextInt(MORE);
        List<Integer> ready = new Clans(realm, lord).others().stream().filter(t -> all.left(t) > 0).toList();
        if (!ready.isEmpty()) strike(ready.get(all.luck.nextInt(ready.size())));
    }

    /** A member attacks the boss. The player sees only the damage. */
    void strike(int town) {
        all.left.merge(town, -1, Integer::sum);
        land(town, (int) Math.round(blow(realm.lords.get(town).age) * (1 - SPREAD / 2 + SPREAD * all.luck.nextDouble())));
    }

    /** The damage of one attack. */
    void land(int town, int damage) {
        if (damage <= 0) return;
        all.chase.hurt(town, damage);
        new Clans(realm, lord).earn(POINTS);
        if (all.chase.health > 0) return;
        new Clans(realm, lord).earn(WIN);
        settle(true);
    }

    // --- The end

    /** Each town gets the part of the prize that it has of the damage. */
    private void settle(boolean isWon) {
        Chase chase = all.chase;
        all.chase = null;
        List<List<Integer>> shares = new ArrayList<>();
        for (int town : chase.done.keySet()) {
            if (!all.clan.towns.contains(town)) continue;
            int gold = (int) Math.round(chase.gold * chase.part(town));
            realm.lords.get(town).stock[Stuff.GOLD.ordinal()] += gold;
            shares.add(List.of(town, (int) Math.round(100 * chase.part(town)), gold));
        }
        double part = chase.part(lord.id);
        int gems = (int) Math.round(chase.gems * part);
        Goods chest = part >= ROYAL_PART ? Goods.ROYAL : part >= CHEST_PART ? Goods.CHEST : null;
        lord.gems += gems;
        all.falls.add(new Fellowship.Fall(chase.number, chase.boss, isWon, (int) Math.round(100 * part), (int) Math.round(chase.gold * part), gems, chest, shares));
        while (all.falls.size() > MOST_FALLS) all.falls.removeFirst();
        lord.tell(isWon ? Notice.Tone.GOOD : Notice.Tone.NEWS, isWon ? "Your clan defeats " + chase.boss.label + "." : chase.boss.label + " goes away.", -1, -1);
        if (chest != null) realm.fortune.open(lord, chest == Goods.ROYAL, -1, -1);
    }

    // --- Real days

    /** Some real days are over. The members use all their attacks, also the ones of today, and the player gets new ones. */
    void pass(int days) {
        if (days <= 0) return;
        if (all.ordeal != null && !all.ordeal.isOver) new Ordeals(realm, lord).finish();
        rush();
        for (int i = 0; i < days; i++) {
            if (all.chase != null && --all.chase.days <= 0) settle(false);
            if (all.chase == null) begin();
            else refill();
            rush();
        }
    }

    /** The members use the attacks that they have. */
    private void rush() {
        for (int town : new Clans(realm, lord).others()) while (all.chase != null && all.left(town) > 0) strike(town);
    }
}
