package org.hsh.games.aoe.realm;

/** A pack in the shop: the player pays gems and gets all of it at once. {@link Parcels} has the rules. */
public enum Parcel {
    BEGINNER("Beginner Pack", 40, new Price(500, 500, 500, 500), true, 0, Goods.FEAST, "Villagers work 40% faster for 30 minutes"),
    BUILDER("Construction Pack", 80, new Price(0, 1500, 0, 1000), false, 0, null, "Buildings and levels go 50% faster for 30 minutes"),
    WAR("War Pack", 100, new Price(800, 0, 800, 0), false, 10, Goods.DRUMS, "Soldiers hit 20% harder for 30 minutes");

    final String label;
    /** Gems. */
    final int price;
    /** For the first age. */
    final Price loot;
    final boolean hasRoyalChest;
    final int soldiers;
    /** The feast or the drums, or null for the builders. */
    final Goods help;
    /** What the help does. */
    final String text;

    Parcel(String label, int price, Price loot, boolean hasRoyalChest, int soldiers, Goods help, String text) {
        this.label = label;
        this.price = price;
        this.loot = loot;
        this.hasRoyalChest = hasRoyalChest;
        this.soldiers = soldiers;
        this.help = help;
        this.text = text;
    }
}
