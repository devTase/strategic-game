package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** How the last battle or decision about another town ended, for the page. {@code war} is 0 without a battle of the player. */
record Fate(int number, Verdict verdict, int town, int war) implements Serializable {
    enum Verdict {
        /** The resistance of the town is lower. */
        WEAKER,
        /** The resistance is 0, so the player can rule the town or take its loot. */
        BROKEN,
        /** The army of the player was too small to change the resistance. */
        FIRM,
        RULED, HELD, LOST
    }
}
