package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** Soldiers of a town for the great battles. They are a number and not units, so the map stays fast and they need no room. */
final class Battalion implements Serializable {
    private static final long serialVersionUID = 1;

    final int id;
    final Arm arm;
    /** Who is ready now. */
    double soldiers;
    /** So many the town paid for. The recruits come one after the other until then. */
    int target;
    /** The hero who leads it, or null. */
    Champion hero;

    Battalion(int id, Arm arm) {
        this.id = id;
        this.arm = arm;
    }

    int ready() {
        return (int) soldiers;
    }

    void grow(double recruits) {
        soldiers = Math.min(target, soldiers + recruits);
    }

    /** Losses stay lost, until the town pays for new ones. */
    void lose(int fallen) {
        soldiers = Math.max(0, soldiers - fallen);
        target = Math.max(0, target - fallen);
    }
}
