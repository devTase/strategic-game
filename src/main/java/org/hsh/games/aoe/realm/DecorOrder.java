package org.hsh.games.aoe.realm;

/** What the player does with the ornaments of his town and the clothes of his heroes. */
public sealed interface DecorOrder extends Order.Adorn {
    /** Puts an ornament on the map, from the store or for its price. */
    record Place(Ornament what, int x, int y) implements DecorOrder {
    }

    /** A way or a hedge along a line. */
    record Lay(Ornament what, int fromX, int fromY, int toX, int toY) implements DecorOrder {
    }

    /** Takes all ways and hedges along a line away. */
    record Sweep(int fromX, int fromY, int toX, int toY) implements DecorOrder {
    }

    record Shift(int piece, int x, int y) implements DecorOrder {
    }

    /** The ornament goes from the map to the store. */
    record PutAway(int piece) implements DecorOrder {
    }

    /** {@code attire} is null for the own clothes of the hero. */
    record Wear(Champion hero, Attire attire) implements DecorOrder {
    }

    /** Buys clothes for gems. */
    record BuyAttire(Attire attire) implements DecorOrder {
    }
}
