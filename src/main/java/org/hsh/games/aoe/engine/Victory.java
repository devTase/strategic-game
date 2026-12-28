package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** End of the match. */
public record Victory(int winner, Kind kind) implements Serializable {
    public enum Kind {
        ASCENSION("reached Exo-Reality"),
        DOMINATION("dominated the city districts"),
        SCORE("had the best score when time ran out");

        public final String label;

        Kind(String label) {
            this.label = label;
        }
    }
}
