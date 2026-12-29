package org.hsh.games.aoe.engine;

/** What a hero does for its squad on a march. {@code base} is the bonus of a rare hero without stars. */
public enum Talent {
    ATTACK("unit attack", 0.08), LOOT("loot", 0.15), SPEED("march speed", 0.10), TOUGH("fewer losses", 0.10);

    public final String label;
    final double base;

    Talent(String label, double base) {
        this.label = label;
        this.base = base;
    }
}
