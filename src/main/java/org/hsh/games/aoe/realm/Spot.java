package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** One thing of the story on the land, with its place in tiles. */
final class Spot implements Serializable {
    private static final long serialVersionUID = 1;

    final Prop prop;
    double x;
    double y;
    /** Where the cat was before. The same as the place for all others. */
    double fromX;
    double fromY;
    /** The tick when it came to this place. */
    int since;
    /** Seconds that somebody stood there. */
    int work;
    boolean isDone;

    Spot(Prop prop, double x, double y, int tick) {
        this.prop = prop;
        this.x = x;
        this.y = y;
        fromX = x;
        fromY = y;
        since = tick;
    }

    double gap(double px, double py) {
        return Math.hypot(px - x, py - y);
    }

    void run(double toX, double toY, int tick) {
        fromX = x;
        fromY = y;
        x = toX;
        y = toY;
        since = tick;
    }

    void shift(int dx, int dy) {
        x += dx;
        y += dy;
        fromX += dx;
        fromY += dy;
    }
}
