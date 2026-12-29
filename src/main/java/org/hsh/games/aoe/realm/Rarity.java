package org.hsh.games.aoe.realm;

/** How rare a hero or a thing is. {@code normal} and {@code royal} are its parts of 100 in the two types of chests. */
public enum Rarity {
    COMMON("Common", 58, 0, 2, 25), RARE("Rare", 29, 48, 4, 60), EPIC("Epic", 10, 36, 7, 140), LEGENDARY("Legendary", 3, 16, 11, 320);

    public final String label;
    final int normal;
    final int royal;
    /** The least power of a thing. */
    final int power;
    /** Gold for a thing that the player sells. */
    public final int gold;

    Rarity(String label, int normal, int royal, int power, int gold) {
        this.label = label;
        this.normal = normal;
        this.royal = royal;
        this.power = power;
        this.gold = gold;
    }
}
