package org.hsh.games.aoe.realm;

/**
 * Who offers a deal to the trade carts. {@code part} is what a deal gives, as a part of the gold that a friend pays for the
 * same way. With {@link Peddlers#RISK} it must stay below 1, so a trade pact is always better.
 */
public enum Stall {
    FARMERS("Farmers' Wagon", Stuff.FOOD, .8, 0),
    WOODCUTTERS("Woodcutters' Camp", Stuff.WOOD, .8, 0),
    STONECUTTERS("Stonecutters' Camp", Stuff.STONE, .7, 0),
    GOLD_WASHERS("Gold Washers' Camp", Stuff.GOLD, .65, 0),
    /** There is only one of them at a time, and seldom. */
    PEDDLER("Wandering Peddler", Stuff.GOLD, .5, 3);

    public final String label;
    public final Stuff stuff;
    final double part;
    final int gems;

    Stall(String label, Stuff stuff, double part, int gems) {
        this.label = label;
        this.stuff = stuff;
        this.part = part;
        this.gems = gems;
    }
}
