package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** An offer of another player: goods for goods. */
public record Swap(int from, ResourceType give, int giveAmount, ResourceType want, int wantAmount, int until) implements Serializable {
}
