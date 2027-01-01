package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** The monthly pass of a player. {@link Passes} has the rules. */
final class CrownPass implements Serializable {
    private static final long serialVersionUID = 1;

    /** The first real day without the pass. 0 before the first pass. */
    long until;
    /** The last real day that gave its gems. */
    long seen;
    /** Gems that the player did not take yet. They stay after the end. */
    int gems;
    /** The town heard that the pass ended. */
    boolean isEndTold;
    /** The town raises its buildings itself while the pass is active. */
    boolean isAutoRaise;
}
