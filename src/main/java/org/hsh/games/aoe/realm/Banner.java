package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** The banner of a clan. {@code cloth} and {@code ink} are the numbers of two of the {@link #COLOURS} that the page has. */
public record Banner(Weave weave, Emblem emblem, int cloth, int ink) implements Serializable {
    /** None of them is the colour of a town. */
    public static final int COLOURS = 6;

    /** The two colours must be different, or nobody sees the sign. */
    boolean isGood() {
        return cloth >= 0 && ink >= 0 && cloth < COLOURS && ink < COLOURS && cloth != ink;
    }
}
