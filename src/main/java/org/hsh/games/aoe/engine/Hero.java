package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** A hero that a player has. */
public final class Hero implements Serializable {
    private static final long serialVersionUID = 1;

    public static final int MAX_STARS = 5;
    public static final int MAX_LEVEL = 100;
    /** Shards from a second copy. */
    static final int COPY = 10;

    private final HeroType type;
    int level = 1;
    int stars;
    int shards;

    Hero(HeroType type) {
        this.type = type;
    }

    public HeroType type() {
        return type;
    }

    public int level() {
        return level;
    }

    public int stars() {
        return stars;
    }

    public int shards() {
        return shards;
    }

    /** Shards for the next star. */
    public int shardsNeeded() {
        return COPY << stars;
    }

    /** Gold for the next level. */
    public long levelPrice() {
        return Math.round(20 * Math.pow(level, 1.6) * (0.7 + 0.3 * type.rarity.ordinal()));
    }

    /** Power without equipment. */
    double power() {
        return type.rarity.heroPower * (1 + 0.10 * (level - 1)) * (1 + 0.2 * stars);
    }

    public double talent() {
        return type.talent.base * type.strength() * (1 + 0.2 * stars);
    }

    public double perk() {
        return type.perk.base * type.strength() * (1 + 0.2 * stars) * (1 + 0.01 * (level - 1));
    }
}
