package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** One tree, bush or mine. It has one tile. */
public final class Node implements Serializable {
    private static final long serialVersionUID = 1;

    public final int id;
    public final Growth growth;
    public final int x;
    public final int y;
    int amount;
    /** Revision of the realm at the last change. The page asks only for what is new. */
    long revision;

    Node(int id, Growth growth, int x, int y) {
        this.id = id;
        this.growth = growth;
        this.x = x;
        this.y = y;
        this.amount = growth.amount;
    }

    public int amount() {
        return amount;
    }
}
