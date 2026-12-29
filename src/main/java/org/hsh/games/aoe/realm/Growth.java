package org.hsh.games.aoe.realm;

/** Things on the map that villagers gather. {@code pace} is the number of ticks for one piece. */
public enum Growth {
    TREE("Tree", Stuff.WOOD, 100, 24, true),
    BERRIES("Berry Bush", Stuff.FOOD, 125, 27, true),
    MEAT("Venison", Stuff.FOOD, 140, 22, false),
    GOLD("Gold Mine", Stuff.GOLD, 400, 27, true),
    STONE("Stone Mine", Stuff.STONE, 350, 29, true),
    /** Only a hero opens it. */
    CHEST("Treasure Chest", null, 1, 1, false),
    /** Only fishing boats gather it. */
    FISH("Fish", Stuff.FOOD, 260, 21, false),
    /** The entrances of the dungeons. {@link Den} has what is behind them. */
    OLD_MINE("Abandoned Mine", null, 1, 1, true),
    CRYPT("Forgotten Crypt", null, 1, 1, true),
    NEST("Spider Nest", null, 1, 1, true),
    TEMPLE("Sunken Temple", null, 1, 1, true),
    VAULT("Dragon Vault", null, 1, 1, true);

    /** Ticks for one piece of food from a farm. */
    static final int FARM_PACE = 30;

    public final String label;
    /** Null if villagers cannot gather it. */
    public final Stuff stuff;
    public final int amount;
    public final int pace;
    /** A unit cannot walk through it. */
    public final boolean blocks;

    Growth(String label, Stuff stuff, int amount, int pace, boolean blocks) {
        this.label = label;
        this.stuff = stuff;
        this.amount = amount;
        this.pace = pace;
        this.blocks = blocks;
    }
}
