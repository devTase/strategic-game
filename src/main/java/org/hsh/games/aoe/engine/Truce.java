package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** Two players do not attack each other until a tick. It has no effect while one of them dominates the city. */
record Truce(int a, int b, int until) implements Serializable {
    boolean isBetween(int x, int y) {
        return a == x && b == y || a == y && b == x;
    }
}
