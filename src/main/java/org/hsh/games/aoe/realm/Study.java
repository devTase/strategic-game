package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** The research that the university works on now. It keeps the time that is left, so it can wait and a town can move with it. */
final class Study implements Serializable {
    private static final long serialVersionUID = 1;

    final Research research;
    final Price paid;
    final int ticks;
    double left;

    Study(Research research, Price paid, int ticks) {
        this.research = research;
        this.paid = paid;
        this.ticks = ticks;
        this.left = ticks;
    }
}
