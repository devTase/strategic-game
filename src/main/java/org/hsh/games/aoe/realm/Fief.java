package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** A town that the player rules. Its own people go on to play. */
final class Fief implements Serializable {
    private static final long serialVersionUID = 1;
    static final int MOST_UNREST = 100;

    final int town;
    /** The hero who governs it, or null. The hero has {@link Hero#AWAY} as its unit. */
    Champion hero;
    /** At {@link #MOST_UNREST} the town rebels. It grows only without a hero. */
    int unrest;
    private int wait = Resolve.STEP;
    /** Attacks and rebellions that did not succeed. */
    int held;

    Fief(int town) {
        this.town = town;
    }

    void pass(int ticks) {
        if (hero != null || unrest >= MOST_UNREST || (wait -= ticks) > 0) return;
        unrest++;
        wait = Resolve.STEP;
    }

    void calm() {
        unrest = 0;
        wait = Resolve.STEP;
    }
}
