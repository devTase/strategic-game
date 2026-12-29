package org.hsh.games.aoe.realm;

import java.util.List;

/** What the town did while its player was away. Prizes with a larger number than {@code prize} are new. */
public record Away(long seconds, List<Integer> stock, int prize) {
}
