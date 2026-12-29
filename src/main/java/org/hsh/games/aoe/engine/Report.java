package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.List;

/** What happened while a player was away. */
public record Report(int ticks, Cost earned, List<LogEntry> news) implements Serializable {
}
