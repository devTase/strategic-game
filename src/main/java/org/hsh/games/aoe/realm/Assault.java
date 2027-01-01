package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** Somebody attacks a town that the player rules, or this town rebels. It waits for the answer of the player. */
final class Assault implements Serializable {
    private static final long serialVersionUID = 1;

    final int town;
    /** The town that attacks, or {@link Campaigns#WILD}. In a rebellion it is the town itself. */
    final int foe;
    /** Null for a town. */
    final Menace menace;
    /** Ticks until the hero and the guard fight alone. */
    int left;
    /** The number of the {@link War} for it, or 0. */
    int war;

    Assault(int town, int foe, Menace menace, int left) {
        this.town = town;
        this.foe = foe;
        this.menace = menace;
        this.left = left;
    }

    boolean isRebellion() {
        return foe == town;
    }
}
