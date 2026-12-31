package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** A won war for the list of the town. {@code owner} is the number of the other town, or -1. */
record Triumph(int number, String foe, int owner, Odds odds, int own, int others, int lost, int minutes) implements Serializable {
}
