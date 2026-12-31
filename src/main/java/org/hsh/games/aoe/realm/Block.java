package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** Some hundred soldiers of a battalion who stand, walk and fight together. The battle calculates them and not each soldier. */
final class Block implements Serializable {
    private static final long serialVersionUID = 1;
    static final double HEART = 100;

    final int id;
    final int corps;
    final int start;
    double men;
    double x;
    double y;
    double heading;
    double morale = HEART;
    Posture posture = Posture.STAND;
    /** The place in the formation. */
    int slot;
    /** The number of the nearest enemy, or -1. */
    int foe = -1;
    /** How far it ran since its last fight. Riders need a long way to charge. */
    double run;
    int chargeUntil;
    /** A block that ran away comes back one time. */
    boolean isRallied;
    /** Everybody hits at the same moment, so the hits of a tick wait here. */
    double wounds;
    double fear;

    Block(int id, int corps, int men) {
        this.id = id;
        this.corps = corps;
        this.start = men;
        this.men = men;
    }

    /** True if it still fights for its side. */
    boolean isStanding() {
        return posture != Posture.FLEE && posture != Posture.GONE;
    }

    double gap(Block other) {
        return Math.hypot(x - other.x, y - other.y);
    }
}
