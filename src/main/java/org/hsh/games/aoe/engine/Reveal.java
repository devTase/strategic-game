package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.List;

/** The last thing that a player opened or won. The page shows it when the number changes. */
public record Reveal(int number, String title, List<Prize> prizes) implements Serializable {
}
