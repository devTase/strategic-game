package org.hsh.games.aoe.engine;

/** Chance of an attack. Each side rolls between 90% and 110%, so above 1.22 the attacker always wins. */
public enum Odds {
    SAFE("safe", 1.22), GOOD("good", 1.05), RISKY("risky", 0.82), HOPELESS("hopeless", 0);

    public final String label;
    /** Attack divided by defence, from which these odds are true. */
    public final double from;

    Odds(String label, double from) {
        this.label = label;
        this.from = from;
    }

    public static Odds of(double attack, double defence) {
        double ratio = attack / Math.max(1, defence);
        for (Odds odds : values()) if (ratio >= odds.from) return odds;
        return HOPELESS;
    }
}
