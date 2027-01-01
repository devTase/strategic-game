package org.hsh.games.aoe.realm;

/** Who says something in the story. The page has a picture for each of them. */
public enum Speaker {
    OONA("Oona Marl"),
    SNIP("Snip"),
    HESPER("Dame Hesper Rook"),
    RUSK("Captain Rusk"),
    SOOT("Soot"),
    TALLOW("Wendric Tallow"),
    DRIPSNOUT("Dripsnout"),
    GRABB("Grabb"),
    LAMPBLACK("Mother Lampblack"),
    REGENT("The Wax Regent"),
    LONG_THREAD("The Long Thread");

    public final String label;

    Speaker(String label) {
        this.label = label;
    }
}
