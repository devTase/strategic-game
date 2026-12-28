package org.hsh.games.aoe;

/** Time limit of a match in ticks. */
public enum MatchLength {
    BLITZ("Blitz", 1800),
    STANDARD("Standard", 5400),
    ENDLESS("Endless", 0);

    public final String label;
    public final int ticks;

    MatchLength(String label, int ticks) {
        this.label = label;
        this.ticks = ticks;
    }
}
