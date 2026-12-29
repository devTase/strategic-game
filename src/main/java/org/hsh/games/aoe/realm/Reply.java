package org.hsh.games.aoe.realm;

/** The answer to an order. A refused order changes nothing, and {@code text} says why. */
public record Reply(boolean ok, String text) {
    static final Reply OK = new Reply(true, "");

    static Reply no(String text) {
        return new Reply(false, text);
    }
}
