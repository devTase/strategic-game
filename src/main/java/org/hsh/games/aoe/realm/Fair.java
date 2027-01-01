package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** The event of the week of a town, and what its player has from the events before. {@link Fairs} has the rules. */
final class Fair implements Serializable {
    private static final long serialVersionUID = 1;

    /** Null before the first event. */
    Jubilee event;
    /** The real day on which it began, and the last one that the town saw. */
    long from;
    long day;
    int points;
    /** The work that did not give its points yet, one number for each {@link Merit}. */
    int[] open = new int[Merit.values().length];
    boolean[] taken = new boolean[Fairs.STEPS.size()];
    /** The steps that the town heard about. */
    int told;
    /** Null before the first event. */
    Standings standings;

    final List<Toy> toys = new ArrayList<>();
    int lastToy;
    /** All toys that are missing come at once, as on a new day. */
    boolean isFresh;
    /** The tick of the next single toy. */
    int nextAt;
    /** The ends of the last games with toys. */
    final List<Toy.Played> played = new ArrayList<>();
    int lastPlayed;

    /** The frames that the player can wear, and the one that the picture has now, or null. */
    Set<Jubilee> frames = new LinkedHashSet<>();
    Jubilee frame;

    /** How the last event ended, until the player saw it. */
    Farewell farewell;
    int farewells;

    /** The player comes back. What the town did alone gives no points. */
    boolean isAsleep;
    /** Null before the first use. It is not the one of the realm, so the events do not change the rest of the game. */
    private Random luck;

    /** The place of the player at the end of an event, and the prizes for it. */
    record Farewell(int number, Jubilee event, int place, int towns, int points, int gems, boolean hasChest, boolean isRoyal) implements Serializable {
        private static final long serialVersionUID = 1;
    }

    Random luck(long seed) {
        if (luck == null) luck = new Random(seed);
        return luck;
    }

    /** An old save does not have the newest merits. */
    void update() {
        open = Arrays.copyOf(open, Merit.values().length);
    }

    /** The one place where the work of the town comes in. */
    void did(Merit merit, int amount) {
        if (event != null && merit != null && !isAsleep) open[merit.ordinal()] += amount;
    }

    void shift(int dx, int dy) {
        for (Toy toy : toys) toy.shift(dx, dy);
        played.replaceAll(p -> p.shift(dx, dy));
    }
}
