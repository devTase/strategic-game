package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** A small village of the town on an island of the unknown sea. Nobody can attack or take it. */
final class Colony implements Serializable {
    private static final long serialVersionUID = 1;
    private static final int MINUTE = 60 * Realm.TICKS_PER_SECOND;
    /** The goods of each level of the camp in one minute. */
    static final int GOODS = 10;
    static final double SIGNAL = .04;
    /** Ticks until a new colony is ready. */
    static final int READY = 3 * MINUTE;
    /** A storm without a wall, and what each level of the wall takes from it. */
    private static final int STORM = 10 * MINUTE;
    private static final int SHORTER = 3 * MINUTE / 2;

    final int number;
    /** Its point on the chart. */
    final int mark;
    final Isle kind;
    final String name;
    final int[] levels = new int[Hut.values().length];
    /** Ticks until the colony itself is ready. */
    int left = READY;
    /** The building with work on its next level, or null, and the ticks that are left. */
    Hut work;
    int workLeft;
    /** Ticks until the next storm, and until the end of the one that is there now. */
    int stormIn;
    int stormLeft;

    Colony(int number, Mark mark, int stormIn) {
        this.number = number;
        this.mark = mark.id;
        this.kind = mark.land.kind;
        this.name = mark.land.name;
        this.stormIn = stormIn;
        levels[Hut.CAMP.ordinal()] = 1;
    }

    int level(Hut hut) {
        return levels[hut.ordinal()];
    }

    boolean works() {
        return left == 0 && stormLeft == 0;
    }

    /** What the camp sends in one second. */
    double perSecond(Stuff stuff) {
        return GOODS * level(Hut.CAMP) * kind.share(stuff) / 60;
    }

    /** The special good as a part of one, or 0 during a storm. */
    double good() {
        return works() ? kind.percent * level(Hut.WORKSHOP) / 100.0 : 0;
    }

    double signal() {
        return left == 0 ? SIGNAL * level(Hut.SIGNAL) : 0;
    }

    /** The ticks of a storm behind a wall of this level. */
    static int storm(int level) {
        return STORM - SHORTER * level;
    }

    static String words(int ticks) {
        double minutes = (double) ticks / MINUTE;
        return minutes == Math.rint(minutes) ? (int) minutes + " minutes" : minutes + " minutes";
    }
}
