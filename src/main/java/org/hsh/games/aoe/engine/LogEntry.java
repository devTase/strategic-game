package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** One line of the news feed. {@code visibleTo} is a faction id, or {@link #ALL}. */
public record LogEntry(int tick, Kind kind, String text, int visibleTo) implements Serializable {
    public static final int ALL = -1;

    public enum Kind { INFO, GOOD, BAD, WAR, EVENT, CHAT }
}
