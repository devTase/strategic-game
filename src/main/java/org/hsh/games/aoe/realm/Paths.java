package org.hsh.games.aoe.realm;

import java.util.Arrays;

/** Finds a way over the open tiles (A*), and makes it straight where nothing is in between. */
final class Paths {
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final double SQRT2 = Math.sqrt(2);
    /** A place where somebody stands is this many tiles worse than a free one. */
    private static final double CROWD = 2.5;
    /** Who attacks goes this many tiles around a wall. If the way around it is longer, the wall must fall. */
    private static final double BREACH = 22;
    /** A search looks at so many tiles, or at a quarter of a very large map. */
    private static final int LIMIT = 110_000;
    /** After so many tiles a search asks one time if the goal is in a closed place with fewer tiles than {@link #CLOSED}. */
    private static final int DOUBT = 1200;
    private static final int CLOSED = 1500;
    /** If the goal is closed, a search for the nearest place ends after so many tiles that are not nearer. */
    private static final int PATIENCE = 4000;
    /** Walks through the walls of everybody. */
    static final int NOBODY = -2;

    /** The tiles from (x0, y0) to (x1, y1), both included. {@code reach} 1 means a tile beside them, 0 a tile of them. */
    record Goal(int x0, int y0, int x1, int y1, int reach) {
        int gap(int x, int y) {
            return Math.max(Math.max(x0 - x, x - x1), Math.max(Math.max(y0 - y, y - y1), 0));
        }

        /** The shortest way to the goal without obstacles. */
        double distance(int x, int y) {
            int dx = Math.max(0, Math.max(x0 - x, x - x1) - reach);
            int dy = Math.max(0, Math.max(y0 - y, y - y1) - reach);
            return Math.max(dx, dy) + (SQRT2 - 1) * Math.min(dx, dy);
        }

        boolean isReached(int x, int y) {
            return gap(x, y) <= reach;
        }
    }

    private final Realm realm;
    private final int size;
    private final double[] cost;
    private final int[] from;
    /** The search that wrote the cost of each tile. Older ones do not count, so nothing must be cleared. */
    private final int[] stamp;
    private final Queue open = new Queue();
    /** The tiles around a goal, for the question if it is closed. */
    private final int[] around = new int[CLOSED];
    private final int[] flood;
    private int floods;
    private int search;
    private boolean isShip;
    /** The wall that closes the way of the last search, or 0. */
    int wall;

    Paths(Realm realm) {
        this.realm = realm;
        size = realm.size;
        cost = new double[size * size];
        from = new int[size * size];
        stamp = new int[size * size];
        flood = new int[size * size];
    }

    /**
     * The tiles to walk without the first one, or null if the goal has no open way.
     *
     * @param crowd   number of units that stand on each tile, or null if it is not important
     * @param nearest go to the nearest tile if there is no way
     * @param owner    whose gates are open
     * @param breaks   the way can go through walls of others. It then ends before the first one, and {@link #wall} is its number
     */
    int[] find(double startX, double startY, Goal goal, int[] crowd, boolean nearest, int owner, boolean breaks) {
        return find(startX, startY, goal, crowd, nearest, owner, breaks, false);
    }

    /** @param isShip the way is on water and not on land */
    int[] find(double startX, double startY, Goal goal, int[] crowd, boolean nearest, int owner, boolean breaks, boolean isShip) {
        this.isShip = isShip;
        wall = 0;
        int left = realm.isWorld() ? LIMIT : Math.max(LIMIT, size * size / 4);
        int start = (int) startY * size + (int) startX;
        search++;
        open.clear();
        stamp[start] = search;
        cost[start] = 0;
        from[start] = -1;
        open.add(start, 0);
        int best = start;
        int bestGap = Integer.MAX_VALUE;
        int doubt = left - DOUBT;
        boolean isHopeless = false;
        while (!open.isEmpty() && left-- > 0) {
            if (left == doubt && isClosed(goal, owner, breaks)) {
                if (!nearest) return null;
                isHopeless = true;
                left = PATIENCE;
            }
            int tile = open.poll();
            // The end of a way comes a second time, with a number below zero.
            if (tile < 0) return way(~tile, startX, startY, owner);
            int x = tile % size;
            int y = tile / size;
            // A builder can be on the ground of the new building. It must leave that ground first.
            if (goal.isReached(x, y) && (isShip ? realm.isWater(x, y) : realm.isOpen(x, y))) open.add(~tile, cost[tile] + (crowd == null ? 0 : CROWD * crowd[tile]));
            int gap = goal.gap(x, y);
            if (gap < bestGap) {
                bestGap = gap;
                best = tile;
                if (isHopeless) left = PATIENCE;
            }
            spread(tile, goal, owner, breaks);
        }
        return nearest ? way(best, startX, startY, owner) : null;
    }

    /** Adds the tiles beside this one to the search. */
    private void spread(int tile, Goal goal, int owner, boolean breaks) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (dx != 0 || dy != 0) step(tile, dx, dy, goal, owner, breaks);
            }
        }
    }

    private void step(int tile, int dx, int dy, Goal goal, int owner, boolean breaks) {
        int x = tile % size + dx;
        int y = tile / size + dy;
        boolean isWall = !isOpen(x, y, owner);
        if (isWall && !(breaks && isEnemyWall(x, y, owner))) return;
        boolean isCorner = dx != 0 && dy != 0;
        // No way through the gap between two corners.
        if (isCorner && (!isOpen(x, y - dy, owner) || !isOpen(x - dx, y, owner))) return;
        int next = y * size + x;
        double sum = cost[tile] + (isCorner ? SQRT2 : 1) + (isWall ? BREACH : 0);
        if (stamp[next] == search && sum >= cost[next] - 1e-9) return;
        stamp[next] = search;
        cost[next] = sum;
        from[next] = tile;
        open.add(next, sum + goal.distance(x, y));
    }

    /** True if no way goes from the goal to a tile that the search knows. A long search for such a goal finds nothing. */
    private boolean isClosed(Goal goal, int owner, boolean breaks) {
        floods++;
        int count = 0;
        for (int y = goal.y0 - goal.reach; y <= goal.y1 + goal.reach; y++) {
            for (int x = goal.x0 - goal.reach; x <= goal.x1 + goal.reach; x++) {
                if (canPass(x, y, owner, breaks)) count = visit(y * size + x, count);
                if (count < 0) return false;
            }
        }
        for (int i = 0; i < count; i++) {
            // A step through a corner needs both tiles beside it, so these four are enough.
            for (int[] side : SIDES) {
                int x = around[i] % size + side[0];
                int y = around[i] / size + side[1];
                if (canPass(x, y, owner, breaks)) count = visit(y * size + x, count);
                if (count < 0) return false;
            }
        }
        return true;
    }

    private boolean canPass(int x, int y, int owner, boolean breaks) {
        return isOpen(x, y, owner) || breaks && isEnemyWall(x, y, owner);
    }

    /** The new number of tiles around the goal, or -1 if the place is not closed. */
    private int visit(int tile, int count) {
        if (flood[tile] == floods) return count;
        if (stamp[tile] == search || count == CLOSED) return -1;
        flood[tile] = floods;
        around[count] = tile;
        return count + 1;
    }

    private boolean isOpen(int x, int y, int owner) {
        return isShip ? realm.isWater(x, y) : realm.isOpen(x, y, owner);
    }

    private boolean isEnemyWall(int x, int y, int owner) {
        Site site = realm.siteAt(x, y);
        return site != null && site.structure.isBarrier() && realm.isEnemy(owner, site.owner) && !realm.isWarded(owner, x + .5, y + .5);
    }

    private int[] way(int end, double startX, double startY, int owner) {
        int count = 0;
        for (int tile = end; from[tile] >= 0; tile = from[tile]) count++;
        int[] tiles = new int[count];
        for (int tile = end; from[tile] >= 0; tile = from[tile]) tiles[--count] = tile;
        for (int i = 0; i < tiles.length; i++) {
            if (!isEnemyWall(tiles[i] % size, tiles[i] / size, owner) || isOpen(tiles[i] % size, tiles[i] / size, owner)) continue;
            wall = realm.siteAt(tiles[i] % size, tiles[i] / size).id;
            tiles = Arrays.copyOf(tiles, i);
        }
        return straight(tiles, startX, startY, owner);
    }

    /** The same way for people on land, from a search that knows only whole tiles. */
    int[] onLand(int[] tiles, double startX, double startY, int owner) {
        isShip = false;
        return straight(tiles, startX, startY, owner);
    }

    /** Leaves out each tile that a straight line can pass. */
    private int[] straight(int[] tiles, double startX, double startY, int owner) {
        if (tiles.length < 2) return tiles;
        int[] straight = new int[tiles.length];
        int kept = 0;
        double x = startX;
        double y = startY;
        for (int i = 0; i < tiles.length - 1; i++) {
            if (isClear(x, y, tiles[i + 1] % size + .5, tiles[i + 1] / size + .5, owner)) continue;
            straight[kept++] = tiles[i];
            x = tiles[i] % size + .5;
            y = tiles[i] / size + .5;
        }
        straight[kept++] = tiles[tiles.length - 1];
        return Arrays.copyOf(straight, kept);
    }

    private boolean isClear(double x, double y, double toX, double toY, int owner) {
        double length = Math.hypot(toX - x, toY - y);
        double sideX = -(toY - y) / length * .3;
        double sideY = (toX - x) / length * .3;
        int steps = (int) Math.ceil(length / .25);
        for (int i = 1; i <= steps; i++) {
            double px = x + (toX - x) * i / steps;
            double py = y + (toY - y) * i / steps;
            if (!isOpen((int) (px + sideX), (int) (py + sideY), owner) || !isOpen((int) (px - sideX), (int) (py - sideY), owner)) return false;
        }
        return true;
    }
}
