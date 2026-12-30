package org.hsh.games.aoe.realm;

import java.util.Arrays;

/** The open tiles of a search for a way: the one with the lowest cost comes first, and then the one with the lowest number. */
final class Queue {
    private double[] costs = new double[1024];
    private int[] tiles = new int[1024];
    private int count;

    void clear() {
        count = 0;
    }

    boolean isEmpty() {
        return count == 0;
    }

    void add(int tile, double cost) {
        if (count == tiles.length) {
            costs = Arrays.copyOf(costs, 2 * count);
            tiles = Arrays.copyOf(tiles, 2 * count);
        }
        int place = count++;
        while (place > 0) {
            int above = (place - 1) / 2;
            if (!isBefore(cost, tile, above)) break;
            costs[place] = costs[above];
            tiles[place] = tiles[above];
            place = above;
        }
        costs[place] = cost;
        tiles[place] = tile;
    }

    int poll() {
        int first = tiles[0];
        count--;
        double cost = costs[count];
        int tile = tiles[count];
        int place = 0;
        while (2 * place + 1 < count) {
            int below = 2 * place + 1;
            if (below + 1 < count && isBefore(costs[below + 1], tiles[below + 1], below)) below++;
            if (!isBefore(costs[below], tiles[below], cost, tile)) break;
            costs[place] = costs[below];
            tiles[place] = tiles[below];
            place = below;
        }
        costs[place] = cost;
        tiles[place] = tile;
        return first;
    }

    private boolean isBefore(double cost, int tile, int other) {
        return isBefore(cost, tile, costs[other], tiles[other]);
    }

    /** The end of a way is a number below zero. */
    private static boolean isBefore(double cost, int tile, double otherCost, int otherTile) {
        return cost < otherCost || cost == otherCost && (tile < 0 ? ~tile : tile) < (otherTile < 0 ? ~otherTile : otherTile);
    }
}
