package org.hsh.games.aoe.realm;

import java.util.Random;

/** The deep water of the map: its fish, its coast and its pirates. */
final class Sea {
    /** Ticks between two new shoals. */
    private static final int SHOAL_TICKS = 200;
    /** One shoal for this many tiles of the sea. */
    private static final int TILES = 85;
    private static final int TRIES = 30;
    /** A dock needs this many tiles of deep water, on its ground or beside it. */
    private static final int DEEP = 5;
    private static final int PIRATE_TICKS = 1100;
    private static final int FIRST_PIRATE = 9000;
    /** One pirate ship for this many tiles of the sea, up to a limit. */
    private static final int PIRATE_TILES = 1600;
    private static final int MOST_PIRATES = 6;
    /** Pirates do not appear nearer to people than this. */
    private static final double PIRATE_GAP = 16;
    private static final double DOCK_RANGE = 6;

    private final Realm realm;
    private final int[] tiles;

    Sea(Realm realm) {
        this.realm = realm;
        int count = 0;
        for (Terrain terrain : realm.land) if (terrain == Terrain.SEA) count++;
        tiles = new int[count];
        for (int tile = realm.land.length - 1; tile >= 0; tile--) if (realm.land[tile] == Terrain.SEA) tiles[--count] = tile;
    }

    int size() {
        return tiles.length;
    }

    /** One time each second. */
    void advance() {
        if (tiles.length == 0) return;
        if (realm.ticks() % SHOAL_TICKS == 0) stock(1);
        if (realm.ticks() >= FIRST_PIRATE && realm.ticks() % PIRATE_TICKS == 0) sail();
    }

    /** New shoals, until the sea has enough of them. */
    void stock(int count) {
        long left = (long) tiles.length / TILES - realm.census.nodes(Growth.FISH).size();
        for (int i = 0; i < Math.min(left, count); i++) {
            int tile = place();
            if (tile >= 0) realm.grow(Growth.FISH, tile % realm.size, tile / realm.size);
        }
    }

    /** Deep water with deep water around it, or -1. */
    private int place() {
        Random random = realm.wildLuck;
        for (int i = 0; i < TRIES; i++) {
            int tile = tiles[random.nextInt(tiles.length)];
            int x = tile % realm.size;
            int y = tile / realm.size;
            if (realm.nodeAt(x, y) == null && isDeep(x - 1, y) && isDeep(x + 1, y) && isDeep(x, y - 1) && isDeep(x, y + 1)) return tile;
        }
        return -1;
    }

    private boolean isDeep(int x, int y) {
        return realm.isWater(x, y) && realm.terrain(x, y) == Terrain.SEA;
    }

    /** A pirate ship appears far from everybody, when somebody has ships. */
    private void sail() {
        if (realm.units.values().stream().noneMatch(u -> u.owner >= 0 && u.kind.isShip())) return;
        long pirates = realm.units.values().stream().filter(u -> u.kind == Kind.PIRATE).count();
        if (pirates >= Math.min(MOST_PIRATES, tiles.length / PIRATE_TILES)) return;
        int tile = place();
        if (tile < 0) return;
        double x = tile % realm.size + .5;
        double y = tile / realm.size + .5;
        boolean isNear = realm.units.values().stream().anyMatch(u -> u.owner >= 0 && Math.hypot(u.x - x, u.y - y) < PIRATE_GAP);
        if (!isNear) realm.add(Realm.WILD, Kind.PIRATE, x, y).isRoaming = true;
    }

    /** Null if a dock can stand here, or the reason why not. It stands on water and sand, beside deep water and open land. */
    String noDock(int x, int y) {
        int size = Structure.DOCK.size;
        int deep = 0;
        boolean isAtLand = false;
        for (int ty = y - 1; ty <= y + size; ty++) {
            for (int tx = x - 1; tx <= x + size; tx++) {
                boolean isGround = tx >= x && ty >= y && tx < x + size && ty < y + size;
                if (!realm.isInside(tx, ty)) return "That is outside the map.";
                Terrain terrain = realm.terrain(tx, ty);
                if (isGround && !terrain.isWet() && terrain != Terrain.SAND) return "A dock stands at the coast of a sea.";
                if (terrain == Terrain.SEA) deep++;
                boolean isCorner = (tx < x || tx >= x + size) && (ty < y || ty >= y + size);
                if (!isGround && !isCorner && realm.isOpen(tx, ty)) isAtLand = true;
            }
        }
        return deep >= DEEP && isAtLand && hasExit(x, y, size) ? null : "A dock stands at the coast of a sea.";
    }

    /** New ships need water beside the dock. */
    private boolean hasExit(int x, int y, int size) {
        for (int i = 0; i < size; i++) if (isDeep(x - 1, y + i) || isDeep(x + size, y + i) || isDeep(x + i, y - 1) || isDeep(x + i, y + size)) return true;
        return false;
    }

    /** The nearest known shoal, or null. */
    Node shoal(Lord lord, double x, double y, int range) {
        Node best = null;
        double least = range;
        for (int ty = (int) y - range; ty <= y + range; ty++) {
            for (int tx = (int) x - range; tx <= x + range; tx++) {
                Node node = realm.nodeAt(tx, ty);
                double gap = Math.hypot(tx + .5 - x, ty + .5 - y);
                if (node == null || node.growth != Growth.FISH || gap >= least || !lord.known.has(tx, ty)) continue;
                least = gap;
                best = node;
            }
        }
        return best;
    }

    /** Ships near an own dock get healthy again. */
    void repair(Site dock) {
        for (Unit unit : realm.census.units(dock.owner)) {
            if (unit.kind.isShip() && unit.hp < unit.maxHp() && Realm.gap(unit, dock.x, dock.y, dock.structure.size) <= DOCK_RANGE) unit.hp = Math.min(unit.maxHp(), unit.hp + Realm.HEAL);
        }
    }
}
