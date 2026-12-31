package org.hsh.games.aoe.realm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The land with 100 towns. All of them live and fight all the time. The player hears only about the towns near the own
 * one, and what appears for the player appears in this area too: nobody walks through the whole world for a dungeon.
 */
final class World {
    /** Towns on each side of the world, and tiles between two of them. */
    private static final int ROWS = 10;
    private static final int PITCH = Realm.WORLD / ROWS;
    /** A town is not farther than this from the middle of its part of the world. */
    private static final int JITTER = 20;
    /** No river and no sea is nearer to a home. The wall of a town has room there. */
    private static final double DRY = 23;
    /** Dungeons and bosses for the player are not farther away than this. */
    static final int AROUND = 130;
    /** Two towns with a smaller distance hear about each other. */
    private static final double NEWS = 185;
    /** Towns that are nearer to the player have the level of the game. The others are different. */
    private static final int NEIGHBOURS = 8;
    private static final int CHEST_AREA = 1920;

    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    /** What a new track prefers: many tiles of open land before one tile of forest or water. */
    private static final double WOOD = 4;
    private static final double WET = 9;
    private static final double SHUT = 1e9;
    /** The way to each of so many neighbours is not longer than the straight one, times this. */
    private static final int FRIENDS = 3;
    private static final double DETOUR = 1.7;
    private static final int FAR = 260;
    /** Places that are looked at around a town, and their distance to its center. */
    private static final int SIDES = 16;
    private static final double OUTSIDE = 30;

    private World() {
    }

    /** The first one is for the player, beside the middle with its black tower. The others come by their distance to it. */
    static List<double[]> homes(Random random) {
        int own = (4 + random.nextInt(2)) * ROWS + 4 + random.nextInt(2);
        List<double[]> homes = new ArrayList<>();
        for (int i = 0; i < ROWS * ROWS; i++) {
            double x = (i % ROWS + .5) * PITCH + random.nextInt(2 * JITTER + 1) - JITTER;
            int row = i / ROWS;
            double y = (row + .5) * PITCH + random.nextInt(2 * JITTER + 1) - JITTER;
            homes.add(new double[]{(int) x, (int) y});
        }
        double[] first = homes.get(own);
        homes.sort(Comparator.comparingDouble(h -> Math.hypot(h[0] - first[0], h[1] - first[1])));
        return homes;
    }

    static Level level(int rival, Level level, Random random) {
        return rival <= NEIGHBOURS ? level : Level.values()[random.nextInt(Level.values().length)];
    }

    /** The ground without a town is wild. Around a home it is dry. */
    static void ground(Realm realm, Country country, Places homes) {
        for (int y = 0; y < realm.size; y++) {
            for (int x = 0; x < realm.size; x++) {
                boolean isHome = homes.gap(x + .5, y + .5) < DRY + country.ragged(x, y) || Math.hypot(x - realm.size / 2.0, y - realm.size / 2.0) < Hollow.DRY + country.ragged(x, y);
                realm.land[y * realm.size + x] = isHome ? country.meadow(x, y) : country.ground(x, y, realm.size);
            }
        }
    }

    /** Each town has a way by land to its neighbours. Where it is missing or long, a track goes through the forest and over the water. */
    static void join(Realm realm) {
        Map<Integer, Integer> doors = new LinkedHashMap<>();
        for (Lord lord : realm.lords) {
            Site home = realm.centre(lord.id);
            doors.put(lord.id, realm.freeTile(home.x - 1, home.y + home.structure.size + 1));
        }
        for (int door : doors.values()) {
            int[] steps = steps(realm, door);
            doors.values().stream().filter(d -> d != door).sorted(Comparator.comparingInt(d -> gap(realm, door, d))).limit(FRIENDS)
                    .filter(d -> steps[d] == 0 || steps[d] > DETOUR * gap(realm, door, d)).forEach(d -> carve(realm, door, d));
        }
        connect(realm, List.copyOf(doors.values()));
    }

    /** These towns get a way to a place. A town behind a closed wall is near enough if there is a way to the land around it. */
    static void reach(Realm realm, int place, List<Site> homes) {
        for (Site home : homes) {
            int[] steps = steps(realm, place);
            List<Integer> doors = realm.ticks() == 0 ? List.of(realm.freeTile(home.x - 1, home.y + home.structure.size + 1)) : around(realm, home);
            if (doors.isEmpty() || doors.stream().anyMatch(d -> steps[d] != 0 && steps[d] <= DETOUR * gap(realm, place, d))) continue;
            carve(realm, place, doors.stream().min(Comparator.comparingInt(d -> gap(realm, place, d))).orElseThrow());
        }
    }

    /** Open land outside the wall of a town. */
    private static List<Integer> around(Realm realm, Site home) {
        List<Integer> tiles = new ArrayList<>();
        for (int i = 0; i < SIDES; i++) {
            int x = (int) (home.centreX() + Math.cos(2 * Math.PI * i / SIDES) * OUTSIDE);
            int y = (int) (home.centreY() + Math.sin(2 * Math.PI * i / SIDES) * OUTSIDE);
            if (realm.isOpen(x, y)) tiles.add(y * realm.size + x);
        }
        return tiles;
    }

    /** A group of towns can still be alone. Then its first one gets a track to the nearest town before it. */
    private static void connect(Realm realm, List<Integer> doors) {
        int[] steps = steps(realm, doors.getFirst(), Integer.MAX_VALUE);
        for (int i = 1; i < doors.size(); i++) {
            int door = doors.get(i);
            if (steps[door] != 0) continue;
            carve(realm, door, doors.subList(0, i).stream().min(Comparator.comparingInt(d -> gap(realm, door, d))).orElseThrow());
            steps = steps(realm, doors.getFirst(), Integer.MAX_VALUE);
        }
    }

    private static int gap(Realm realm, int one, int two) {
        return Math.abs(one % realm.size - two % realm.size) + Math.abs(one / realm.size - two / realm.size);
    }

    private static int[] steps(Realm realm, int start) {
        return steps(realm, start, FAR);
    }

    /** The number of steps to each tile, or 0 if it is farther away than the limit. */
    private static int[] steps(Realm realm, int start, int limit) {
        int[] steps = new int[realm.land.length];
        Deque<Integer> open = new ArrayDeque<>(List.of(start));
        steps[start] = 1;
        while (!open.isEmpty()) {
            int tile = open.poll();
            if (steps[tile] > limit) break;
            for (int[] step : STEPS) {
                int x = tile % realm.size + step[0];
                int y = tile / realm.size + step[1];
                if (!realm.isOpen(x, y) || steps[y * realm.size + x] != 0) continue;
                steps[y * realm.size + x] = steps[tile] + 1;
                open.add(y * realm.size + x);
            }
        }
        return steps;
    }

    /** The way with the fewest trees and the least water on it. */
    private static void carve(Realm realm, int start, int end) {
        Queue open = new Queue();
        Map<Integer, Double> cost = new HashMap<>(Map.of(start, 0.0));
        Map<Integer, Integer> from = new HashMap<>();
        open.add(start, 0);
        while (!open.isEmpty()) {
            int tile = open.poll();
            if (tile == end) break;
            for (int[] step : STEPS) {
                int next = tile + step[1] * realm.size + step[0];
                double sum = cost.get(tile) + toll(realm, tile % realm.size + step[0], tile / realm.size + step[1]);
                if (sum >= cost.getOrDefault(next, SHUT)) continue;
                cost.put(next, sum);
                from.put(next, tile);
                open.add(next, sum + gap(realm, next, end));
            }
        }
        clear(realm, from, end);
    }

    private static void clear(Realm realm, Map<Integer, Integer> from, int end) {
        for (Integer tile = end; tile != null; tile = from.get(tile)) clear(realm, tile % realm.size, tile / realm.size);
    }

    private static double toll(Realm realm, int x, int y) {
        if (!realm.isInside(x, y) || realm.siteAt(x, y) != null && !realm.isOpen(x, y)) return SHUT;
        Node node = realm.nodeAt(x, y);
        if (node != null && node.growth.blocks && node.growth != Growth.TREE) return SHUT;
        if (realm.terrain(x, y).isWet()) return WET;
        return node != null && node.growth.blocks ? WOOD : 1;
    }

    /** Two tiles wide, so a group can use it. */
    private static void clear(Realm realm, int x, int y) {
        for (int tx = x; tx <= Math.min(x + 1, realm.size - 1); tx++) {
            Terrain terrain = realm.terrain(tx, y);
            if (terrain.isWet()) realm.land[y * realm.size + tx] = terrain == Terrain.SEA ? Terrain.SAND : Terrain.FORD;
            Node node = realm.nodeAt(tx, y);
            if (node != null && node.growth == Growth.TREE) realm.remove(node);
        }
    }

    /** A random tile for something that the player must find: everywhere on a normal map, and near the town in the world. */
    static int[] spot(Realm realm, Random random) {
        int x = 4 + random.nextInt(realm.size - 8);
        int y = 4 + random.nextInt(realm.size - 8);
        Site home = realm.isWorld() ? realm.centre(Realm.PLAYER) : null;
        if (home == null) return new int[]{x, y};
        return new int[]{near(home.x, x, realm), near(home.y, y, realm)};
    }

    private static int near(int home, int place, Realm realm) {
        int first = Math.clamp((long) home - AROUND, 4, realm.size - 4 - 2 * AROUND);
        return first + (place - 4) * 2 * AROUND / (realm.size - 8);
    }

    static int chests(Realm realm, int perSide) {
        return realm.isWorld() ? realm.size * realm.size / CHEST_AREA : realm.size / perSide;
    }

    /** True if the first town hears what happens to the second one. */
    static boolean hears(Realm realm, int one, int two) {
        if (!realm.isWorld() || one == two || realm.bond(one, two).pact != Pact.WAR) return true;
        Site home = realm.centre(one);
        Site other = realm.centre(two);
        // The buildings of a town that fell still burn for a moment.
        if (other == null) other = realm.census.sites(two).stream().findFirst().orElse(null);
        return home != null && other != null && Math.hypot((double) home.x - other.x, (double) home.y - other.y) < NEWS;
    }

    /** Towns for the windows of the page: the near ones, and the ones that a town met or made peace with. */
    static boolean knows(Realm realm, Lord lord, Lord other) {
        if (lord == other || hears(realm, lord.id, other.id)) return true;
        return realm.census.sites(other.id).stream().anyMatch(s -> s.structure == Structure.TOWN_CENTER && realm.knows(lord, s));
    }
}
