package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.List;

/** An island of the unknown sea, with the places that people explore. */
final class Land implements Serializable {
    private static final long serialVersionUID = 1;
    static final int PLACES = 4;

    final Isle kind;
    final String name;
    final List<Nook> nooks;
    /** The place with the treasure. */
    final int treasure;
    final boolean[] explored = new boolean[PLACES];
    /** Who lives here, or null. */
    Tribe tribe;

    Land(Isle kind, String name, List<Nook> nooks, int treasure) {
        this.kind = kind;
        this.name = name;
        this.nooks = nooks;
        this.treasure = treasure;
    }

    int count() {
        int count = 0;
        for (boolean isExplored : explored) if (isExplored) count++;
        return count;
    }
}
