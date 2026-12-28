package org.hsh.games.aoe.console;

/** A full screen: title, new match, match, or help. */
interface Scene {
    void draw(Canvas canvas);

    void onKey(Key key);

    /** Real time that passed since the last call. */
    default void onTime(double seconds) {
    }

    /** The program closes. */
    default void onExit() {
    }
}
