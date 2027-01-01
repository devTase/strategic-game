package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** One thing that an expedition gets, loses or pays. The goods are for the first age, and the town of a later age gets more. */
public record Yield(Type type, int amount) implements Serializable {
    /** {@code isScaled} grows with the age. */
    public enum Type {
        FOOD(true), WOOD(true), GOLD(true), STONE(true), GEMS(false), BARRELS(false), CHEST(false), ROYAL(false),
        /** Health of the ship in percent, below 0 for a loss. */
        HULL(false),
        /** Experience for each hero on board. */
        LESSON(true),
        /** Seconds that the next way is longer. */
        LATE(false),
        /** The next way takes this part of its time, in percent. */
        HASTE(false),
        /** New on the chart: a wreck, one more row of signs, an island. And a monster that goes away. */
        WRECK(false), SIGHT(false), ISLE(false), PEACE(false),
        KEEPSAKE(false);

        final boolean isScaled;

        Type(boolean isScaled) {
            this.isScaled = isScaled;
        }

        /** Null if this is no resource of the town. */
        Stuff stuff() {
            return ordinal() < Stuff.values().length ? Stuff.valueOf(name()) : null;
        }
    }

    static Yield of(Type type, int amount) {
        return new Yield(type, amount);
    }

    static Yield of(Stuff stuff, int amount) {
        return new Yield(Type.valueOf(stuff.name()), amount);
    }

    /** The same for the age of a town. */
    Yield scaled(Lord lord) {
        return type.isScaled ? new Yield(type, Merchant.scaled(lord, amount)) : this;
    }

    /** What the town itself pays for it. */
    Price price() {
        return type.stuff() == null ? Price.FREE : Price.only(type.stuff(), amount);
    }
}
