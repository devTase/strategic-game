package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * One fight in the arena. The fighters are copies with full health and a number below 0, so nobody on the map loses
 * something. They have no place, and thus new land does not move them.
 */
final class Duel implements Serializable {
    private static final long serialVersionUID = 1;

    /** For the page. {@code isGreat} is true for a great blow, and {@code isBlocked} if a shield stopped it. */
    record Hit(int tick, int from, int to, int amount, boolean isGreat, boolean isBlocked) implements Serializable {
    }

    /** One of the two towns. */
    static final class Side implements Serializable {
        private static final long serialVersionUID = 1;
        final int lord;
        final List<Unit> people;
        /** The health of all at the start. */
        final int most;
        /** From 0 to {@link Arena#FULL}. A full one is a great blow. */
        double fury;
        /** The great blow lands at this tick. 0 if nobody lifts the weapon. */
        int blowAt;
        int guardUntil;
        int guardReadyAt;
        /** A computer lifts its shield at this tick. 0 if it does not want to. */
        int guardAt;
        /** The {@link #blowAt} of the other side that a computer saw already. */
        int seen;

        Side(int lord, List<Unit> people, double fury) {
            this.lord = lord;
            this.people = people;
            this.fury = fury;
            this.most = health();
        }

        int health() {
            return people.stream().mapToInt(u -> u.hp).sum();
        }

        /** The hero, or the first one if the hero fell. */
        Unit leader() {
            return people.stream().filter(u -> u.hero != null).findFirst().orElse(people.getFirst());
        }
    }

    final int number;
    final boolean isTeam;
    /** The town that asked for the duel, and the other one. */
    final Side one;
    final Side two;
    final List<Hit> hits = new ArrayList<>();
    /** The heroes of the town that asked. They learn from the duel. */
    final List<Hero> heroes;
    final int startsAt;
    final int endsAt;
    /** The number of the winner, or -1 during the fight. */
    int winner = -1;
    /** What the town that asked gets, for the page. */
    int points;
    int gold;
    int gems;
    boolean isNewRank;
    /** The chests open when the town leaves the arena. */
    int chests;
    int royals;

    Duel(int number, boolean isTeam, Side one, Side two, int startsAt, int endsAt) {
        this.number = number;
        this.isTeam = isTeam;
        this.one = one;
        this.two = two;
        this.heroes = new ArrayList<>(one.people.stream().filter(u -> u.hero != null).map(u -> u.hero).toList());
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }

    boolean isOver() {
        return winner >= 0;
    }

    Side against(Side side) {
        return side == one ? two : one;
    }

    /** The people beside this fighter, or null if it is not in this duel. */
    List<Unit> beside(Unit unit) {
        return one.people.contains(unit) ? one.people : two.people.contains(unit) ? two.people : null;
    }
}
