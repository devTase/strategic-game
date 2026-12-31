package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** One animal of a town: its level, and the hero that it follows. */
final class Pet implements Serializable {
    private static final long serialVersionUID = 1;
    static final int MAX_LEVEL = 20;
    /** The levels at which it becomes larger, and what this does to its numbers. */
    private static final int[] GROWN = {1, 6, 13};
    private static final double[] SIZE = {1, 1.25, 1.55};
    private static final double GROWTH = .06;

    final Beast beast;
    int level = 1;
    int experience;
    /** The hero that it follows, or null. */
    Champion master;
    /** Number of the unit on the map, or 0. */
    int unit;
    /** It can come to the map again from this tick on. */
    int readyAt;
    /** The unit that it poisoned, and until when. */
    int victim;
    int victimUntil;
    /** The Grumbler can burp again from this tick on. */
    int burpAt;

    Pet(Beast beast) {
        this.beast = beast;
    }

    int stage() {
        return level >= GROWN[2] ? 2 : level >= GROWN[1] ? 1 : 0;
    }

    /** The level of the next stage, or 0. */
    int nextStage() {
        return stage() == 2 ? 0 : GROWN[stage() + 1];
    }

    String name() {
        return beast.name(stage());
    }

    private double factor() {
        return (1 + GROWTH * (level - 1)) * SIZE[stage()];
    }

    int hp() {
        return (int) Math.round(beast.kind.hp * factor());
    }

    int attack() {
        return (int) Math.round(beast.kind.attack * factor());
    }

    int armour() {
        return beast.kind.armour + stage();
    }

    /** Experience for the next level. */
    int needed() {
        return 25 + 18 * level;
    }

    /** True if it has a new level. */
    boolean learn(int lesson) {
        if (level >= MAX_LEVEL) return false;
        experience += lesson;
        int before = level;
        while (level < MAX_LEVEL && experience >= needed()) {
            experience -= needed();
            level++;
        }
        if (level == MAX_LEVEL) experience = 0;
        return level > before;
    }
}
