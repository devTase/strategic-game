package org.hsh.games.aoe.realm;

/** What a mission of the story asks for. All after {@code LEVEL} need a place that only the story brings to the map. */
enum Aim {
    /** A {@link Duty}, counted from the first minute of the town. */
    DEED,
    /** The same as a {@link Goal} of the game. */
    GOAL,
    /** The level of the town. */
    LEVEL,
    /** Defeat the guards, and go to who is behind them. */
    FREE,
    /** Stand at each of some places for a time. */
    STAND,
    /** Stay at one place while enemies come. */
    HOLD,
    /** Find one place after the other. */
    TRAIL,
    /** Somebody runs away, until the last place. */
    FIND,
    /** Break houses with guards. */
    BREAK,
    /** Walk with somebody to a place. */
    ESCORT;

    boolean isStory() {
        return compareTo(LEVEL) > 0;
    }
}
