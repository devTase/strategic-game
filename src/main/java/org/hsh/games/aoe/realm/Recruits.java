package org.hsh.games.aoe.realm;

import java.util.List;

/** The battalions in the town: how large they can be, what they cost, and the recruits who come. */
record Recruits(Realm realm, Lord lord) {
    /** The first level of the Age of the Crown: a king needs an army, and three ages are left to make it large. */
    static final int FIRST = Upgrades.first(Age.CROWN);
    private static final int SMALLEST = 1000;
    private static final int LARGEST = 20_000;
    private static final int SLOTS = 3;
    /** A full battalion costs so much more with each level, but it grows faster than its price. */
    private static final double MORE_PRICE = .18;
    /** The time until a new battalion is complete, for the first level and for each one after it. */
    private static final int TICKS = 1800;
    private static final int MORE_TICKS = 230;

    int level() {
        return realm.upgrades.town(lord);
    }

    boolean isOpen() {
        return level() >= FIRST;
    }

    /** Soldiers of a full battalion: 1,000 at the first level and 20,000 at the last one. Each level adds about a quarter. */
    static int most(int level) {
        double part = (Math.max(level, FIRST) - FIRST) / (double) (Upgrades.MOST - FIRST);
        return (int) Math.round(SMALLEST * Math.pow((double) LARGEST / SMALLEST, part) / 100) * 100;
    }

    /** One more battalion with each of the next two ages. */
    static int slots(int level) {
        if (level < FIRST) return 0;
        return SLOTS + (level >= Upgrades.first(Age.STEEL) ? 1 : 0) + (level >= Upgrades.first(Age.POWDER) ? 1 : 0);
    }

    static Price price(Arm arm, int level) {
        return arm.price.scaled(1 + MORE_PRICE * (level - FIRST));
    }

    static int ticks(int level) {
        return TICKS + MORE_TICKS * (level - FIRST);
    }

    /** Recruits for each tick. */
    static double rate(int level) {
        return (double) most(level) / ticks(level);
    }

    /** What the soldiers cost that are missing in a battalion. */
    Price price(Battalion battalion) {
        double part = (double) missing(battalion) / most(level());
        return price(battalion.arm, level()).scaled(part);
    }

    int missing(Battalion battalion) {
        return Math.max(0, most(level()) - battalion.target);
    }

    /** The recruits of so many ticks, also while the player is away. */
    void pass(int ticks) {
        if (isOpen()) for (Battalion battalion : lord.host.battalions) battalion.grow(rate(level()) * ticks);
    }

    Reply raise(Arm arm) {
        if (!isOpen()) return Reply.no("Your town center needs level " + FIRST + ".");
        if (lord.host.battalions.size() >= slots(level())) return Reply.no("Your town cannot lead more battalions.");
        Price price = price(arm, level());
        if (!lord.canPay(price)) return Reply.no(lord.missing(price));
        lord.pay(price);
        Battalion battalion = new Battalion(++lord.host.lastBattalion, arm);
        battalion.target = most(level());
        lord.host.battalions.add(battalion);
        return Reply.OK;
    }

    /** Fills one battalion, or with number 0 all of them, as long as the town can pay. */
    Reply fill(int id) {
        List<Battalion> wish = lord.host.battalions.stream().filter(b -> (id == 0 || b.id == id) && missing(b) > 0).toList();
        if (wish.isEmpty()) return Reply.no("No soldiers are missing.");
        if (!lord.canPay(price(wish.getFirst()))) return Reply.no(lord.missing(price(wish.getFirst())));
        for (Battalion battalion : wish) {
            Price price = price(battalion);
            if (!lord.canPay(price)) break;
            lord.pay(price);
            battalion.target = most(level());
        }
        return Reply.OK;
    }

    Reply disband(int id) {
        Battalion battalion = lord.host.battalion(id);
        if (battalion == null) return Reply.no("There is no such battalion.");
        if (lord.host.war != null) return Reply.no("Your battalions are in a war.");
        lord.host.battalions.remove(battalion);
        return Reply.OK;
    }

    /** A hero leads one battalion. Null takes the leader away. */
    Reply lead(int id, Champion hero) {
        Battalion battalion = lord.host.battalion(id);
        if (battalion == null) return Reply.no("There is no such battalion.");
        if (lord.host.war != null) return Reply.no("Your battalions are in a war.");
        if (hero != null && lord.hero(hero) == null) return Reply.no("You do not have this hero.");
        for (Battalion other : lord.host.battalions) if (hero != null && other.hero == hero) other.hero = null;
        battalion.hero = hero;
        return Reply.OK;
    }
}
