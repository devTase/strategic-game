package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** A piece of equipment. It makes the hero that wears it stronger. */
public final class Gear implements Serializable {
    private static final long serialVersionUID = 1;

    public static final int MAX_LEVEL = 15;

    private final int id;
    private final Slot slot;
    private final Rarity rarity;
    int level;
    HeroType wornBy;

    Gear(int id, Slot slot, Rarity rarity) {
        this.id = id;
        this.slot = slot;
        this.rarity = rarity;
    }

    public int id() {
        return id;
    }

    public Slot slot() {
        return slot;
    }

    public Rarity rarity() {
        return rarity;
    }

    public int level() {
        return level;
    }

    /** The hero that wears it, or null while it is in the bag. */
    public HeroType wornBy() {
        return wornBy;
    }

    /** Part of the hero power that it adds. */
    public double bonus() {
        return rarity.gearBonus * (1 + 0.08 * level);
    }

    public long upgradePrice() {
        return Math.round(60 * Math.pow(level + 1, 1.7) * rarity.price);
    }

    /** Gold for the parts. Half of the upgrades comes back. */
    public long scrapPrice() {
        double paid = 0;
        for (int i = 1; i <= level; i++) paid += 60 * Math.pow(i, 1.7) * rarity.price;
        return Math.round(40 * rarity.price * rarity.price + paid / 2);
    }
}
