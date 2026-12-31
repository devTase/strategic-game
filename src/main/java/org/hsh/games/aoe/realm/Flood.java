package org.hsh.games.aoe.realm;

import java.util.Arrays;

/**
 * The open tiles around one place, the near ones first, and the way from each of them back to this place. Thus a hundred
 * people find their way to the same place with one search.
 */
final class Flood {
    /** Where the search can go. */
    interface Ground {
        boolean isOpen(int x, int y);
    }

    /** The straight ones come first, so a way has few corners. */
    static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private final Ground ground;
    private final int size;
    /** The search stays in a square around its start, so it needs little memory on a large map. */
    private final int left;
    private final int top;
    private final int side;
    /** For each tile of the square, the tile before it and 1. 0 where nobody was. */
    private final int[] from;
    private int[] tiles = new int[256];
    private int count;
    private int next;

    Flood(int size, int start, int radius, Ground ground) {
        this.size = size;
        this.ground = ground;
        left = start % size - radius;
        top = start / size - radius;
        side = 2 * radius + 1;
        from = new int[side * side];
        add(start, start);
    }

    private void add(int tile, int before) {
        if (count == tiles.length) tiles = Arrays.copyOf(tiles, 2 * count);
        tiles[count++] = tile;
        from[place(tile)] = before + 1;
    }

    private int place(int tile) {
        return (tile / size - top) * side + tile % size - left;
    }

    private boolean isInside(int x, int y) {
        return x >= left && y >= top && x < left + side && y < top + side;
    }

    /** The next tile, or -1 if there is no other one. */
    int next() {
        if (next == count) return -1;
        int tile = tiles[next++];
        int x = tile % size;
        int y = tile / size;
        for (int[] step : SIDES) {
            int tx = x + step[0];
            int ty = y + step[1];
            if (!isInside(tx, ty) || !ground.isOpen(tx, ty) || from[(ty - top) * side + tx - left] != 0) continue;
            // No way through the gap between two corners.
            if (step[0] != 0 && step[1] != 0 && (!ground.isOpen(tx, y) || !ground.isOpen(x, ty))) continue;
            add(ty * size + tx, tile);
        }
        return tile;
    }

    /** Goes on until this many tiles are known, or all of them. */
    Flood atLeast(int wanted) {
        while (count < wanted && next() >= 0) ;
        return this;
    }

    int count() {
        return count;
    }

    /** The tile with this number. The start is 0. */
    int tile(int index) {
        return tiles[index];
    }

    boolean has(int tile) {
        return isInside(tile % size, tile / size) && from[place(tile)] != 0;
    }

    /** The tiles from this one to the start, both included. */
    int[] back(int tile) {
        int length = 1;
        for (int t = tile; before(t) != t; t = before(t)) length++;
        int[] way = new int[length];
        way[0] = tile;
        for (int i = 1; i < length; i++) way[i] = before(way[i - 1]);
        return way;
    }

    private int before(int tile) {
        return from[place(tile)] - 1;
    }

    /** The tiles from one to the other, both included. It does not go farther to the start than it must. */
    int[] between(int one, int two) {
        int[] first = back(one);
        int[] second = back(two);
        int i = first.length - 1;
        int j = second.length - 1;
        while (i > 0 && j > 0 && first[i - 1] == second[j - 1]) {
            i--;
            j--;
        }
        int[] way = Arrays.copyOf(first, i + 1 + j);
        for (int k = 0; k < j; k++) way[i + 1 + k] = second[j - 1 - k];
        return way;
    }
}
