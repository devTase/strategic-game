package org.hsh.games.aoe.realm;

import java.util.BitSet;

/**
 * Finds the next place that the lurker goes to: a tile that the town does not know, and to which a way goes. It looks
 * only at tiles that somebody can walk to, so a closed place never costs a long search for a way.
 */
final class Frontier {
    /** A first look is at so many tiles. Only when they have nothing, the search takes the whole map. */
    private static final int NEAR = 40_000;
    /** The town is explored in rings of this width. */
    private static final int RING = 24;
    /** The lurker stays so far away from the place where he saw an enemy. */
    static final int DANGER = 14;
    /** With enemies near, he goes in steps of so many tiles, so his way goes around them. */
    private static final int HOP = 10;
    /** The first pass looks only at each fourth tile, so small holes come at the end. */
    private static final int COARSE = 3;

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final Realm realm;
    private final Lord lord;
    private final Lurker man;
    private final int size;
    private BitSet seen;
    private int[] open;
    /** For each open tile, the place in the list of the tile before it. */
    private int[] back;
    private int count;
    private boolean isCut;

    Frontier(Realm realm, Lord lord, Lurker man) {
        this.realm = realm;
        this.lord = lord;
        this.man = man;
        this.size = realm.size;
    }

    /** The next tile, or -1 if the town knows all the land that he can reach. */
    int next(int start) {
        for (int mask : new int[]{COARSE, 0}) {
            int best = search(start, mask, Math.min(NEAR, size * size));
            if (best < 0 && isCut) best = search(start, mask, size * size);
            if (best >= 0) return open[best];
        }
        return -1;
    }

    /** The first step on the way to the tile that next() found. */
    int step(int target) {
        int length = 0;
        int end = 0;
        while (open[end] != target) end++;
        for (int i = end; i > 0; i = back[i]) length++;
        for (int i = length; i > HOP; i--) end = back[end];
        return open[end];
    }

    /** The place in the list of the nearest wanted tile of the ring that is nearest to the middle, or -1. */
    private int search(int start, int mask, int limit) {
        seen = new BitSet(size * size);
        open = new int[limit];
        back = new int[limit];
        open[0] = start;
        seen.set(start);
        count = 1;
        isCut = false;
        int best = -1, ring = Integer.MAX_VALUE;
        for (int i = 0; i < count && ring > 0; i++) {
            int x = open[i] % size;
            int y = open[i] / size;
            if ((x & mask) == mask / 2 && (y & mask) == mask / 2 && isWanted(x, y) && man.ring(x, y, RING) < ring) {
                ring = man.ring(x, y, RING);
                best = i;
            }
            spread(i, x, y);
        }
        return best;
    }

    private boolean isWanted(int x, int y) {
        return !lord.known.has(x, y) && man.mayGo(x, y, realm.ticks());
    }

    private void spread(int from, int x, int y) {
        for (int[] side : SIDES) {
            int tx = x + side[0];
            int ty = y + side[1];
            if (!realm.isOpen(tx, ty, lord.id) || seen.get(ty * size + tx) || !man.mayPass(tx, ty, realm.ticks())) continue;
            if (count == open.length) {
                isCut = true;
                return;
            }
            seen.set(ty * size + tx);
            back[count] = from;
            open[count++] = ty * size + tx;
        }
    }
}
