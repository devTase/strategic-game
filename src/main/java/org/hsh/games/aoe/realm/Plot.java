package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Where the player is in the story, and what it has on the map now. {@link Plots} has the rules. */
final class Plot implements Serializable {
    private static final long serialVersionUID = 1;
    /** Missions of a chapter before the boss. */
    static final int ACTS = 4;
    /** The people of the story have numbers below this, so they take none from the units of the towns. */
    static final int FIRST_FOE = -2_000_000;
    /** The last boss stands up so many times. */
    static final int CANDLES = 2;

    /** Somebody spoke. Its number is its place in the list, from 1 on. */
    record Talk(Chapter chapter, Moment moment) implements Serializable {
    }

    /** The number of the chapter from 0 on. After the last one the story is over. */
    int chapter;
    /** The mission from 0 on, or {@link #ACTS} for the boss. */
    int act;
    boolean hasBegun;
    /** The things of the present mission are on the map. */
    boolean isSet;
    final List<Talk> talks = new ArrayList<>();
    /** The player heard so many of them, or did not want to. */
    int heard;
    final List<Spot> spots = new ArrayList<>();
    /** The numbers of the enemies of the story. */
    final List<Integer> foes = new ArrayList<>();
    private int lastFoe = FIRST_FOE;
    /** What the player did in the present mission. */
    int done;
    /** Seconds and waves at a place to hold. */
    int clock;
    int wave;
    /** Seconds without somebody of the player near the place. Above 0 before the place is on the map: the last search found none. */
    int quiet;
    int candles = CANDLES;
    /** Null if Oona does not walk. */
    Walk walk;
    /** Null before the first place. */
    private Random luck;

    boolean isOver() {
        return chapter >= Chapter.values().length;
    }

    boolean isFinale() {
        return act == ACTS;
    }

    Chapter now() {
        return Chapter.values()[chapter];
    }

    Act mission() {
        return now().acts.get(act);
    }

    int nextFoe() {
        return --lastFoe;
    }

    void say(Chapter who, Moment moment) {
        if (!Script.lines(who, moment, true).isEmpty()) talks.add(new Talk(who, moment));
    }

    /** The story has its own chance, so it changes nothing for the others. */
    Random luck(Realm realm, Site home) {
        if (luck == null) luck = new Random(7919L * home.x + 104_729L * home.y + realm.size);
        return luck;
    }

    /** The thing of the present mission that the player must go to next, or null. */
    Spot target() {
        List<Spot> open = spots.stream().filter(s -> !s.isDone).toList();
        // The hearth of the last chapter can be there already.
        return open.stream().filter(s -> s.prop != Prop.HEARTH).findFirst().orElse(open.isEmpty() ? null : open.getFirst());
    }

    /** Nothing of the present mission is done. */
    void startAgain() {
        done = 0;
        clock = 0;
        wave = 0;
        quiet = 0;
    }

    /** Begins the present mission again at a new place. What is done stays, and the hearth too. */
    void leave() {
        spots.removeIf(s -> !s.isDone && s.prop != Prop.HEARTH);
        foes.clear();
        isSet = false;
        walk = null;
        clock = 0;
        wave = 0;
        quiet = 0;
        candles = CANDLES;
    }

    /** The town goes to a different map. */
    void move() {
        leave();
        spots.clear();
        luck = null;
    }

    void shift(int dx, int dy, int before, int now) {
        for (Spot spot : spots) spot.shift(dx, dy);
        if (walk != null) walk.shift(dx, dy, before, now);
    }
}
