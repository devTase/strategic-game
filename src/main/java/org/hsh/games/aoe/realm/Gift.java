package org.hsh.games.aoe.realm;

/** One gift for each day that the player comes. After the last one they start again, and a missed day loses nothing. */
public enum Gift {
    HARVEST(new Price(300, 300, 0, 0), 0, null),
    PURSE(new Price(0, 0, 250, 0), 0, null),
    GEMS(Price.FREE, 8, null),
    CHEST(Price.FREE, 0, Goods.CHEST),
    CART(new Price(0, 0, 300, 300), 0, null),
    JEWELS(Price.FREE, 15, null),
    ROYAL(Price.FREE, 0, Goods.ROYAL);

    /** For the first age. */
    final Price loot;
    final int gems;
    /** A chest, or null. */
    final Goods chest;

    Gift(Price loot, int gems, Goods chest) {
        this.loot = loot;
        this.gems = gems;
        this.chest = chest;
    }
}
