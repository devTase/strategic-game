package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** What a people of the sea and the town are to each other. */
final class Kinship implements Serializable {
    private static final long serialVersionUID = 1;
    static final int START = 20;
    static final int MOST = 100;

    int trust = START;
    /** Ticks until the next trade. */
    int left;
    int trades;

    Standing standing() {
        return Standing.of(trust);
    }
}
