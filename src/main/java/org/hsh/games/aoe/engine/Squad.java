package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Up to three heroes that leave the base together. */
public final class Squad implements Serializable {
    private static final long serialVersionUID = 1;

    public static final int COUNT = 4;
    public static final int HEROES = 3;
    /** Hours that a player can choose for an expedition. */
    public static final List<Integer> EXPEDITIONS = List.of(1, 4, 8);

    final List<HeroType> heroes = new ArrayList<>();
    boolean marching;
    /** Length of the expedition, or 0. */
    int hours;
    int backAt;

    public List<HeroType> heroes() {
        return Collections.unmodifiableList(heroes);
    }

    public boolean isMarching() {
        return marching;
    }

    public int hours() {
        return hours;
    }

    /** Tick when the expedition is complete. */
    public int backAt() {
        return backAt;
    }

    public boolean isHome() {
        return !marching && hours == 0;
    }

    /** Phase in which a squad opens. */
    public static int phaseOf(int index) {
        return 1 + 2 * index;
    }
}
