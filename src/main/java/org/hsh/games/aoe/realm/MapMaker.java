package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Makes the land: the home of the player, a river with three fords, forests, mines and animals, and the bandit camp
 * on the other side. A straight line without trees goes to each important place, so no forest can close it.
 */
final class MapMaker {
    private static final double RIVER = 2.3;
    private static final double BANK = 3.7;

    private final Realm realm;
    private final Random random;
    private final int size;
    private final long noiseSeed;
    private final Growth[] plan;
    private final double homeX;
    private final double homeY;
    private final double campX;
    private final double campY;
    private final List<double[]> fords = new ArrayList<>();

    MapMaker(Realm realm) {
        this.realm = realm;
        this.random = realm.random;
        this.size = Realm.SIZE;
        this.noiseSeed = random.nextLong();
        this.plan = new Growth[size * size];
        boolean isWest = random.nextBoolean();
        boolean isNorth = random.nextBoolean();
        homeX = isWest ? 26 + random.nextInt(5) : size - 27 - random.nextInt(5);
        homeY = isNorth ? 26 + random.nextInt(5) : size - 27 - random.nextInt(5);
        campX = isWest ? size - 17 : 17;
        campY = isNorth ? size - 17 : 17;
    }

    void make() {
        river();
        forests();
        double angle = random.nextDouble() * Math.PI * 2;
        cluster(Growth.BERRIES, 6, angle, 7.5);
        cluster(Growth.GOLD, 6, angle + 1.4, 11);
        cluster(Growth.STONE, 4, angle + 2.7, 12);
        grove(angle + 4.0, 12);
        grove(angle + 5.2, 13);
        far(Growth.GOLD, 6, 6);
        far(Growth.STONE, 4, 5);
        far(Growth.BERRIES, 6, 5);
        for (double[] ford : fords) {
            clear(homeX, homeY, ford[0], ford[1]);
            clear(ford[0], ford[1], campX, campY);
        }
        open(homeX, homeY, 6);
        open(campX, campY, 6);
        // Some single trees near the town center, for the first minutes.
        for (int i = 0; i < 7; i++) {
            double turn = angle + .7 + i * .9;
            int x = (int) (homeX + Math.cos(turn) * (6.3 + random.nextDouble()));
            int y = (int) (homeY + Math.sin(turn) * (6.3 + random.nextDouble()));
            if (plan[y * size + x] == null) plan[y * size + x] = Growth.TREE;
        }
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (plan[y * size + x] != null && realm.terrain(x, y).canBuild) realm.grow(plan[y * size + x], x, y);
            }
        }
        people(angle);
    }

    private void river() {
        double midX = (homeX + campX) / 2;
        double midY = (homeY + campY) / 2;
        double length = Math.hypot(campX - homeX, campY - homeY);
        double dx = (campX - homeX) / length;
        double dy = (campY - homeY) / length;
        double[] crossings = {-22 + random.nextInt(5), random.nextInt(7) - 3, 18 + random.nextInt(5)};
        double[] nearest = {99, 99, 99};
        for (int i = 0; i < 3; i++) fords.add(new double[]{midX, midY});
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double across = (x + .5 - midX) * dx + (y + .5 - midY) * dy;
                double along = -(x + .5 - midX) * dy + (y + .5 - midY) * dx;
                double d = Math.abs(across + 9 * (noise(along / 17 + 50, 7.3) - .5) + 3 * (noise(along / 6 + 90, 3.1) - .5));
                int ford = -1;
                for (int i = 0; i < 3; i++) {
                    if (Math.abs(along - crossings[i]) < 2.6) ford = i;
                    double middle = d + Math.abs(along - crossings[i]);
                    if (middle < nearest[i]) {
                        nearest[i] = middle;
                        fords.set(i, new double[]{x + .5, y + .5});
                    }
                }
                Terrain ground = d < RIVER ? ford >= 0 ? Terrain.FORD : Terrain.WATER : d < BANK ? Terrain.SAND
                        : noise(x / 11.0 + 200, y / 11.0) > .66 ? Terrain.DRY : Terrain.GRASS;
                realm.land[y * size + x] = ground;
            }
        }
    }

    private void forests() {
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double thick = .72 * noise(x / 9.0, y / 9.0) + .28 * noise(x / 3.5 + 40, y / 3.5);
                boolean isEdge = x < 2 || y < 2 || x >= size - 2 || y >= size - 2;
                boolean isFree = Math.hypot(x - homeX, y - homeY) > 10 && Math.hypot(x - campX, y - campY) > 7;
                if (isFree && (thick > .585 || isEdge && random.nextInt(3) > 0 || random.nextInt(90) == 0)) plan[y * size + x] = Growth.TREE;
            }
        }
    }

    /** A forest near the home, with a way to it. */
    private void grove(double angle, double distance) {
        double cx = homeX + Math.cos(angle) * distance;
        double cy = homeY + Math.sin(angle) * distance;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (Math.hypot(x + .5 - cx, y + .5 - cy) < 2.6 + 2.2 * noise(x / 2.5 + 9, y / 2.5)) plan[y * size + x] = Growth.TREE;
            }
        }
        clear(homeX, homeY, cx - Math.cos(angle) * 4.5, cy - Math.sin(angle) * 4.5);
    }

    private void cluster(Growth growth, int count, double angle, double distance) {
        place(growth, count, homeX + Math.cos(angle) * distance, homeY + Math.sin(angle) * distance);
    }

    private void far(Growth growth, int count, int clusters) {
        for (int i = 0; i < clusters; i++) {
            for (int attempt = 0; attempt < 40; attempt++) {
                double x = 7 + random.nextInt(size - 14);
                double y = 7 + random.nextInt(size - 14);
                if (Math.hypot(x - homeX, y - homeY) < 19 || Math.hypot(x - campX, y - campY) < 9) continue;
                if (!isDry(x, y, 3)) continue;
                place(growth, count, x, y);
                break;
            }
        }
    }

    private boolean isDry(double cx, double cy, int radius) {
        for (int y = (int) cy - radius; y <= cy + radius; y++) {
            for (int x = (int) cx - radius; x <= cx + radius; x++) {
                if (x < 0 || y < 0 || x >= size || y >= size || !realm.terrain(x, y).canBuild) return false;
            }
        }
        return true;
    }

    /** A group of mines or bushes with free ground around it. */
    private void place(Growth growth, int count, double cx, double cy) {
        open(cx, cy, 3.6);
        int x = (int) cx;
        int y = (int) cy;
        int placed = 0;
        for (int attempt = 0; placed < count && attempt < 200; attempt++) {
            int nx = x + random.nextInt(3) - 1;
            int ny = y + random.nextInt(3) - 1;
            if (plan[ny * size + nx] == null) {
                plan[ny * size + nx] = growth;
                placed++;
            }
            if (random.nextInt(4) == 0) {
                x = Math.clamp(nx, (int) cx - 1, (int) cx + 1);
                y = Math.clamp(ny, (int) cy - 1, (int) cy + 1);
            }
        }
        clear(homeX, homeY, cx, cy);
    }

    private void open(double cx, double cy, double radius) {
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (Math.hypot(x + .5 - cx, y + .5 - cy) < radius) plan[y * size + x] = null;
            }
        }
    }

    /** Removes the trees on a line. It keeps mines and bushes. */
    private void clear(double fromX, double fromY, double toX, double toY) {
        double length = Math.hypot(toX - fromX, toY - fromY);
        for (double t = 0; t <= length; t += .5) {
            double bend = 2.5 * Math.sin(t / 5);
            double x = fromX + (toX - fromX) * t / length - (toY - fromY) / length * bend * Math.min(1, (length - t) / 6);
            double y = fromY + (toY - fromY) * t / length + (toX - fromX) / length * bend * Math.min(1, (length - t) / 6);
            for (int ty = (int) (y - 1); ty <= y + 1; ty++) {
                for (int tx = (int) (x - 1); tx <= x + 1; tx++) {
                    if (tx >= 0 && ty >= 0 && tx < size && ty < size && plan[ty * size + tx] == Growth.TREE) plan[ty * size + tx] = null;
                }
            }
        }
    }

    private void people(double angle) {
        Site centre = realm.raise(Realm.PLAYER, Structure.TOWN_CENTER, (int) homeX - 2, (int) homeY - 2);
        for (int i = 0; i < 4; i++) realm.add(Realm.PLAYER, Kind.VILLAGER, centre.x + .5 + i, centre.y + 5.5);
        realm.add(Realm.PLAYER, Kind.SCOUT, centre.x + 5.5, centre.y + 1.5);
        herd(homeX + Math.cos(angle + 3.4) * 9, homeY + Math.sin(angle + 3.4) * 9, Kind.DEER, 4);
        for (int i = 0; i < 6; i++) wild(Kind.DEER, 4, 16);
        for (int i = 0; i < 5; i++) wild(Kind.WOLF, 2, 24);
        int cx = (int) campX;
        int cy = (int) campY;
        realm.raise(Realm.WILD, Structure.TENT, cx - 4, cy - 3);
        realm.raise(Realm.WILD, Structure.TENT, cx + 2, cy - 3);
        realm.raise(Realm.WILD, Structure.TENT, cx - 1, cy + 2);
        herd(campX, campY, Kind.BANDIT, 6);
        herd(campX, campY - 1, Kind.BANDIT_ARCHER, 3);
    }

    private void wild(Kind kind, int count, double distance) {
        for (int attempt = 0; attempt < 60; attempt++) {
            double x = 5 + random.nextInt(size - 10);
            double y = 5 + random.nextInt(size - 10);
            if (Math.hypot(x - homeX, y - homeY) < distance || Math.hypot(x - campX, y - campY) < 10 || !realm.isOpen((int) x, (int) y)) continue;
            herd(x, y, kind, count);
            return;
        }
    }

    private void herd(double x, double y, Kind kind, int count) {
        for (int i = 0; i < count; i++) {
            int tile = realm.freeTile((int) x + random.nextInt(5) - 2, (int) y + random.nextInt(5) - 2);
            realm.add(Realm.WILD, kind, tile % size + .3 + random.nextDouble() * .4, tile / size + .3 + random.nextDouble() * .4);
        }
    }

    /** Smooth noise from 0 to 1. */
    private double noise(double x, double y) {
        int cx = (int) Math.floor(x);
        int cy = (int) Math.floor(y);
        double fx = x - cx;
        double fy = y - cy;
        double u = fx * fx * (3 - 2 * fx);
        double v = fy * fy * (3 - 2 * fy);
        double top = corner(cx, cy) * (1 - u) + corner(cx + 1, cy) * u;
        double bottom = corner(cx, cy + 1) * (1 - u) + corner(cx + 1, cy + 1) * u;
        return top * (1 - v) + bottom * v;
    }

    private double corner(int x, int y) {
        long h = noiseSeed + x * 0x9E3779B97F4A7C15L + y * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) / (double) (1L << 53);
    }
}
