package org.hsh.games.aoe.realm;

/** The ages of a town. {@code price} and {@code ticks} are for the step into this age. */
public enum Age {
    DARK("Dark Age", Price.FREE, 0),
    FEUDAL("Feudal Age", new Price(500, 0, 0, 0), 900);

    public final String label;
    public final Price price;
    public final int ticks;

    Age(String label, Price price, int ticks) {
        this.label = label;
        this.price = price;
        this.ticks = ticks;
    }

    public boolean isLast() {
        return ordinal() == values().length - 1;
    }

    public Age next() {
        return isLast() ? this : values()[ordinal() + 1];
    }
}
