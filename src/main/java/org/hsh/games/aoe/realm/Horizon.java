package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The land behind the edge. When people of the player come near an edge of the map, new land appears there: forests,
 * rivers, snow and dry plains, with mines, animals, chests and camps. The old land keeps everything, but its places get
 * new numbers if the new land is in front of it.
 */
final class Horizon {
    /** Tiles of new land on two sides of the map. It must be a multiple of 8. */
    static final int STEP = 80;
    /** Longest side. The page and the search for ways are too slow above it. */
    static final int LIMIT = 1200;
    /** Nobody sees this far, so the player never sees the edge. */
    static final int NEAR = 28;
    /** The numbers of things below are for an area as large as the small valley. */
    private static final double AREA = Realm.SMALL * Realm.SMALL;
    private static final int GOLD = 4;
    private static final int STONE = 3;
    private static final int BERRIES = 4;
    private static final int CHESTS = 5;
    private static final int DEER = 3;
    private static final int WOLVES = 2;
    private static final double TOWN_GAP = 40;
    private static final double CAMP_GAP = 34;
    /** Snow and dry plains start this far behind the first map. */
    private static final double CLIMATE = 8;
    private static final double SNOW = .64;
    private static final double DRY = .34;
    /** Seas start this far behind the first map, where the hills of the noise are higher than this. */
    private static final double COAST = 14;
    private static final double SEA = .64;
    private static final double BEACH = .02;

    private final Realm realm;
    private final Noise noise;
    private final Random random;
    /** The old land on the new map: its first tile, and its size. */
    private int left;
    private int top;
    private int before;

    Horizon(Realm realm) {
        this.realm = realm;
        noise = new Noise(realm.landSeed);
        random = new Random(realm.landSeed + realm.size);
    }

    /** One time each second. */
    static void check(Realm realm) {
        if (realm.size < Realm.SIZE || realm.size + STEP > LIMIT) return;
        for (Unit unit : realm.units.values()) {
            if (unit.owner != Realm.PLAYER) continue;
            boolean isWest = unit.x < NEAR;
            boolean isNorth = unit.y < NEAR;
            boolean isEast = unit.x > realm.size - NEAR;
            boolean isSouth = unit.y > realm.size - NEAR;
            if (!isWest && !isNorth && !isEast && !isSouth) continue;
            // The map stays a square, so the other direction grows too: on the side that is nearer.
            boolean isLeft = isWest || !isEast && unit.x < realm.size / 2.0;
            boolean isAbove = isNorth || !isSouth && unit.y < realm.size / 2.0;
            grow(realm, isLeft ? STEP : 0, isAbove ? STEP : 0, unit);
            return;
        }
    }

    /** The number of a tile after the map got larger. */
    static int moved(int tile, int dx, int dy, int before, int now) {
        return (tile / before + dy) * now + tile % before + dx;
    }

    /** @param finder who hears about it */
    static void grow(Realm realm, int dx, int dy, Unit finder) {
        if (realm.landSeed == 0) realm.landSeed = realm.wildLuck.nextLong() | 1;
        int before = realm.size;
        realm.stretch(dx, dy, before + STEP);
        Horizon horizon = new Horizon(realm);
        horizon.left = dx;
        horizon.top = dy;
        horizon.before = before;
        horizon.make();
        realm.lords.getFirst().tell(Notice.Tone.GOOD, "You find new land.", finder.x, finder.y);
    }

    private boolean isNew(int x, int y) {
        return realm.isInside(x, y) && (x < left || y < top || x >= left + before || y >= top + before);
    }

    private void make() {
        // The first map in the numbers of this one.
        int first = realm.size - realm.steps * STEP;
        for (int y = 0; y < realm.size; y++) {
            for (int x = 0; x < realm.size; x++) if (isNew(x, y)) realm.land[y * realm.size + x] = ground(x, y, first);
        }
        realm.sea = new Sea(realm);
        for (int y = 0; y < realm.size; y++) {
            for (int x = 0; x < realm.size; x++) if (isNew(x, y) && realm.terrain(x, y).canBuild && isForest(x, y)) realm.grow(Growth.TREE, x, y);
        }
        openEdge();
        double area = ((double) realm.size * realm.size - (double) before * before) / AREA;
        for (int i = 0; i < area; i++) camp();
        clusters(Growth.GOLD, 7, GOLD * area);
        clusters(Growth.STONE, 5, STONE * area);
        clusters(Growth.BERRIES, 6, BERRIES * area);
        herds(Kind.DEER, 4, DEER * area);
        herds(Kind.WOLF, 2, WOLVES * area);
        realm.sea.stock(Integer.MAX_VALUE);
        for (int i = 0; i < CHESTS * area; i++) {
            int[] place = place(1);
            if (place != null) realm.grow(Growth.CHEST, place[0], place[1]);
        }
    }

    // --- The ground. It depends only on the place, so two parts of new land fit together.

    private Terrain ground(int x, int y, int first) {
        double wx = x - realm.shiftX;
        double wy = y - realm.shiftY;
        double out = Math.hypot(Math.max(0, Math.max(-wx, wx - first + 1)), Math.max(0, Math.max(-wy, wy - first + 1)));
        double ragged = 3 * noise.at(wx / 3 + 20, wy / 3);
        if (out < 8) {
            // A river of the first map ends in a small lake.
            double shore = toWater(x, y, first);
            if (shore < 4 + ragged) return Terrain.WATER;
            if (shore < 5.5 + ragged) return Terrain.SAND;
        }
        double bentX = wx + 34 * (noise.at(wx / 37 + 110, wy / 37) - .5);
        double bentY = wy + 34 * (noise.at(wx / 37 + 170, wy / 37) - .5);
        double river = Math.abs(noise.at(bentX / 64, bentY / 64) - .5 + .02 * (noise.at(wx / 7 + 60, wy / 7) - .5));
        boolean isFar = out > 7 + ragged;
        double sea = out < COAST + ragged ? 0 : noise.at(bentX / 58 + 1300, bentY / 58) + .05 * (noise.at(wx / 9 + 820, wy / 9) - .5);
        if (sea > SEA) return Terrain.SEA;
        if (sea > SEA - BEACH) return Terrain.SAND;
        if (isFar && river < .021) return noise.at(wx / 8 + 700, wy / 8) > .62 ? Terrain.FORD : Terrain.WATER;
        if (isFar && river < .034) return Terrain.SAND;
        double lake = noise.at(wx / 15 + 300, wy / 15);
        if (isFar && lake > .84) return Terrain.WATER;
        if (isFar && lake > .8) return Terrain.SAND;
        double climate = out > CLIMATE + 45 * noise.at(wx / 24 + 410, wy / 24) ? climate(wx, wy) : .5;
        if (climate > SNOW) return Terrain.SNOW;
        double dust = noise.at(wx / 11 + 200, wy / 11);
        if (climate < DRY) return dust > .7 ? Terrain.SAND : Terrain.DRY;
        return dust > .66 ? Terrain.DRY : Terrain.GRASS;
    }

    private double climate(double wx, double wy) {
        double x = wx + 60 * (noise.at(wx / 45 + 230, wy / 45) - .5);
        double y = wy + 60 * (noise.at(wx / 45 + 290, wy / 45) - .5);
        return noise.at(x / 95 + 900, y / 95) + .06 * (noise.at(wx / 9 + 33, wy / 9) - .5);
    }

    /** Distance to the nearest water of the first map. */
    private double toWater(int x, int y, int first) {
        double best = 1e9;
        for (int ty = y - 8; ty <= y + 8; ty++) {
            for (int tx = x - 8; tx <= x + 8; tx++) {
                boolean isFirst = tx >= realm.shiftX && ty >= realm.shiftY && tx < realm.shiftX + first && ty < realm.shiftY + first;
                if (isFirst && realm.isInside(tx, ty) && !isNew(tx, ty) && realm.terrain(tx, ty) == Terrain.WATER) best = Math.min(best, Math.hypot(tx - x, ty - y));
            }
        }
        return best;
    }

    private boolean isForest(int x, int y) {
        double wx = x - realm.shiftX;
        double wy = y - realm.shiftY;
        double thick = .72 * noise.at(wx / 9, wy / 9) + .28 * noise.at(wx / 3.5 + 40, wy / 3.5);
        double least = .7 - .2 * noise.at(wx / 31 + 500, wy / 31) + (climate(wx, wy) < DRY ? .13 : 0);
        return thick > least || random.nextInt(90) == 0;
    }

    /** The first map has a line of trees at its edge. It goes away where nobody saw it. */
    private void openEdge() {
        boolean[] explored = realm.lords.getFirst().explored;
        for (Node node : List.copyOf(realm.nodes.values())) {
            int x = node.x - left;
            int y = node.y - top;
            boolean isEdge = left > 0 && x < 2 || left == 0 && x >= before - 2 || top > 0 && y < 2 || top == 0 && y >= before - 2;
            if (!isEdge || isNew(node.x, node.y) || node.growth != Growth.TREE || explored[node.y * realm.size + node.x]) continue;
            if (!isForest(node.x, node.y)) realm.remove(node);
        }
    }

    // --- What people find there

    /** A place in the new land with free ground around it, or null. */
    private int[] place(int radius) {
        for (int attempt = 0; attempt < 60; attempt++) {
            int x = 6 + random.nextInt(realm.size - 12);
            int y = 6 + random.nextInt(realm.size - 12);
            boolean isFree = true;
            for (int ty = y - radius; ty <= y + radius && isFree; ty++) {
                for (int tx = x - radius; tx <= x + radius && isFree; tx++) {
                    Node node = realm.nodeAt(tx, ty);
                    isFree = isNew(tx, ty) && realm.terrain(tx, ty).canBuild && realm.siteAt(tx, ty) == null && (node == null || node.growth == Growth.TREE && tx != x);
                }
            }
            if (isFree) return new int[]{x, y};
        }
        return null;
    }

    private void camp() {
        for (int attempt = 0; attempt < 30; attempt++) {
            int[] place = place(5);
            if (place == null) return;
            int x = place[0];
            int y = place[1];
            boolean isNear = realm.sites.values().stream().anyMatch(s -> Math.hypot(s.x - x, s.y - y) < (s.owner == Realm.WILD ? CAMP_GAP : TOWN_GAP));
            if (isNear) continue;
            open(x, y, 6);
            trail(x, y);
            realm.raise(Realm.WILD, Structure.TENT, x - 4, y - 3);
            realm.raise(Realm.WILD, Structure.TENT, x + 2, y - 3);
            realm.raise(Realm.WILD, Structure.TENT, x - 1, y + 2);
            herd(x, y, Kind.BANDIT, 6);
            herd(x, y - 1, Kind.BANDIT_ARCHER, 3);
            realm.grow(Growth.CHEST, x, y);
            return;
        }
    }

    private void clusters(Growth growth, int count, double times) {
        for (int i = 0; i < times; i++) {
            int[] place = place(2);
            if (place == null) return;
            open(place[0], place[1], 3.6);
            List<int[]> tiles = new ArrayList<>();
            for (int y = place[1] - 1; y <= place[1] + 1; y++) for (int x = place[0] - 1; x <= place[0] + 1; x++) if (realm.nodeAt(x, y) == null) tiles.add(new int[]{x, y});
            for (int k = 0; k < count && !tiles.isEmpty(); k++) {
                int[] tile = tiles.remove(random.nextInt(tiles.size()));
                realm.grow(growth, tile[0], tile[1]);
            }
            trail(place[0], place[1]);
        }
    }

    private void herds(Kind kind, int count, double times) {
        for (int i = 0; i < times; i++) {
            int[] place = place(1);
            if (place != null) herd(place[0], place[1], kind, count);
        }
    }

    private void herd(int x, int y, Kind kind, int count) {
        for (int i = 0; i < count; i++) {
            int tile = realm.freeTile(x + random.nextInt(5) - 2, y + random.nextInt(5) - 2);
            realm.add(Realm.WILD, kind, tile % realm.size + .3 + random.nextDouble() * .4, tile / realm.size + .3 + random.nextDouble() * .4);
        }
    }

    private void open(int cx, int cy, double radius) {
        int reach = (int) radius;
        for (int y = cy - reach; y <= cy + reach; y++) for (int x = cx - reach; x <= cx + reach; x++) if (Math.hypot(x - cx, y - cy) < radius) cut(x, y);
    }

    private void cut(int x, int y) {
        Node node = realm.nodeAt(x, y);
        if (node != null && node.growth == Growth.TREE && isNew(x, y)) realm.remove(node);
    }

    /** A way to the old land through forests and rivers, so everything can be reached. */
    private void trail(int fromX, int fromY) {
        double toX = left + before / 2.0;
        double toY = top + before / 2.0;
        double length = Math.hypot(toX - fromX, toY - fromY);
        for (double t = 0; t <= length; t += .5) {
            double bend = 2.5 * Math.sin(t / 5);
            int cx = (int) (fromX + ((toX - fromX) * t - (toY - fromY) * bend) / length);
            int cy = (int) (fromY + ((toY - fromY) * t + (toX - fromX) * bend) / length);
            if (!isNew(cx, cy) && t > 3) return;
            for (int y = cy - 1; y <= cy + 1; y++) {
                for (int x = cx - 1; x <= cx + 1; x++) {
                    if (!isNew(x, y)) continue;
                    cut(x, y);
                    if (realm.terrain(x, y) == Terrain.WATER) realm.land[y * realm.size + x] = Terrain.FORD;
                }
            }
        }
    }
}
