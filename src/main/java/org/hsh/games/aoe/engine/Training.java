package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** The unit order that a faction trains now. */
public final class Training implements Serializable {
    private static final long serialVersionUID = 7778373583863943412L;

    private final UnitType unit;
    private final int count;
    private final int total;
    int remaining;

    Training(UnitType unit, int count) {
        this.unit = unit;
        this.count = count;
        this.total = unit.trainTicks * count;
        this.remaining = total;
    }

    public UnitType unit() {
        return unit;
    }

    public int count() {
        return count;
    }

    public int remaining() {
        return remaining;
    }

    public double progress() {
        return 1 - (double) remaining / total;
    }
}
