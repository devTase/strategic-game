package org.hsh.games.aoe.engine;

/** What a hero does for the city as its city hero. {@code base} is the bonus of a rare hero at level 1. */
public enum Perk {
    INCOME("income", 0.08), GATHER("gathering", 0.08), BUILD_SPEED("building speed", 0.10), BUILD_COST("cheaper buildings", 0.03),
    DEFENCE("base defence", 0.15), GOLD("gold", 0.15);

    public final String label;
    final double base;

    Perk(String label, double base) {
        this.label = label;
        this.base = base;
    }
}
