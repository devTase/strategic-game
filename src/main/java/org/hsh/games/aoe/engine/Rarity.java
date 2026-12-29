package org.hsh.games.aoe.engine;

/** How rare a hero or a piece of equipment is. */
public enum Rarity {
    COMMON("Common", 4, 0.04, 1), RARE("Rare", 6, 0.07, 2), EPIC("Epic", 9, 0.12, 4), LEGENDARY("Legendary", 14, 0.18, 7);

    public final String label;
    /** Power of a hero at level 1. */
    final int heroPower;
    /** Part of the hero power that one piece of equipment adds at level 0. */
    final double gearBonus;
    /** Factor for prices in gold. */
    final int price;

    Rarity(String label, int heroPower, double gearBonus, int price) {
        this.label = label;
        this.heroPower = heroPower;
        this.gearBonus = gearBonus;
        this.price = price;
    }
}
