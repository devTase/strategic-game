package org.hsh.games.aoe.engine;

/** Answer to a command. A refused command changes nothing. */
public record Result(boolean ok, String message) {
    static Result ok(String message) {
        return new Result(true, message);
    }

    static Result no(String message) {
        return new Result(false, message);
    }
}
