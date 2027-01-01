package org.hsh.games.aoe.realm;

/** What the player can do with the event of the week. */
public sealed interface FairOrder extends Order.Fete {
    /** Takes the prize of a step. The first one is 1. */
    record TakePrize(int step) implements FairOrder {
    }

    /**
     * One touch of a toy on the map.
     *
     * @param part the cup from the left, or the side of the knight: see {@link Toys}. The other toys do not use it
     */
    record Touch(int toy, int part) implements FairOrder {
    }

    /** Puts a frame around the picture of the player. Null takes it away. */
    record Wear(Jubilee frame) implements FairOrder {
    }

    /** The player saw how the last event ended. */
    record Close() implements FairOrder {
    }
}
