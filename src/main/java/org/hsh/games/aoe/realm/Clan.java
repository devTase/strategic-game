package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Some towns with one name and one banner. It stays when the player leaves it, so he finds its points again. */
final class Clan implements Serializable {
    private static final long serialVersionUID = 1;
    static final int LEVELS = 10;
    /** Points for the second level. Each later one asks for this much more than the step before. */
    private static final int STEP = 150;

    final int number;
    final String name;
    final Banner banner;
    /** The numbers of the towns. A member is a town, and nobody asks who plays it. */
    final List<Integer> towns;
    int points;
    /** The last level whose prize the player took. The first one has none. */
    int taken = 1;

    Clan(int number, String name, Banner banner, List<Integer> towns) {
        this.number = number;
        this.name = name;
        this.banner = banner;
        this.towns = new ArrayList<>(towns);
    }

    /** The points that a level needs. */
    static int points(int level) {
        return STEP * level * (level - 1);
    }

    int level() {
        int level = 1;
        while (level < LEVELS && points >= points(level + 1)) level++;
        return level;
    }

    /** The prizes that wait. */
    int waiting() {
        return level() - taken;
    }
}
