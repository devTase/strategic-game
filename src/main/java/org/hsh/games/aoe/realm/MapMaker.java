package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Makes the land: a home for each player, a river with fords, lakes, forests, mines, animals and bandit camps. Each
 * home gets the same things at the same distance. A line without trees goes to each important place, so no forest can
 * close it.
 */
final class MapMaker {
    private static final double RIVER = 2.3;
    private static final double BANK = 3.7;
    /** The bay of the sea ends this far from the town center. The wall of a town still has room. */
    private static final double SHORE = 27;
    /** The sea between two bays is this much smaller, so an army has a way around it. */
    private static final double NARROW = .22;
    private static final double BEACH = 2.6;

    private final Realm realm;
    private final Random random;
    private final int size;
    private final Noise noise;
    private final Growth[] plan;
    /** The first one is the home of the person. */
    private final Places homes = new Places();
    private final Places camps = new Places();
    private final List<double[]> fords = new ArrayList<>();
    /** The area of this map, compared with the small one. */
    private final double area;

    MapMaker(Realm realm) {
        this.realm = realm;
        this.random = realm.random;
        this.size = realm.size;
        this.noise = new Noise(random.nextLong());
        this.plan = new Growth[size * size];
        this.area = (double) size * size / (Realm.SMALL * Realm.SMALL);
        if (size == Realm.WORLD) {
            World.homes(random).subList(0, realm.lords.size()).forEach(homes::add);
            return;
        }
        int corner = random.nextInt(4);
        int[] turns = {0, 2, 1, 3};
        for (int i = 0; i < realm.lords.size(); i++) homes.add(spot(corner + turns[i], .29 * size));
        if (size == Realm.SMALL) camps.add(spot(corner + 2, 17));
    }

    /** A place near one of the four corners, with a small random change. */
    private double[] spot(int number, double edge) {
        boolean isWest = (number & 3) == 0 || (number & 3) == 3;
        boolean isNorth = (number & 3) < 2;
        double x = edge + random.nextInt(5) - 2;
        double y = edge + random.nextInt(5) - 2;
        return new double[]{(int) (isWest ? x : size - x), (int) (isNorth ? y : size - y)};
    }

    void make() {
        if (size == Realm.WORLD) country();
        else {
            water();
            forests();
        }
        double angle = random.nextDouble() * Math.PI * 2;
        for (double[] home : homes.all) start(home, angle);
        far(Growth.GOLD, 6, 6);
        far(Growth.STONE, 4, 5);
        far(Growth.BERRIES, 6, 5);
        if (size > Realm.SMALL) for (int i = 0; i < area; i++) camp();
        for (double[] ford : fords) {
            for (double[] home : homes.all) clear(home[0], home[1], ford[0], ford[1]);
            double[] camp = camps.nearest(ford[0], ford[1]);
            clear(ford[0], ford[1], camp[0], camp[1]);
        }
        for (double[] home : homes.all) {
            open(home[0], home[1], 6);
            // Some single trees near the town center, for the first minutes.
            for (int i = 0; i < 7; i++) {
                double turn = angle + .7 + i * .9;
                int x = (int) (home[0] + Math.cos(turn) * (6.3 + random.nextDouble()));
                int y = (int) (home[1] + Math.sin(turn) * (6.3 + random.nextDouble()));
                if (plan[y * size + x] == null) plan[y * size + x] = Growth.TREE;
            }
        }
        for (double[] camp : camps.all) open(camp[0], camp[1], 6);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (plan[y * size + x] != null && realm.terrain(x, y).canBuild) realm.grow(plan[y * size + x], x, y);
            }
        }
        people(angle);
    }

    /** Food, wood, gold and stone near a home. */
    private void start(double[] home, double angle) {
        cluster(home, Growth.BERRIES, 6, angle, 7.5);
        cluster(home, Growth.GOLD, 6, angle + 1.4, 11);
        cluster(home, Growth.STONE, 4, angle + 2.7, 12);
        grove(home, angle + 4.0, 12);
        grove(home, angle + 5.2, 13);
    }

    private void camp() {
        for (int attempt = 0; attempt < 80; attempt++) {
            double x = 14 + random.nextInt(size - 28);
            double y = 14 + random.nextInt(size - 28);
            if (homes.gap(x, y) < 36 || camps.gap(x, y) < 34 || !isDry(x, y, 6)) continue;
            camps.add(new double[]{x, y});
            clear(homes.nearest(x, y)[0], homes.nearest(x, y)[1], x, y);
            return;
        }
    }

    /** The wild land between the towns of a world. */
    private void country() {
        Country country = new Country(noise);
        World.ground(realm, country, homes);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) if (homes.gap(x, y) > 10 && country.isForest(x, y, random)) plan[y * size + x] = Growth.TREE;
        }
    }

    /** One river through the middle, and lakes on a large map. */
    private void water() {
        double middle = size / 2.0;
        double turn = random.nextInt(4) * Math.PI / 2 + (random.nextDouble() - .5) * .6;
        double midX = middle;
        double midY = middle;
        boolean isSmall = size == Realm.SMALL;
        if (isSmall) {
            double[] home = homes.all.getFirst();
            double[] camp = camps.all.getFirst();
            midX = (home[0] + camp[0]) / 2;
            midY = (home[1] + camp[1]) / 2;
            turn = Math.atan2(camp[1] - home[1], camp[0] - home[0]);
        }
        double dx = Math.cos(turn);
        double dy = Math.sin(turn);
        int count = isSmall ? 3 : 7;
        double step = isSmall ? 20 : size / 7.0;
        double[] crossings = new double[count];
        double[] nearest = new double[count];
        for (int i = 0; i < count; i++) {
            crossings[i] = (i - count / 2) * step + random.nextInt(7) - 3;
            nearest[i] = 1e9;
            fords.add(new double[]{midX, midY});
        }
        double wide = isSmall ? RIVER : RIVER + .7;
        double bank = isSmall ? BANK : BANK + 1;
        double bend = isSmall ? 9 : 30;
        double calm = isSmall ? 17 : 42;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double across = (x + .5 - midX) * dx + (y + .5 - midY) * dy;
                double along = -(x + .5 - midX) * dy + (y + .5 - midY) * dx;
                double d = Math.abs(across + bend * (noise.at(along / calm + 50, 7.3) - .5) + 3 * (noise.at(along / 6 + 90, 3.1) - .5));
                int ford = -1;
                for (int i = 0; i < count; i++) {
                    if (Math.abs(along - crossings[i]) < 2.6) ford = i;
                    double off = d + Math.abs(along - crossings[i]);
                    if (off < nearest[i]) {
                        nearest[i] = off;
                        fords.set(i, new double[]{x + .5, y + .5});
                    }
                }
                Terrain ground = d < wide ? ford >= 0 ? Terrain.FORD : Terrain.WATER : d < bank ? Terrain.SAND
                        : noise.at(x / 11.0 + 200, y / 11.0) > .66 ? Terrain.DRY : Terrain.GRASS;
                if (!isSmall && d > bank + 5 && homes.gap(x, y) > 25) {
                    double lake = noise.at(x / 15.0 + 300, y / 15.0);
                    if (lake > .83) ground = Terrain.WATER;
                    else if (lake > .785) ground = Terrain.SAND;
                }
                if (!isSmall) {
                    double shore = shore(x + .5, y + .5);
                    if (shore < 0) ground = Terrain.SEA;
                    else if (shore < BEACH && ground != Terrain.WATER) ground = Terrain.SAND;
                }
                realm.land[y * size + x] = ground;
            }
        }
    }

    /** Distance to the sea in the middle of the map, below zero inside of it. The sea has one bay in the direction of each corner. */
    private double shore(double x, double y) {
        double middle = size / 2.0;
        double turn = Math.atan2(y - middle, x - middle);
        double bay = (.5 - .29) * size * Math.sqrt(2) - SHORE;
        double radius = bay * (1 - NARROW * Math.pow(Math.cos(2 * turn), 2));
        return Math.hypot(x - middle, y - middle) - radius - 9 * (noise.at(x / 13 + 600, y / 13) - .5) - 2 * (noise.at(x / 4 + 640, y / 4) - .5);
    }

    private void forests() {
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double thick = .72 * noise.at(x / 9.0, y / 9.0) + .28 * noise.at(x / 3.5 + 40, y / 3.5);
                boolean isEdge = x < 2 || y < 2 || x >= size - 2 || y >= size - 2;
                boolean isFree = homes.gap(x, y) > 10 && camps.gap(x, y) > 7;
                // On a large map some areas are open, and others are deep forest.
                double least = size == Realm.SMALL ? .585 : .7 - .2 * noise.at(x / 31.0 + 500, y / 31.0);
                if (isFree && (thick > least || isEdge && random.nextInt(3) > 0 || random.nextInt(90) == 0)) plan[y * size + x] = Growth.TREE;
            }
        }
    }

    /** A forest near the home, with a way to it. */
    private void grove(double[] home, double angle, double distance) {
        double cx = home[0] + Math.cos(angle) * distance;
        double cy = home[1] + Math.sin(angle) * distance;
        for (int y = Math.max(0, (int) cy - 6); y < Math.min(size, cy + 6); y++) {
            for (int x = Math.max(0, (int) cx - 6); x < Math.min(size, cx + 6); x++) {
                if (Math.hypot(x + .5 - cx, y + .5 - cy) < 2.6 + 2.2 * noise.at(x / 2.5 + 9, y / 2.5)) plan[y * size + x] = Growth.TREE;
            }
        }
        clear(home[0], home[1], cx - Math.cos(angle) * 4.5, cy - Math.sin(angle) * 4.5);
    }

    private void cluster(double[] home, Growth growth, int count, double angle, double distance) {
        place(growth, count, home[0] + Math.cos(angle) * distance, home[1] + Math.sin(angle) * distance);
    }

    private void far(Growth growth, int count, int clusters) {
        for (int i = 0; i < clusters * (1 + .6 * (area - 1)); i++) {
            for (int attempt = 0; attempt < 40; attempt++) {
                double x = 7 + random.nextInt(size - 14);
                double y = 7 + random.nextInt(size - 14);
                if (homes.gap(x, y) < 19 || camps.gap(x, y) < 9) continue;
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
        double[] home = homes.nearest(cx, cy);
        clear(home[0], home[1], cx, cy);
    }

    private void open(double cx, double cy, double radius) {
        for (int y = Math.max(0, (int) (cy - radius - 1)); y < Math.min(size, cy + radius + 1); y++) {
            for (int x = Math.max(0, (int) (cx - radius - 1)); x < Math.min(size, cx + radius + 1); x++) {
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
        for (int owner = 0; owner < homes.all.size(); owner++) {
            double[] home = homes.all.get(owner);
            Site centre = realm.raise(owner, Structure.TOWN_CENTER, (int) home[0] - 2, (int) home[1] - 2);
            for (int i = 0; i < 4; i++) realm.add(owner, Kind.VILLAGER, centre.x + .5 + i, centre.y + 5.5);
            realm.add(owner, Kind.SCOUT, centre.x + 5.5, centre.y + 1.5);
            herd(home[0] + Math.cos(angle + 3.4) * 9, home[1] + Math.sin(angle + 3.4) * 9, Kind.DEER, 4);
            realm.fortune.hide(home[0] + Math.cos(angle + 2) * 16, home[1] + Math.sin(angle + 2) * 16);
        }
        double more = 1 + .5 * (area - 1);
        for (int i = 0; i < 6 * more; i++) wild(Kind.DEER, 4, 16);
        for (int i = 0; i < 5 * more; i++) wild(Kind.WOLF, 2, 24);
        for (double[] camp : camps.all) {
            int cx = (int) camp[0];
            int cy = (int) camp[1];
            realm.raise(Realm.WILD, Structure.TENT, cx - 4, cy - 3);
            realm.raise(Realm.WILD, Structure.TENT, cx + 2, cy - 3);
            realm.raise(Realm.WILD, Structure.TENT, cx - 1, cy + 2);
            herd(cx, cy, Kind.BANDIT, 6);
            herd(cx, cy - 1, Kind.BANDIT_ARCHER, 3);
            realm.fortune.hide(cx, cy);
        }
    }

    private void wild(Kind kind, int count, double distance) {
        for (int attempt = 0; attempt < 60; attempt++) {
            double x = 5 + random.nextInt(size - 10);
            double y = 5 + random.nextInt(size - 10);
            if (homes.gap(x, y) < distance || camps.gap(x, y) < 10 || !realm.isOpen((int) x, (int) y)) continue;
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
}
