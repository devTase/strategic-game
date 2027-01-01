package org.hsh.games.aoe.realm;

/** What the story puts on the land. It closes no tile. {@code room} is the open ground around it in tiles. The page draws each of them. */
enum Prop {
    WAX_CART(3), BEACON(1), TOLL_HOUSE(4), WAX_DROP(1), CAT(1), WAX_TOWN(6), HEARTH(4),
    /** The place of a boss. */
    LAIR(3),
    /** Oona waits here for the way to the hearth. */
    MEETING(2),
    /** A boss who gave up: he goes away, and the last time he sits down. */
    RUSK(0), TALLOW(0), BROTHER(0);

    final int room;

    Prop(int room) {
        this.room = room;
    }

    /** Only for some moments on the map. */
    boolean isExit() {
        return this == RUSK || this == TALLOW;
    }
}
