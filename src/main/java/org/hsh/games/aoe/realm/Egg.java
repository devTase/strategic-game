package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** An egg in the stable. Nobody knows which animal is in it before it hatches. */
public record Egg(int id, Rarity rarity, int readyAt) implements Serializable {
    /** Ticks for each {@link Rarity}. */
    static final int[] TICKS = {1800, 3600, 6000, 9000};
    /** The heat of one gem saves this many ticks. */
    private static final int GEM_TICKS = 600;

    /** Gems to hatch it now, or 0 if it is ready. */
    int gems(int tick) {
        return (int) Math.ceil(Math.max(0, readyAt - tick) / (double) GEM_TICKS);
    }

    Egg sooner(int ticks) {
        return new Egg(id, rarity, readyAt - ticks);
    }
}
