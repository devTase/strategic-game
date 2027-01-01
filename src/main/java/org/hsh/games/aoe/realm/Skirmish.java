package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** A fight of the ship with a monster of the sea. It has its own clock. {@link Broadsides} has the rules. */
final class Skirmish implements Serializable {
    private static final long serialVersionUID = 1;

    /** What the page draws. The amount is a part of 1,000 of the health of who is hit. */
    record Blow(int tick, Type type, int amount) implements Serializable {
        enum Type {
            SHOT, BROADSIDE,
            /** The ship stopped a part of the attack, or not. */
            STOP, HIT,
            /** The crew does something that stops nothing. */
            BRACE, TURN
        }
    }

    enum End {
        WON, LOST, DIVED
    }

    final int number;
    final Leviathan monster;
    /** The part of the monster that the guns of the ship take in one tick. */
    final double rate;
    int tick;
    /** The health of the monster as a part of one. */
    double health = 1;
    /** The next attack starts at this tick. */
    int nextAt;
    /** The part of the attack that goes on, or -1, and the tick of its end. */
    int beat = -1;
    int beatFrom;
    int beatEnds;
    /** A part of this attack hit the ship. */
    boolean isHit;
    /** Until this tick the monster is open. */
    int openUntil;
    /** The broadside and the crew are ready from these ticks on. */
    int firesAt;
    int movesAt;
    int attacks;
    int stopped;
    final List<Blow> blows = new ArrayList<>();
    /** Null while they fight. */
    End end;

    Skirmish(int number, Leviathan monster, double rate) {
        this.number = number;
        this.monster = monster;
        this.rate = rate;
    }

    /** The part of the attack that goes on, or null. */
    Leviathan.Beat now() {
        return beat < 0 ? null : monster.beats.get(beat);
    }
}
