package org.hsh.games.aoe.realm;

import java.util.List;

/** All that the player can do with the soldiers who live in the castle. */
public sealed interface CastleOrder extends Order.Castle {
    /** Trains a group of 10, 100 or 1000 soldiers for the castle. */
    record Drill(int site, Kind kind, int count) implements CastleOrder {
    }

    /** Who is missing in this squad comes out of the castle. */
    record CallOut(int squad) implements CastleOrder {
    }

    /** These soldiers go into the castle. */
    record GoIn(List<Integer> units) implements CastleOrder {
    }

    /** So many soldiers from the castle go to this wall, gate or tower, or to the top of the castle. */
    record ManWalls(int site, int count) implements CastleOrder {
    }
}
