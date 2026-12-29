package org.hsh.games.aoe.realm;

import java.util.List;

/** All that a player can do. {@code units} are the numbers of the units that get the order. */
public sealed interface Order {
    record Move(List<Integer> units, double x, double y) implements Order {
    }

    /** As {@link Move}, but the units fight each enemy on the way. */
    record March(List<Integer> units, double x, double y) implements Order {
    }

    /** {@code target} is a node or an own farm. */
    record Gather(List<Integer> units, int target) implements Order {
    }

    /** Puts a new building on the map and sends the villagers there. */
    record Build(List<Integer> units, Structure structure, int x, int y) implements Order {
    }

    /** Sends villagers to a building that is not complete. */
    record Help(List<Integer> units, int site) implements Order {
    }

    /** {@code target} is a unit or a building. A deer is a target too. */
    record Attack(List<Integer> units, int target) implements Order {
    }

    /** Villagers bring what they carry to this building. */
    record Deliver(List<Integer> units, int site) implements Order {
    }

    record Stop(List<Integer> units) implements Order {
    }

    record Train(int site, Kind kind) implements Order {
    }

    record Advance(int site) implements Order {
    }

    /** Takes one item out of the queue of a building and gives its price back. */
    record Cancel(int site, int index) implements Order {
    }

    /** {@code node} is 0 for a normal place. */
    record Rally(int site, double x, double y, int node) implements Order {
    }

    /** Removes an own unit or building. A building that is not complete gives its price back. */
    record Remove(int id) implements Order {
    }
}
