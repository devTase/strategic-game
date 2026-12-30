package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.Arrays;

/** How far a town is in its {@link Saga}. */
final class Chronicle implements Serializable {
    private static final long serialVersionUID = 1;

    final Saga saga;
    /** The real day on which it started. */
    long from;
    int fame;
    /** The part of {@link Lord#deeds} that gave its fame already. */
    int[] counted;
    final boolean[] taken = new boolean[Step.ALL.size()];
    /** Chests after the end of the road that the town took. */
    int chests;
    /** The steps that the town heard about. */
    int told;

    Chronicle(Saga saga, long from, int[] deeds) {
        this.saga = saga;
        this.from = from;
        counted = deeds.clone();
    }

    /** An old save does not have the newest duties. */
    void update(int duties) {
        counted = Arrays.copyOf(counted, duties);
    }

    boolean canTake(int step) {
        return step == Step.ALL.size() + 1 ? Step.chests(fame) > chests : step <= Step.reached(fame) && !taken[step - 1];
    }
}
