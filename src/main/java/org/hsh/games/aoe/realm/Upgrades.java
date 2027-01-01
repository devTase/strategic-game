package org.hsh.games.aoe.realm;

/**
 * The levels of the buildings. The level of the town center is the level of the town, and no other building can have a
 * better one. Each age has some levels, and the step into the next age gives the first level of that age.
 */
final class Upgrades {
    /** The best level. */
    static final int MOST = 32;
    /** Before this level no enemy attacks the town of the player. */
    static final int SAFE = 10;
    /** Levels of the town for one more person in the largest number of its age. */
    static final int LEVELS_FOR_PERSON = 2;
    private static final int PER_AGE = 3;
    /** Health for each level above the first one. */
    private static final double HEALTH = .03;
    /** The price as a part of the price of the building: the first step, and what each level adds. */
    private static final double PRICE = .3;
    private static final double MORE_PRICE = .1;
    /** The price for the town center, as a part of the price of the next age. The levels of the last age add a part each. */
    private static final double TOWN_PRICE = .14;
    private static final double LAST_PRICE = .5;
    private static final int TICKS = 100;
    private static final int MORE_TICKS = 30;

    private final Realm realm;

    Upgrades(Realm realm) {
        this.realm = realm;
    }

    static int first(Age age) {
        return 1 + PER_AGE * age.ordinal();
    }

    static int last(Age age) {
        return age.isLast() ? MOST : first(age.next()) - 1;
    }

    /** A new building is not worse than half of its town, so nobody starts from zero in a late age. */
    static int start(Structure structure, Age age) {
        if (structure.perk() == null) return 0;
        return structure == Structure.TOWN_CENTER ? first(age) : Math.max(1, first(age) / 2);
    }

    static double health(int level) {
        return 1 + HEALTH * Math.max(0, level - 1);
    }

    /** What the level of a building adds, as a part of one. */
    static double bonus(Site site) {
        Perk perk = site.structure.perk();
        return perk == null || site.level < 2 ? 0 : perk.percent * (site.level - 1) / 100;
    }

    /** The best bonus of this kind of building in the town. */
    double best(int owner, Structure structure) {
        return realm.census.sites(owner).stream().filter(s -> s.owner == owner && s.isReady && s.structure == structure).mapToDouble(Upgrades::bonus).max().orElse(0);
    }

    static int room(Site site) {
        return site.structure.room + (site.structure.perk() == Perk.HOME ? Math.max(0, site.level - 1) : 0);
    }

    /** All the room in the houses of a town. The age can permit fewer people. */
    int homes(Lord lord) {
        return realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady).mapToInt(Upgrades::room).sum();
    }

    /** The level of a town. A town that builds a new center keeps what its age gives. */
    int town(Lord lord) {
        return Math.max(first(lord.age), realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == Structure.TOWN_CENTER).mapToInt(s -> s.level).max().orElse(0));
    }

    /** The best level that a building of this town can have now. */
    int limit(Lord lord, Structure structure) {
        return structure == Structure.TOWN_CENTER ? last(lord.age) : town(lord);
    }

    /** The price of the next level. */
    static Price price(Site site, Age age) {
        if (site.structure != Structure.TOWN_CENTER) return site.structure.price.scaled(PRICE + MORE_PRICE * (site.level - 1));
        return age.isLast() ? age.price.scaled(LAST_PRICE * (1 + site.level - first(age))) : age.next().price.scaled(TOWN_PRICE);
    }

    static int ticks(Site site) {
        return TICKS + MORE_TICKS * site.level;
    }

    /** The same with what the town learned. */
    static int ticks(Site site, Lord lord, int tick) {
        return (int) Math.round(ticks(site) / (1 + lord.gain(Research.MASTER_MASONS) + lord.atlas.good(Isle.TURTLE) + Passes.speed(lord) + Parcels.masons(lord, tick)));
    }

    /** Null if the next level can start. The price is not a part of this. */
    String obstacle(Lord lord, Site site) {
        if (site == null || !site.isReady || site.structure.perk() == null) return "This has no levels.";
        if (site.levelAt != 0) return "The work on the next level goes on already.";
        if (site.level >= MOST) return "This is the best level.";
        if (site.level < limit(lord, site.structure)) return null;
        return site.structure == Structure.TOWN_CENTER ? "Advance to the " + lord.age.next().label + " first." : "Raise the level of your town center first.";
    }

    void start(Site site) {
        site.levelAt = realm.ticks() + ticks(site, realm.lords.get(site.owner), realm.ticks());
    }

    /** The work on the next level is complete. */
    void finish(Site site) {
        Lord lord = realm.lords.get(site.owner);
        site.levelAt = 0;
        site.level++;
        site.improve(lord.age);
        lord.fair.did(Merit.LEVEL, 1);
        if (site.structure == Structure.TOWN_CENTER) tell(lord, site);
    }

    /** The first level of a new age comes with the age. */
    void advance(Lord lord) {
        for (Site site : realm.sites.values()) {
            if (site.owner != lord.id) continue;
            if (site.structure == Structure.TOWN_CENTER) site.level = Math.max(site.level, first(lord.age));
            site.improve(lord.age);
        }
    }

    private void tell(Lord lord, Site site) {
        lord.tell(Notice.Tone.GOOD, "Your town is now level " + site.level + ".", site.centreX(), site.centreY());
    }

    /** Extra ticks of work now, so a queue is faster by this part. The sum over time is exact. */
    static int extra(int tick, double part) {
        return (int) (tick * part) - (int) ((tick - 1) * part);
    }

    /** Gives a building of an old save its level. */
    static void update(Site site, Lord lord) {
        if (site.level == 0) site.level = start(site.structure, lord.age);
    }
}
