package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * One attack of the player on the boss of his clan. His people are copies with full health and a number below 0, as in
 * the arena, so nobody on the map loses something. {@link Ordeals} has the rules.
 */
final class Ordeal implements Serializable {
    private static final long serialVersionUID = 1;

    /** For the page. {@code from} and {@code to} are people, or 0 for the boss. */
    record Hit(int tick, int from, int to, int amount, boolean isGreat, boolean isBlocked) implements Serializable {
    }

    final int number;
    final Behemoth boss;
    final List<Unit> people;
    final int startsAt;
    final int endsAt;
    /** The damage of all people together in one tick, and the part of each one. */
    final double rate;
    final double[] parts;
    /** The damage until now. */
    double damage;
    /** From 0 to {@link Ordeals#FULL}. A full one is a great blow. */
    double fury;
    int guardUntil;
    int guardReadyAt;
    /** The boss lifts itself at this tick, and its next hit lands at {@code landAt}. 0 while it does not attack. */
    int liftAt;
    int landAt;
    int hitsLeft;
    /** The hits of this great blow that a shield stopped. */
    int stopped;
    /** Nobody can hit before the first tick, and until the second one the boss loses more. */
    int dazedUntil;
    int openUntil;
    /** Great blows that the shields stopped, and all of them. */
    int blocks;
    int blows;
    final List<Hit> hits = new ArrayList<>();
    boolean isOver;
    /** The damage that counts, after the end. */
    int dealt;

    Ordeal(int number, Behemoth boss, List<Unit> people, double[] parts, double rate, int startsAt, int endsAt) {
        this.number = number;
        this.boss = boss;
        this.people = people;
        this.parts = parts;
        this.rate = rate;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }

    boolean isStanding() {
        return people.stream().anyMatch(u -> u.hp > 0);
    }
}
