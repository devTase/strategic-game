package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** The way to a treasure. Each clue leads to a place, and the treasure is at the last one. */
final class Hunt implements Serializable {
    private static final long serialVersionUID = 1;
    static final int STEPS = 3;

    /** 1 to {@link #STEPS}. */
    int step;
    /** The tile where a hero must dig. */
    int x;
    int y;
    /** The middle of the circle that the player knows. The place is somewhere in it. */
    double circleX;
    double circleY;
    String clue = "";
    /** A hero was near enough to see the place. */
    boolean isSeen;
    /** Seconds that a hero dug here. */
    int dug;

    void shift(int dx, int dy) {
        x += dx;
        y += dy;
        circleX += dx;
        circleY += dy;
    }
}
