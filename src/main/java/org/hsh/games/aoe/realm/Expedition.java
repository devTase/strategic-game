package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.List;

/** One ship of the town in the unknown sea, with its people and its load. {@link Expeditions} has the rules. */
final class Expedition implements Serializable {
    private static final long serialVersionUID = 1;

    enum Phase {
        SAILING,
        /** At a point, until the player gives an order. */
        WAITING, EXPLORING, FIGHTING, HOMING
    }

    final int number;
    /** The number of the squad on board, and its people. They are not on the map. */
    final int squad;
    final List<Unit> people;
    /** The own galleon, or null for the one of the harbour master. */
    final Unit ship;
    Phase phase = Phase.WAITING;
    /** The health of the ship as a part of one. */
    double hull;
    int barrels;
    /** The goods on board, one number for each {@link Stuff}. */
    final int[] goods = new int[Stuff.values().length];
    int gems;
    int chests;
    int royals;
    /** The point of the ship, or 0 for the harbour, and where it goes. */
    int mark;
    int target;
    /** The place that the people explore. */
    int nook;
    /** Ticks that are left of a way or of a search, and all of them. */
    int left;
    int length;
    /** The next way takes this part of its time, and then so many ticks more. */
    double haste = 1;
    int late;
    /** The last fight, or null. */
    Skirmish fight;
    boolean isLost;

    Expedition(int number, int squad, List<Unit> people, Unit ship, double hull, int barrels) {
        this.number = number;
        this.squad = squad;
        this.people = people;
        this.ship = ship;
        this.hull = hull;
        this.barrels = barrels;
    }

    void start(Phase phase, int ticks) {
        this.phase = phase;
        left = length = ticks;
    }

    boolean isMoving() {
        return phase == Phase.SAILING || phase == Phase.EXPLORING || phase == Phase.HOMING;
    }

    Price price() {
        return new Price(goods[0], goods[1], goods[2], goods[3]);
    }
}
