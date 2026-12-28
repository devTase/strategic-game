package org.hsh.games.aoe.console;

/** One key press. {@code WAIT} comes only from {@link PlainTerminal} and carries a number of ticks. */
public record Key(Kind kind, char symbol, int ticks) {
    public enum Kind { SYMBOL, UP, DOWN, LEFT, RIGHT, ENTER, ESCAPE, TAB, BACKSPACE, WAIT, INTERRUPT, END_OF_INPUT }

    public static Key of(Kind kind) {
        return new Key(kind, '\0', 0);
    }

    public static Key symbol(char c) {
        return new Key(Kind.SYMBOL, c, 0);
    }

    public static Key waitFor(int ticks) {
        return new Key(Kind.WAIT, '\0', ticks);
    }

    public boolean is(char c) {
        return kind == Kind.SYMBOL && Character.toLowerCase(symbol) == c;
    }

    public boolean is(Kind other) {
        return kind == other;
    }
}
