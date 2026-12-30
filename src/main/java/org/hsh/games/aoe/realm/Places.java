package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Homes or camps on a new map. It finds the ones near a tile without a look at all of them. */
final class Places {
    /** Tiles on each side of a cell. No question about a distance is for more than this. */
    private static final int CELL = 64;

    final List<double[]> all = new ArrayList<>();
    /** Only asked for one cell, so its order is not important. */
    private final Map<Integer, List<double[]>> cells = new HashMap<>();

    void add(double[] place) {
        all.add(place);
        cells.computeIfAbsent(cell(place[0], place[1], 0, 0), c -> new ArrayList<>()).add(place);
    }

    private static int cell(double x, double y, int right, int down) {
        return ((int) Math.floor(y / CELL) + down + 1) * 1000 + (int) Math.floor(x / CELL) + right + 1;
    }

    /** The distance to the nearest one, or a very large number if it is farther away than a cell. */
    double gap(double x, double y) {
        double gap = 1e9;
        for (int down = -1; down <= 1; down++) {
            for (int right = -1; right <= 1; right++) {
                for (double[] place : cells.getOrDefault(cell(x, y, right, down), List.of())) gap = Math.min(gap, Math.hypot(place[0] - x, place[1] - y));
            }
        }
        return gap;
    }

    double[] nearest(double x, double y) {
        double[] best = all.getFirst();
        for (double[] place : all) if (Math.hypot(place[0] - x, place[1] - y) < Math.hypot(best[0] - x, best[1] - y)) best = place;
        return best;
    }
}
