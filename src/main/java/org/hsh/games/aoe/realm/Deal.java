package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** A place on the map where one trade cart gets one load. It has one tile, nobody is closed out by it, and it goes away with time. */
final class Deal implements Serializable {
    private static final long serialVersionUID = 1;

    /** It has its own numbers, so it does not change the ones of units, buildings and nodes. */
    final int id;
    final Stall stall;
    int x;
    int y;
    final int amount;
    final boolean isDangerous;
    /** The tick when it goes away, if no cart is on its way to it. */
    final int until;
    /** The cart that goes there, or 0. */
    int cart;
    /** A cart found no way to it. No other cart tries it before this tick. */
    int closedUntil;

    Deal(int id, Stall stall, int x, int y, int amount, boolean isDangerous, int until) {
        this.id = id;
        this.stall = stall;
        this.x = x;
        this.y = y;
        this.amount = amount;
        this.isDangerous = isDangerous;
        this.until = until;
    }
}
