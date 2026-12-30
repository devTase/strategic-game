package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** All that is between two towns. The arrays have the first town at 0 and the second one at 1. */
final class Bond implements Serializable {
    private static final long serialVersionUID = 1;
    static final double MOST = 100;

    /** {@code price} is what the town that gets the proposal pays when it says yes. */
    record Proposal(int from, Wish wish, Price price, int since, int until) implements Serializable {
    }

    /** A town asks for help against a boss. {@code isYes} is null before the answer, and {@code isThere} is true when the army waits near the boss. */
    record Call(int from, int boss, int since, Boolean isYes, String reason, boolean isThere) implements Serializable {
    }

    final int one;
    final int two;
    Pact pact = Pact.WAR;
    /** Tick when the truce ends. */
    int until;
    /** One of the two ended the pact, and the last minute runs. */
    boolean isEnding;
    /** Null if nobody waits for an answer. */
    Proposal proposal;
    /** Null if nobody asked for help. */
    Call call;
    /** Why the last proposal got a no, or null. */
    String refusal;
    /** How much each town trusts the other one, from -{@link #MOST} to {@link #MOST}. */
    private final double[] trust = new double[2];
    /** Before this tick a town that got a no does not ask again. */
    private final int[] quietUntil = new int[2];

    Bond(int one, int two) {
        this.one = one;
        this.two = two;
    }

    private int side(int lord) {
        return lord == one ? 0 : 1;
    }

    int other(int lord) {
        return lord == one ? two : one;
    }

    double trust(int lord) {
        return trust[side(lord)];
    }

    void trust(int lord, double change) {
        trust[side(lord)] = Math.clamp(trust[side(lord)] + change, -MOST, MOST);
    }

    int quietUntil(int lord) {
        return quietUntil[side(lord)];
    }

    void quiet(int lord, int tick) {
        quietUntil[side(lord)] = tick;
    }
}
