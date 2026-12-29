package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** One mission on the board of the hall. A squad with the strength {@code need} succeeds in most cases. */
public record Offer(int id, Mission mission, int need, Price loot, int gems, int lesson) implements Serializable {
}
