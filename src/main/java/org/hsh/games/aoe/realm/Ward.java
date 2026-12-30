package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** The ring of light around the town of the player. No enemy can go in or hurt somebody in it. */
final class Ward implements Serializable {
    private static final long serialVersionUID = 1;

    double x;
    double y;
    double radius;
    /** The tick when it goes away. */
    int until;
    /** The free ring of a small town. It stays until the town is large enough. */
    boolean isShelter;

    Ward(int until) {
        this.until = until;
    }

    boolean covers(double px, double py) {
        double dx = px - x;
        double dy = py - y;
        return dx * dx + dy * dy <= radius * radius;
    }

    void shift(int dx, int dy) {
        x += dx;
        y += dy;
    }
}
