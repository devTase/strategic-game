package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** Oona on her way to the First Hearth. */
final class Walk implements Serializable {
    private static final long serialVersionUID = 1;
    static final int HEALTH = 100;
    static final double SPEED = .075;

    /** The tiles of her way, and the next one. */
    final int[] way;
    int step;
    double x;
    double y;
    int health = HEALTH;
    /** She sits until somebody helps her. */
    boolean isHurt;
    /** Somebody walks with her, and no enemy is near. */
    boolean isLed;
    int attacks;

    Walk(int[] way, double x, double y) {
        this.way = way;
        this.x = x;
        this.y = y;
    }

    boolean isThere() {
        return step >= way.length;
    }

    double part() {
        return way.length == 0 ? 1 : (double) step / way.length;
    }

    /** Without health she sits down. */
    void hurt(long points) {
        health = (int) Math.max(0, health - points);
        if (health == 0) isHurt = true;
    }

    /** She stands up when she has all of her health again. */
    void heal(int points) {
        health = Math.min(HEALTH, health + points);
        if (health == HEALTH) isHurt = false;
    }

    /** One tick. */
    void go(int size) {
        if (!isLed || isHurt || isThere()) return;
        int row = way[step] / size;
        double dx = way[step] % size + .5 - x;
        double dy = row + .5 - y;
        double gap = Math.hypot(dx, dy);
        if (gap <= SPEED) step++;
        double part = gap <= SPEED ? 1 : SPEED / gap;
        x += dx * part;
        y += dy * part;
    }

    void shift(int dx, int dy, int before, int now) {
        x += dx;
        y += dy;
        for (int i = 0; i < way.length; i++) way[i] = Horizon.moved(way[i], dx, dy, before, now);
    }
}
