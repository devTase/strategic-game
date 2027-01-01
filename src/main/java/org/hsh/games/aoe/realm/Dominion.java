package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** What the player has of the other towns: those that he weakened, and those that he rules. {@link Conquest} has the rules. */
final class Dominion implements Serializable {
    private static final long serialVersionUID = 1;

    /** Only the towns with less than the full resistance. */
    final Map<Integer, Resolve> resolves = new TreeMap<>();
    final List<Fief> fiefs = new ArrayList<>();
    /** The attack that waits for an answer, or null, and the ticks until the next one. */
    Assault assault;
    int calm;
    /** The last news for the page, or null. */
    Fate fate;
    /** Wars up to this number were in another land, so they change nothing here. */
    int strangers;

    /** Null if the player does not rule this town. */
    Fief fief(int town) {
        return fiefs.stream().filter(f -> f.town == town).findFirst().orElse(null);
    }

    /** The town that this hero governs, or null. */
    Fief of(Champion hero) {
        return fiefs.stream().filter(f -> f.hero != null && f.hero == hero).findFirst().orElse(null);
    }

    int resistance(int town) {
        Resolve resolve = resolves.get(town);
        return resolve == null ? Resolve.MOST : resolve.left;
    }
}
