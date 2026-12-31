package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Finds the place for the abandoned village with the black tower, as near to the middle of the map as the towns permit, and builds it. */
final class Hollow {
    /** The village goes so far from its tower. Nobody builds there. */
    static final int RADIUS = 14;
    /** No home of a town is nearer to the tower, so nobody comes to the demons by accident. */
    static final double HEART = 58;
    /** The ground around the tower of a new world is dry. */
    static final double DRY = 18;
    /** Free land between the village and the last building of somebody. */
    private static final int EDGE = 5;
    /** Steps from the middle of the map to the place, as a part of its side. On a normal map the sea is in the middle, so most of them have no room. */
    private static final double FAR = .2;
    private static final int STEP = 3;
    /** So many towns get a way to the tower. */
    private static final int WAYS = 5;
    /** The player knows the land around it from the start, so the top of the tower is not in the dark. */
    private static final int SHOWN = 20;
    private static final int RUINS = 13;
    private static final double RUINS_NEAR = 7.5;

    private final Realm realm;
    private final Random luck;

    private Hollow(Realm realm, Random luck) {
        this.realm = realm;
        this.luck = luck;
    }

    /** Null if there is no room. */
    static void settle(Realm realm, long seed) {
        Hollow hollow = new Hollow(realm, new Random(seed * 53 + 23));
        int[] place = hollow.place();
        if (place != null) hollow.build(place[0], place[1]);
    }

    /** The village and its people go away, before a town of a different map comes to this one. */
    static void leave(Realm realm) {
        if (realm.throne == null) return;
        realm.throne = null;
        for (Site site : List.copyOf(realm.census.sites(Realm.WILD))) if (site.structure == Structure.BLACK_TOWER || site.structure == Structure.RUIN) realm.remove(site);
        for (Unit unit : List.copyOf(realm.census.units(Realm.WILD))) if (unit.kind.isDemon()) realm.units.remove(unit.id);
    }

    // --- The place

    /** Looks around the middle, one ring after the other. */
    private int[] place() {
        if (realm.lords.size() < 2) return null;
        int middle = realm.size / 2;
        List<Site> homes = homes(middle, middle);
        for (int ring = 0; ring * STEP <= realm.size * FAR; ring++) {
            int count = Math.max(1, ring * 6);
            for (int i = 0; i < count; i++) {
                double turn = 2 * Math.PI * i / count;
                int x = middle + (int) Math.round(Math.cos(turn) * ring * STEP);
                int y = middle + (int) Math.round(Math.sin(turn) * ring * STEP);
                if (isFree(x, y, homes)) return new int[]{x, y};
            }
        }
        return null;
    }

    private List<Site> homes(double x, double y) {
        return realm.sites.values().stream().filter(s -> s.owner >= 0 && s.structure == Structure.TOWN_CENTER).sorted(Comparator.comparingDouble(s -> gap(s, x, y))).toList();
    }

    private static double gap(Site site, double x, double y) {
        return Math.hypot(site.centreX() - x, site.centreY() - y);
    }

    private boolean isFree(int x, int y, List<Site> homes) {
        int all = RADIUS + EDGE;
        if (x < all || y < all || x >= realm.size - all || y >= realm.size - all) return false;
        if (homes.stream().anyMatch(s -> gap(s, x, y) < HEART) || !isDry(x, y)) return false;
        if (realm.sites.values().stream().anyMatch(s -> gap(s, x, y) < all + s.structure.size)) return false;
        if (realm.census.near(x, y, all).stream().anyMatch(u -> u.owner >= 0)) return false;
        for (Lord lord : realm.lords) if (lord.hunt != null && Math.hypot((double) lord.hunt.x - x, (double) lord.hunt.y - y) < all) return false;
        return true;
    }

    /** No water, no dungeon and no entrance is in the village. */
    private boolean isDry(int x, int y) {
        for (int ty = y - RADIUS; ty <= y + RADIUS; ty++) {
            for (int tx = x - RADIUS; tx <= x + RADIUS; tx++) {
                if (!isInside(tx - x, ty - y)) continue;
                Node node = realm.nodeAt(tx, ty);
                if (!realm.terrain(tx, ty).canBuild || node != null && Den.of(node.growth) != null) return false;
            }
        }
        return true;
    }

    private static boolean isInside(int dx, int dy) {
        return Math.hypot(dx, dy) <= RADIUS + Math.sin(dx * .7) + Math.sin(dy * .9 + 1);
    }

    // --- The village

    private void build(int x, int y) {
        for (int ty = y - RADIUS - 2; ty <= y + RADIUS + 2; ty++) {
            for (int tx = x - RADIUS - 2; tx <= x + RADIUS + 2; tx++) {
                Node node = realm.nodeAt(tx, ty);
                if (node != null && isInside(tx - x, ty - y)) realm.remove(node);
            }
        }
        int half = Structure.BLACK_TOWER.size / 2;
        Site tower = realm.raise(Realm.WILD, Structure.BLACK_TOWER, x - half, y - half);
        for (Unit unit : realm.census.near(x, y, RADIUS)) realm.units.remove(unit.id);
        ruins(x, y);
        realm.throne = new Throne(tower.id, x, y, realm.lords.size(), luck);
        realm.throne.raidAt = realm.ticks() + Raids.FIRST;
        World.reach(realm, realm.freeTile(x, y + half + 1), homes(x, y).stream().limit(WAYS).toList());
        realm.thrones.fill();
        for (Lord lord : realm.lords) lord.seen.add(tower.id);
        for (Site site : realm.census.sites(Realm.WILD)) if (site.structure == Structure.RUIN) realm.lords.getFirst().seen.add(site.id);
        realm.lookout.explore(realm.lords.getFirst(), (int) x, (int) y, SHOWN);
    }

    /** Houses without a roof around the tower, with wide ways between them. The way to the door stays free. */
    private void ruins(int x, int y) {
        for (int i = 0; i < RUINS; i++) {
            double turn = Math.PI * (.5 + 2 * (i + .5) / RUINS) + (luck.nextDouble() - .5) * .16;
            double far = RUINS_NEAR + (i % 2) * 2.6 + luck.nextDouble() * 1.6;
            int rx = (int) Math.round(x + Math.cos(turn) * far) - 1;
            int ry = (int) Math.round(y + Math.sin(turn) * far) - 1;
            if (isOpen(rx, ry)) realm.raise(Realm.WILD, Structure.RUIN, rx, ry);
        }
    }

    /** The ruin gets a free tile on each side, so nobody is closed in. */
    private boolean isOpen(int x, int y) {
        List<int[]> tiles = new ArrayList<>();
        for (int ty = y - 1; ty <= y + 2; ty++) for (int tx = x - 1; tx <= x + 2; tx++) tiles.add(new int[]{tx, ty});
        return tiles.stream().allMatch(t -> realm.siteAt(t[0], t[1]) == null);
    }
}
