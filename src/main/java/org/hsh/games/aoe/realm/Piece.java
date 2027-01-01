package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** An ornament on the map, with its first tile. */
record Piece(int id, Ornament what, int x, int y) implements Serializable {
    Piece at(int newX, int newY) {
        return new Piece(id, what, newX, newY);
    }

    boolean touches(Site site) {
        return x < site.x + site.structure.size && site.x < x + what.size && y < site.y + site.structure.size && site.y < y + what.size;
    }
}
