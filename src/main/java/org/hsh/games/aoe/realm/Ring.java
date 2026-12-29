package org.hsh.games.aoe.realm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The line of a wall with eight sides around a town center, and the places for its gates. */
final class Ring {
    /** Nearer than this, the wall has no room for a town. */
    static final int NEAREST = 15;
    static final int FARTHEST = 19;
    /** Ground on both sides of a gate that must stay free. */
    static final int STREET = 2;
    /** The ground that counts as the open land, this far outside of the wall. */
    private static final int MARGIN = 10;

    private final Realm realm;
    /** The straight sides have the even numbers, and the slanting ones the odd numbers. Each side begins where the one before ends. */
    final List<List<int[]>> sides = new ArrayList<>();
    private final Set<Integer> tiles = new LinkedHashSet<>();
    private final int left;
    private final int top;
    private final int right;
    private final int bottom;

    Ring(Realm realm, Site centre, int radius) {
        this.realm = realm;
        left = centre.x - radius;
        top = centre.y - radius;
        right = centre.x + centre.structure.size - 1 + radius;
        bottom = centre.y + centre.structure.size - 1 + radius;
        int cut = radius / 2 + 1;
        int[][] corners = {{left + cut, top}, {right - cut, top}, {right, top + cut}, {right, bottom - cut}, {right - cut, bottom}, {left + cut, bottom}, {left, bottom - cut}, {left, top + cut}};
        for (int i = 0; i < corners.length; i++) {
            int[] to = corners[(i + 1) % corners.length];
            sides.add(Orders.line(corners[i][0], corners[i][1], to[0], to[1]));
            for (int[] tile : sides.getLast()) tiles.add(number(tile[0], tile[1]));
        }
    }

    /** The line that needs the fewest pieces and has the fewest places that nobody can close. */
    static int bestRadius(Realm realm, Lord lord, Site centre) {
        int best = NEAREST;
        int least = Integer.MAX_VALUE;
        for (int radius = NEAREST; radius <= FARTHEST; radius++) {
            int cost = 0;
            for (List<int[]> side : new Ring(realm, centre, radius).sides) {
                for (int[] tile : side) {
                    if (!realm.isInside(tile[0], tile[1])) continue;
                    Site site = realm.siteAt(tile[0], tile[1]);
                    boolean isHole = realm.isOpen(tile[0], tile[1], lord.id) && (site != null || !realm.terrain(tile[0], tile[1]).canBuild);
                    cost += isHole ? 30 : site != null ? 6 : realm.isOpen(tile[0], tile[1]) ? 1 : 0;
                }
            }
            if (cost >= least) continue;
            least = cost;
            best = radius;
        }
        return best;
    }

    private int number(int x, int y) {
        return y * realm.size + x;
    }

    /** True if a building of this size stands on the line. */
    boolean touches(int x, int y, int size) {
        for (int ty = y; ty < y + size; ty++) for (int tx = x; tx < x + size; tx++) if (tiles.contains(number(tx, ty))) return true;
        return false;
    }

    /**
     * One place for a gate on each straight side, or null for a side without a good one. A gate goes from the town to
     * the open land, and not to a place between the wall and a forest.
     */
    List<int[]> gates(Lord lord, Site centre) {
        Set<Integer> outside = new LinkedHashSet<>();
        Deque<Integer> next = new ArrayDeque<>();
        int x0 = Math.max(0, left - MARGIN);
        int y0 = Math.max(0, top - MARGIN);
        int x1 = Math.min(realm.size - 1, right + MARGIN);
        int y1 = Math.min(realm.size - 1, bottom + MARGIN);
        for (int x = x0; x <= x1; x++) {
            visit(x, y0, outside, next);
            visit(x, y1, outside, next);
        }
        for (int y = y0; y <= y1; y++) {
            visit(x0, y, outside, next);
            visit(x1, y, outside, next);
        }
        flood(outside, next, x0, y0, x1, y1);
        Set<Integer> inside = new LinkedHashSet<>();
        for (int x = centre.x - 1; x <= centre.x + centre.structure.size; x++) {
            visit(x, centre.y - 1, inside, next);
            visit(x, centre.y + centre.structure.size, inside, next);
        }
        flood(inside, next, x0, y0, x1, y1);
        List<int[]> gates = new ArrayList<>();
        for (int i = 0; i < sides.size(); i += 2) gates.add(gate(lord, i, inside, outside));
        return gates;
    }

    private void visit(int x, int y, Set<Integer> known, Deque<Integer> next) {
        if (!tiles.contains(number(x, y)) && realm.isOpen(x, y) && known.add(number(x, y))) next.add(number(x, y));
    }

    private void flood(Set<Integer> known, Deque<Integer> next, int x0, int y0, int x1, int y1) {
        while (!next.isEmpty()) {
            int tile = next.poll();
            int x = tile % realm.size;
            int y = tile / realm.size;
            if (x > x0) visit(x - 1, y, known, next);
            if (x < x1) visit(x + 1, y, known, next);
            if (y > y0) visit(x, y - 1, known, next);
            if (y < y1) visit(x, y + 1, known, next);
        }
    }

    /** The good place that is nearest to the middle of the side. */
    private int[] gate(Lord lord, int number, Set<Integer> inside, Set<Integer> outside) {
        List<int[]> side = sides.get(number);
        int outX = number == 2 ? 1 : number == 6 ? -1 : 0;
        int outY = number == 0 ? -1 : number == 4 ? 1 : 0;
        int middle = side.size() / 2;
        for (int off = 0; off < side.size(); off++) {
            int at = middle + (off % 2 == 0 ? off / 2 : -(off + 1) / 2);
            if (at < 1 || at >= side.size() - 1) continue;
            int x = side.get(at)[0];
            int y = side.get(at)[1];
            boolean isGood = realm.obstacle(lord, Structure.GATE, x, y) == null;
            for (int step = 1; step <= STREET && isGood; step++) isGood = outside.contains(number(x + outX * step, y + outY * step)) && inside.contains(number(x - outX * step, y - outY * step));
            if (isGood) return side.get(at);
        }
        return null;
    }
}
