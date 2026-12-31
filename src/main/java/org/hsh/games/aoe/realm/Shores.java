package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Finds the place at a coast where people go into a ship or out of it. */
final class Shores {
    /** A tile of the land, and a tile of the water beside it. */
    record Pier(int shore, int berth) {
    }

    /** A coast with fewer open tiles is only good if there is no better one. */
    private static final int ROOM = 60;
    private static final int ROOM_RADIUS = 9;
    /** A coast is not farther from a place than this. */
    private static final int COAST = 90;
    /** After so many waters that the ship cannot reach, nobody looks for more. */
    private static final int TRIES = 5;
    /** The tiles of a small lake, and how far it goes from the coast. */
    private static final int LAKE = 1500;
    private static final int LAKE_RADIUS = 120;

    private final Realm realm;
    private final Unit ship;
    /** The tiles of the other ships of this town. Two of them cannot be at the same place. */
    private final List<Integer> others = new ArrayList<>();
    /** The parts of the land that are too small. */
    private final Set<Integer> narrow = new HashSet<>();
    /** The lakes without a way for the ship. */
    private final Set<Integer> lakes = new HashSet<>();
    private int closedLakes;
    private Pier small;

    Shores(Realm realm, Unit ship) {
        this.realm = realm;
        this.ship = ship;
        for (Unit other : realm.census.units(ship.owner)) if (other != ship && other.kind.isShip()) others.add(goal(other));
    }

    private int goal(Unit other) {
        return other.way == null || other.way.length == 0 ? other.tileY() * realm.size + other.tileX() : other.way[other.way.length - 1];
    }

    private boolean isTaken(int berth) {
        return others.stream().anyMatch(o -> Math.max(Math.abs(o % realm.size - berth % realm.size), Math.abs(o / realm.size - berth / realm.size)) <= 1);
    }

    boolean isLand(int x, int y) {
        return realm.isOpen(x, y, ship.owner);
    }

    // --- From the ship

    /** The coast with the shortest way for the ship that is also good for the caller, or null. */
    Pier near(int radius, Predicate<Pier> isGood) {
        Flood sea = new Flood(realm.size, ship.tileY() * realm.size + ship.tileX(), radius, realm::isWater);
        for (int berth = sea.next(); berth >= 0; berth = sea.next()) {
            if (isTaken(berth)) continue;
            for (int[] side : Flood.SIDES) {
                int x = berth % realm.size + side[0];
                int y = berth / realm.size + side[1];
                if (!isLand(x, y)) continue;
                Pier pier = new Pier(y * realm.size + x, berth);
                if (isGood.test(pier)) return pier;
            }
        }
        return null;
    }

    /** The nearest coast with room for many people. */
    Pier nearest() {
        Pier pier = near(COAST, this::isWide);
        return pier != null ? pier : small;
    }

    // --- From the land

    /** The coast that is nearest to this place, through forests and walls, or null. */
    Pier beside(int x, int y) {
        Pier pier = from(y * realm.size + x, (tx, ty) -> realm.isInside(tx, ty) && !realm.isWater(tx, ty), this::isWide);
        return pier != null ? pier : small;
    }

    /** The coast with the shortest way for somebody who walks from this tile, or null. */
    Pier walk(int tile) {
        return from(tile, this::isLand, p -> true);
    }

    private Pier from(int start, Flood.Ground ground, Predicate<Pier> isGood) {
        Flood land = new Flood(realm.size, start, COAST, ground);
        for (int shore = land.next(); shore >= 0 && closedLakes < TRIES; shore = land.next()) {
            if (!isLand(shore % realm.size, shore / realm.size)) continue;
            int berth = water(shore);
            if (berth < 0 || narrow.contains(shore)) continue;
            Pier pier = new Pier(shore, berth);
            if (hasSea(berth) && isGood.test(pier)) return pier;
        }
        return null;
    }

    /** The water beside this tile, or -1. */
    private int water(int shore) {
        for (int[] side : Flood.SIDES) {
            int x = shore % realm.size + side[0];
            int y = shore / realm.size + side[1];
            int berth = y * realm.size + x;
            if (realm.isWater(x, y) && !lakes.contains(berth) && !isTaken(berth)) return berth;
        }
        return -1;
    }

    /** True if the ship can come here. If not, all of this lake is out of the question. */
    private boolean hasSea(int berth) {
        if (way(berth) != null) return true;
        closedLakes++;
        Flood lake = new Flood(realm.size, berth, LAKE_RADIUS, realm::isWater).atLeast(LAKE);
        for (int i = 0; i < lake.count(); i++) lakes.add(lake.tile(i));
        return false;
    }

    /** The way of the ship to a tile, or null. */
    int[] way(int berth) {
        int x = berth % realm.size;
        int y = berth / realm.size;
        return realm.paths.find(ship.x, ship.y, new Paths.Goal(x, y, x, y, 0), null, false, ship.owner, false, true);
    }

    private boolean isWide(Pier pier) {
        if (narrow.contains(pier.shore)) return false;
        Flood land = new Flood(realm.size, pier.shore, ROOM_RADIUS, this::isLand).atLeast(ROOM);
        if (land.count() >= ROOM) return true;
        for (int i = 0; i < land.count(); i++) narrow.add(land.tile(i));
        if (small == null) small = pier;
        return false;
    }
}
