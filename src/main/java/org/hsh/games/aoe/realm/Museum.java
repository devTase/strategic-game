package org.hsh.games.aoe.realm;

/** The things on show in the museum, and the medals of the town. */
final class Museum {
    /** Gold that the visitors pay in each second for one thing. */
    private static final double TICKET = .1;

    /** What a complete collection adds. The museum must be there. */
    static double bonus(Lord lord, Trove trove) {
        return lord.hasMuseum && lord.finds.containsAll(trove.finds()) ? trove.bonus : 0;
    }

    /** One time each second. */
    static void check(Realm realm, Lord lord) {
        if (lord.hasMuseum) lord.stock[Stuff.GOLD.ordinal()] += TICKET * lord.finds.size() * (1 + lord.gain(Research.PATRONS) + realm.upgrades.best(lord.id, Structure.MUSEUM));
        int reached = 0;
        for (Medal medal : Medal.values()) reached += medal.level(lord);
        if (reached > lord.medalsKnown) lord.tell(Notice.Tone.GOOD, "A new medal waits for you in the museum.", -1, -1);
        lord.medalsKnown = reached;
    }
}
