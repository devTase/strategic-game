package org.hsh.games.aoe.console;

/** Where the game reads keys and draws. */
public interface GameTerminal extends AutoCloseable {
    int MIN_WIDTH = 80;
    int MIN_HEIGHT = 24;

    int width();

    int height();

    void draw(Canvas canvas);

    /** The next key, or null if none came in this time. */
    Key read(long timeoutMillis);

    /** True if the match clock runs with real time. */
    boolean isLive();

    @Override
    void close();
}
