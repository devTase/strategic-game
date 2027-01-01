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
    static final double ROYAL_PART = .2;
    static final double CHEST_PART = .05;
    /** Points for the clan. */
    private static final int POINTS = 5;
    private static final int WIN = 100;
    /** On the first day the members attack one after the other. */
    private static final int PAUSE = 900;
    private static final int MORE = 1800;
    private static final int MOST_FALLS = 3;

    private final Realm realm;
    private final Lord lord;
    private final Fellowship fellowship;

    Chases(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        this.fellowship = lord.fellowship;
    }

    // --- The boss

    /** A new boss for the clan, with all attacks of this day. */
    void begin() {
        int health = fellowship.clan.towns.stream().mapToInt(t -> health(realm.lords.get(t))).sum();
        Behemoth boss = Behemoth.values()[fellowship.chases % Behemoth.values().length];
        fellowship.chase = new Chase(++fellowship.chases, boss, health, DAYS, (int) Math.round(GOLD * factor(lord.age, 0)), GEMS);
        fellowship.strikeAt = realm.ticks() + PAUSE;
        refill();
    }

    private void refill() {
        fellowship.left.clear();
        for (int town : fellowship.clan.towns) fellowship.left.put(town, attacks(town));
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
        if (fellowship.chase == null) return;
        fellowship.chase.most += health(town);
        fellowship.chase.health += health(town);
        fellowship.left.put(town.id, OTHERS);
    }

    // --- The attacks

    /** The damage of a normal attack of a town in this age. */
    static double blow(Age age) {
        return BLOW * factor(age, -1);
    }

    /** One time each second. */
    void check() {
        boolean isBusy = fellowship.ordeal != null && !fellowship.ordeal.isOver;
        if (fellowship.chase == null || isBusy || realm.ticks() < fellowship.strikeAt) return;
        fellowship.strikeAt = realm.ticks() + PAUSE + fellowship.luck.nextInt(MORE);
        List<Integer> ready = new Clans(realm, lord).others().stream().filter(t -> fellowship.left(t) > 0).toList();
        if (!ready.isEmpty()) strike(ready.get(fellowship.luck.nextInt(ready.size())));
    }

    /** A member attacks the boss. The player sees only the damage. */
    void strike(int town) {
        fellowship.left.merge(town, -1, Integer::sum);
        land(town, (int) Math.round(blow(realm.lords.get(town).age) * (1 - SPREAD / 2 + SPREAD * fellowship.luck.nextDouble())));
    }

    /** The damage of one attack. */
    void land(int town, int damage) {
        if (damage <= 0) return;
        fellowship.chase.hurt(town, damage);
        new Clans(realm, lord).earn(POINTS);
        if (fellowship.chase.health > 0) return;
        new Clans(realm, lord).earn(WIN);
        settle(true);
    }

    // --- The end

    /** The boss is gone. The clan gets its prize, and the player sees the end. */
    private void settle(boolean isWon) {
        Chase chase = fellowship.chase;
        fellowship.chase = null;
        List<List<Integer>> shares = share(chase);
        double part = chase.part(lord.id);
        int gems = (int) Math.round(chase.gems * part);
        Goods chest = chest(part);
        lord.gems += gems;
        fellowship.falls.add(new Fellowship.Fall(chase.number, chase.boss, isWon, (int) Math.round(100 * part), (int) Math.round(chase.gold * part), gems, chest, shares));
        while (fellowship.falls.size() > MOST_FALLS) fellowship.falls.removeFirst();
        if (isWon) lord.tell(Notice.Tone.GOOD, "Your clan defeats " + chase.boss.label + ".", -1, -1);
        else lord.tell(Notice.Tone.NEWS, chase.boss.label + " goes away.", -1, -1);
        if (chest != null) realm.fortune.open(lord, chest == Goods.ROYAL, -1, -1);
    }

    /** Each town of the clan gets the part of the gold that it has of the damage. Gives {town, percent, gold} for each one. */
    private List<List<Integer>> share(Chase chase) {
        List<List<Integer>> shares = new ArrayList<>();
        for (int town : chase.done.keySet()) {
            if (!fellowship.clan.towns.contains(town)) continue;
            int gold = (int) Math.round(chase.gold * chase.part(town));
            realm.lords.get(town).stock[Stuff.GOLD.ordinal()] += gold;
            shares.add(List.of(town, (int) Math.round(100 * chase.part(town)), gold));
        }
        return shares;
    }

    /** The chest for a part of the damage, or null. */
    private static Goods chest(double part) {
        if (part >= ROYAL_PART) return Goods.ROYAL;
        return part >= CHEST_PART ? Goods.CHEST : null;
    }

    // --- Real days

    /** Some real days are over. The members use all their attacks, also the ones of today, and the player gets new ones. */
    void pass(int days) {
        if (days <= 0) return;
        if (fellowship.ordeal != null && !fellowship.ordeal.isOver) new Ordeals(realm, lord).finish();
        rush();
        for (int i = 0; i < days; i++) {
            if (fellowship.chase != null && --fellowship.chase.days <= 0) settle(false);
            if (fellowship.chase == null) begin();
            else refill();
            rush();
        }
    }

    /** The members use the attacks that they have. */
    private void rush() {
        for (int town : new Clans(realm, lord).others()) while (fellowship.chase != null && fellowship.left(town) > 0) strike(town);
    }
}
