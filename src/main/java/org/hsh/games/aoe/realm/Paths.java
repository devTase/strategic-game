package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.PriorityQueue;

/** Finds a way over the open tiles (A*), and makes it straight where nothing is in between. */
final class Paths {
    private static final double SQRT2 = Math.sqrt(2);
    /** A place where somebody stands is this many tiles worse than a free one. */
    private static final double CROWD = 2.5;
    /** Who attacks goes this many tiles around a wall. If the way around it is longer, the wall must fall. */
    private static final double BREACH = 22;
    /** A search looks at so many tiles, or at a quarter of a very large map. */
    private static final int LIMIT = 110_000;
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

    private record Step(int tile, double cost, boolean isEnd) {
    }

    private final Realm realm;
    private final int size;
    private final double[] cost;
    private final int[] from;
    /** The search that wrote the cost of each tile. Older ones do not count, so nothing must be cleared. */
    private final int[] stamp;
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
        int left = Math.max(LIMIT, size * size / 4);
        int start = (int) startY * size + (int) startX;
        search++;
        PriorityQueue<Step> open = new PriorityQueue<>((a, b) -> a.cost != b.cost ? Double.compare(a.cost, b.cost) : Integer.compare(a.tile, b.tile));
        stamp[start] = search;
        cost[start] = 0;
        from[start] = -1;
        open.add(new Step(start, 0, false));
        int best = start;
        int bestGap = Integer.MAX_VALUE;
        while (!open.isEmpty() && left-- > 0) {
            Step step = open.poll();
            int tile = step.tile;
            if (step.isEnd) return way(tile, startX, startY, owner);
            int x = tile % size;
            int y = tile / size;
            // A builder can be on the ground of the new building. It must leave that ground first.
            if (goal.isReached(x, y) && (isShip ? realm.isWater(x, y) : realm.isOpen(x, y))) open.add(new Step(tile, cost[tile] + (crowd == null ? 0 : CROWD * crowd[tile]), true));
            int gap = goal.gap(x, y);
            if (gap < bestGap) {
                bestGap = gap;
                best = tile;
            }
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int nx = x + dx;
                    int ny = y + dy;
                    if (dx == 0 && dy == 0) continue;
                    boolean isWall = !isOpen(nx, ny, owner);
                    if (isWall && !(breaks && isEnemyWall(nx, ny, owner))) continue;
                    // No way through the gap between two corners.
                    if (dx != 0 && dy != 0 && (!isOpen(nx, y, owner) || !isOpen(x, ny, owner))) continue;
                    int next = ny * size + nx;
                    double sum = cost[tile] + (dx != 0 && dy != 0 ? SQRT2 : 1) + (isWall ? BREACH : 0);
                    if (stamp[next] == search && sum >= cost[next] - 1e-9) continue;
                    stamp[next] = search;
                    cost[next] = sum;
                    from[next] = tile;
                    open.add(new Step(next, sum + goal.distance(nx, ny), false));
                }
            }
        }
        return nearest ? way(best, startX, startY, owner) : null;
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
