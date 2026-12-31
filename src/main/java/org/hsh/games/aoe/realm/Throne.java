package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The black tower in its village: who holds it now, who wants to take it, and what it gives. {@link Thrones} has the rules. */
final class Throne implements Serializable {
    private static final long serialVersionUID = 1;

    /** The soldiers of a rival on their way to the tower, how many they were, and the tick of their start. */
    static final class Raid implements Serializable {
        private static final long serialVersionUID = 1;

        final int lord;
        final int since;
        final int size;
        final List<Integer> people;
        /** They stand together in front of the village. Before that they wait for each other. */
        boolean isTogether;

        Raid(int lord, int since, List<Integer> people) {
            this.lord = lord;
            this.since = since;
            this.size = people.size();
            this.people = new ArrayList<>(people);
        }
    }

    /** The number of the tower in {@code realm.sites}, and its middle. */
    final int site;
    double x;
    double y;
    /** The town on the throne, or {@link Realm#WILD} for the demons. */
    int holder = Realm.WILD;
    int since;
    /** How many times the throne changed its town. */
    int reigns;
    /** The town that stands at the tower now, and for how many seconds. */
    int taker = Realm.WILD;
    int seconds;
    /** Two towns stand there, so nobody gets nearer to the throne. */
    boolean isContested;
    /** The longest time of each town on the throne. */
    final int[] longest;
    /** Null until the holder chooses one. */
    Boon boon;
    int boonAt;
    /** The demons who fight for the holder, and until when. */
    List<Integer> called = new ArrayList<>();
    int calledUntil;
    int blessedUntil;
    /** The next prize for the holder, and how many it has now. */
    int prizeAt;
    int prizes;
    /** The number of the lord of the tower, or 0 after its fall. Then it comes back at this tick. */
    int boss;
    int bossAt;
    Raid raid;
    /** No rival starts a raid before this tick. */
    int raidAt;
    /** The soldiers that a rival leaves at its tower. */
    List<Integer> garrison = new ArrayList<>();
    /** It has its own chance, so the tower does not change the dice of the others. */
    final Random luck;

    Throne(int site, double x, double y, int towns, Random luck) {
        this.site = site;
        this.x = x;
        this.y = y;
        this.luck = luck;
        longest = new int[towns];
    }

    /** The place where the way to the tower ends: in front of its door. */
    double doorY() {
        return y + Structure.BLACK_TOWER.size / 2.0 + 1;
    }

    double gap(double px, double py) {
        return Math.hypot(px - x, py - y);
    }

    void shift(int dx, int dy) {
        x += dx;
        y += dy;
    }
}
