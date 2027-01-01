package org.hsh.games.aoe.realm;

import java.util.List;
import java.util.Random;

/**
 * Finds open land for the things of the story: not near and not far from the town, with a way by land. With each round it
 * asks for less, because a mission must always be possible.
 */
final class Grounds {
    /** Tiles from the town center to each place of the story. */
    static final double LEAST = 34;
    static final double MOST = 48;
    private static final int ROUNDS = 4;
    /** In the first rounds a place has the correct distance and a short way. */
    private static final int STRICT_ROUNDS = 2;
    private static final int TRIES = 260;
    /** A search for a way is expensive. */
    private static final int WAYS = 10;
    /** Free land between a place and the camps and towns of others, for each round. */
    private static final int[] CAMP_GAP = {13, 11, 8, 3};
    private static final int[] TOWN_GAP = {42, 34, 24, 14};
    /** Buildings of the player are farther away than this. */
    private static final int HOME_GAP = 6;
    /** Two places of the story are so far from each other, and less in each later round. */
    private static final int SPOT_GAP = 13;
    private static final int SPOT_STEP = 3;
    /** A bandit or a bear beside the place. */
    private static final double WILD_GAP = 9;
    private static final int EDGE = 5;
    /** A way can be so many times longer than the straight line. */
    private static final double DETOUR = 1.9;

    private final Realm realm;
    private final Random luck;
    private final Site home;

    Grounds(Realm realm, Plot plot, Site home) {
        this.realm = realm;
        this.home = home;
        luck = plot.luck(realm, home);
    }

    /** A place for a new part of the story, or null. The other places are not near it. */
    double[] find(Prop prop, List<Spot> others) {
        return find(prop.room, home.centreX(), home.centreY(), LEAST, MOST, others);
    }

    /** The same in a distance from a point. */
    double[] find(int room, double x, double y, double near, double far, List<Spot> others) {
        for (int round = 0; round < ROUNDS; round++) {
            int ways = 0;
            for (int i = 0; i < TRIES && ways < WAYS; i++) {
                double turn = luck.nextDouble() * 2 * Math.PI;
                double gap = gap(near, far, round);
                int px = (int) (x + Math.cos(turn) * gap);
                int py = (int) (y + Math.sin(turn) * gap);
                if (!isPlace(px, py, Math.max(1, room - round), round, others)) continue;
                ways++;
                if (hasWay(px, py, round)) return new double[]{px + .5, py + .5};
            }
        }
        return null;
    }

    /** The distance for one try. A later round also looks nearer and farther away. */
    private double gap(double near, double far, int round) {
        if (round < STRICT_ROUNDS) return near + luck.nextDouble() * (far - near);
        return near * .7 + luck.nextDouble() * (far * (round - 1));
    }

    private boolean isPlace(int x, int y, int room, int round, List<Spot> others) {
        boolean isLast = round == ROUNDS - 1;
        double gap = fromHome(x + .5, y + .5);
        if (!isLast && gap < LEAST + .5 || round < STRICT_ROUNDS && gap > MOST + 6) return false;
        if (!isDry(x, y, room) || realm.thrones.isTaken(x, y) || realm.isWarded(Realm.WILD, x, y)) return false;
        if (others.stream().anyMatch(s -> s.gap(x, y) < SPOT_GAP - SPOT_STEP * round)) return false;
        if (realm.sites.values().stream().anyMatch(s -> isNear(s, x, y, round))) return false;
        return isLast || realm.census.near(x, y, WILD_GAP).stream().noneMatch(u -> u.owner != Realm.PLAYER && u.kind != Kind.DEER && !u.kind.isStory());
    }

    private static boolean isNear(Site site, int x, int y, int round) {
        return Math.hypot(site.centreX() - x, site.centreY() - y) < gap(site, round);
    }

    private static int gap(Site site, int round) {
        if (site.owner == Realm.PLAYER) return HOME_GAP;
        return site.structure == Structure.TOWN_CENTER && site.owner > 0 ? TOWN_GAP[round] : CAMP_GAP[round];
    }

    /** Ground without a tree, a mine or a building, also in the spring when the ice is gone. */
    private boolean isDry(int x, int y, int room) {
        if (x < EDGE || y < EDGE || x >= realm.size - EDGE || y >= realm.size - EDGE) return false;
        for (int ty = y - room; ty <= y + room; ty++) {
            for (int tx = x - room; tx <= x + room; tx++) {
                if (Math.hypot((double) tx - x, (double) ty - y) <= room + .5 && !isClear(tx, ty)) return false;
            }
        }
        return true;
    }

    private boolean isClear(int x, int y) {
        return realm.isInside(x, y) && realm.terrain(x, y).canBuild && realm.nodeAt(x, y) == null && realm.siteAt(x, y) == null;
    }

    private boolean hasWay(int x, int y, int round) {
        if (!realm.hasWay(home, y * realm.size + x)) return false;
        if (round >= STRICT_ROUNDS || realm.isFrozen) return true;
        int[] way = way(home.centreX(), home.y + home.structure.size + 1.5, x + .5, y + .5);
        return way == null || way.length < DETOUR * Math.hypot(home.centreX() - x, home.centreY() - y);
    }

    /** The tiles from one place to another, for somebody of the player. Null if there is no way. */
    int[] way(double x, double y, double toX, double toY) {
        return realm.paths.find(x, y, new Paths.Goal((int) toX, (int) toY, (int) toX, (int) toY, 0), null, false, Realm.PLAYER, false);
    }

    /** False if somebody built here, or if the way is closed. */
    boolean isGood(Spot spot) {
        int x = (int) spot.x;
        int y = (int) spot.y;
        return isClear(x, y) && !realm.thrones.isTaken(x, y) && !realm.isWarded(Realm.WILD, spot.x, spot.y) && realm.hasWay(home, y * realm.size + x);
    }

    double fromHome(double x, double y) {
        return Math.hypot(home.centreX() - x, home.centreY() - y);
    }
}
