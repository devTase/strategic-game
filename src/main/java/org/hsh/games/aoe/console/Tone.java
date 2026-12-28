package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.LogEntry;
import org.hsh.games.aoe.engine.ResourceType;

/** The neon palette, as numbers of the 256-colour table. */
public enum Tone {
    TEXT(252), DIM(243), FRAME(61), CYAN(51), PINK(205), GREEN(84), YELLOW(227), RED(203), ORANGE(215), BLUE(75), VIOLET(141);

    final int code;

    Tone(int code) {
        this.code = code;
    }

    static Tone of(ResourceType type) {
        return switch (type) {
            case ENERGY -> YELLOW;
            case DATA -> CYAN;
            case COMPONENTS -> ORANGE;
            case CIRCUITS -> GREEN;
            case NANOMATERIALS -> BLUE;
            case QUANTUM_ENERGY -> VIOLET;
            case CRYPTO -> PINK;
        };
    }

    static Tone of(LogEntry.Kind kind) {
        return switch (kind) {
            case INFO -> TEXT;
            case GOOD -> GREEN;
            case BAD -> RED;
            case WAR -> ORANGE;
            case EVENT -> VIOLET;
            case CHAT -> CYAN;
        };
    }
}
