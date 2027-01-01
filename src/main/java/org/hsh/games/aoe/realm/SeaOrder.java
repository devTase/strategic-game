package org.hsh.games.aoe.realm;

/** All that the player can do in the unknown sea. */
public sealed interface SeaOrder extends Order.Sail {
    /** A squad leaves for a point of the chart. The ship is an own galleon, or the one of the harbour master. */
    record Depart(int squad, int barrels, int mark, boolean isBorrowed) implements SeaOrder {
    }

    /** Sails from the point of the ship to a different one. */
    record Steer(int mark) implements SeaOrder {
    }

    /** Gives the first (0) or the second answer (1) to an event. */
    record Choose(int way) implements SeaOrder {
    }

    /** Explores one place of an island, from 0 on. */
    record Explore(int place) implements SeaOrder {
    }

    /** Starts the fight with the monster at this point. */
    record Engage() implements SeaOrder {
    }

    /** A button in the fight. */
    record Act(Helm helm) implements SeaOrder {
    }

    /** Leaves a monster without a fight, for one barrel. */
    record TurnBack() implements SeaOrder {
    }

    record GoHome() implements SeaOrder {
    }

    /** Gives a people what it asks for. */
    record Barter(Tribe tribe) implements SeaOrder {
    }

    /** Makes a colony at the island of the ship. */
    record Settle() implements SeaOrder {
    }

    /** The next level of a building in a colony. */
    record Raise(int colony, Hut hut) implements SeaOrder {
    }

    record GiveUp(int colony) implements SeaOrder {
    }
}
