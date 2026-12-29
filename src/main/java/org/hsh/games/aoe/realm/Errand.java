package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** One task of the day. {@code from} is the count of this {@link Duty} at the start of the day. */
public record Errand(Duty duty, int from, int amount, boolean isPaid) implements Serializable {
}
