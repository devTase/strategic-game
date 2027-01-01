package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** The resistance of a town against the player after a great battle. A town without one of these has {@link #MOST}. */
final class Resolve implements Serializable {
    private static final long serialVersionUID = 1;
    static final int MOST = 100;
    /** It begins to grow again after this time without a battle, by 1 in each {@link #STEP}. */
    private static final int QUIET = 6000;
    static final int STEP = 600;

    int left = MOST;
    private int wait;

    /** A battle against this town ended. */
    void fought(int breach) {
        left = Math.max(0, left - breach);
        wait = QUIET + STEP;
    }

    /** A town without resistance waits for the decision of the player. */
    void pass(int ticks) {
        if (left == 0 || (wait -= ticks) > 0) return;
        left++;
        wait = STEP;
    }
}
