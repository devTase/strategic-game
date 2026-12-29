package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** One monster in a room of a dungeon. It is not on the map, so it has only what a fight needs. */
final class Foe implements Serializable {
    private static final long serialVersionUID = 1;

    /** Below 0, so no unit has the same number. */
    final int id;
    final Kind kind;
    final int most;
    final double attack;
    final boolean isBoss;
    int hp;
    /** Ticks until its next hit. */
    int wait;

    Foe(int id, Kind kind, int most, double attack, boolean isBoss, int wait) {
        this.id = id;
        this.kind = kind;
        this.most = most;
        this.attack = attack;
        this.isBoss = isBoss;
        this.hp = most;
        this.wait = wait;
    }
}
