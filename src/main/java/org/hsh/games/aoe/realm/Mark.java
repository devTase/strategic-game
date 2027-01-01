package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** One point of the chart of the unknown sea. It is not a place on the map. */
final class Mark implements Serializable {
    private static final long serialVersionUID = 1;

    /** What the player sees from far away. */
    enum Sign {
        EVENT, FIND, ISLAND, MONSTER,
        /** Only water, after a monster went away. */
        CALM
    }

    final int id;
    final int sea;
    final int row;
    /** From 0 to 3. A point that came later can stand between two others. */
    final double column;
    Sign sign;
    /** The points of the next row with a line from this one. */
    final List<Integer> lines = new ArrayList<>();
    /** The player knows its sign. */
    boolean isSeen;
    /** The ship was here. */
    boolean isFound;
    /** The event has its answer, the find is on board, or the monster is gone. */
    boolean isDone;
    /** Somebody told the player what is here before the ship came. */
    boolean isTold;
    Incident incident;
    Flotsam flotsam;
    Leviathan monster;
    Land land;

    Mark(int id, int sea, int row, double column, Sign sign) {
        this.id = id;
        this.sea = sea;
        this.row = row;
        this.column = column;
        this.sign = sign;
    }

    /** The rows from the harbour to here. */
    int depth() {
        return (sea - 1) * Charts.ROWS + row;
    }

    boolean isBlocked() {
        return sign == Sign.MONSTER && !isDone;
    }

    /** A ship can sail over it. */
    boolean isOpen() {
        return isFound && !isBlocked();
    }
}
