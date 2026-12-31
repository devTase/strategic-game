package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Completes the town of the player at once: the last age, all crafts, each building one time, walls with gates and
 * towers, and the best level for everything. Only {@link Admin} uses it.
 */
final class Fortress {
    /** The new buildings stand in this distance from the town center, and these at the coast can be farther away. */
    private static final int NEAR = 26;
    private static final int COAST = 60;
    /** The largest wall, and the free ground between it and the buildings. */
    private static final int WIDEST = 40;
    private static final int GAP = 3;
    private static final int BALLISTAS = 4;
    private static final int BEST_CRAFT = 3;

    private final Realm realm;
    private final Lord lord;
    private final Site centre;

    Fortress(Realm realm, Lord lord, Site centre) {
        this.realm = realm;
        this.lord = lord;
        this.centre = centre;
    }

    void complete() {
        learn();
        List.copyOf(own()).stream().filter(s -> !s.isReady).forEach(Site::finish);
        realm.lookout.explore(lord, (int) centre.centreX(), (int) centre.centreY(), WIDEST + GAP);
        Arrays.stream(Structure.values()).filter(this::isMissing).sorted(Comparator.comparingInt(s -> -s.size)).forEach(this::build);
        raise();
        while (realm.upgrades.homes(lord) < lord.age.people + Upgrades.MOST / Upgrades.LEVELS_FOR_PERSON && build(Structure.HOUSE)) raise();
        for (long i = count(Structure.BALLISTA); i < BALLISTAS; i++) build(Structure.BALLISTA);
        if (!isClosed()) wall();
        raise();
        own().forEach(this::guard);
    }

    private List<Site> own() {
        return realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id).toList();
    }

    private long count(Structure structure) {
        return own().stream().filter(s -> s.structure == structure).count();
    }

    private void learn() {
        // An age that is still in the queue would take the town back to it.
        for (Site site : own()) {
            if (site.queue.removeIf(i -> i.kind() == null)) site.progress = 0;
        }
        lord.age = Age.values()[Age.values().length - 1];
        lord.ageAt = realm.ticks();
        Arrays.fill(lord.crafts, BEST_CRAFT);
        realm.upgrades.advance(lord);
    }

    private void raise() {
        for (Site site : own()) {
            if (site.structure.perk() != null) site.level = Upgrades.MOST;
            site.levelAt = 0;
            site.improve(lord.age);
            site.hp = site.most;
        }
    }

    // --- The buildings

    private boolean isMissing(Structure structure) {
        Folk folk = Folk.of(structure);
        return structure.age != null && !structure.isBarrier() && structure != Structure.SPIKES && (folk == null || folk == lord.folk) && count(structure) == 0;
    }

    /** At the good place that is nearest to the town center. False if there is none. */
    private boolean build(Structure structure) {
        boolean isAtSea = structure == Structure.DOCK || structure == Structure.LIGHTHOUSE;
        int middle = centre.structure.size / 2 - structure.size / 2;
        for (int radius = 0; radius <= (isAtSea ? COAST : NEAR); radius++) {
            int[] place = place(structure, centre.x + middle, centre.y + middle, radius);
            if (place == null) continue;
            put(structure, place[0], place[1]);
            return true;
        }
        return false;
    }

    private int[] place(Structure structure, int x, int y, int radius) {
        for (int ty = y - radius; ty <= y + radius; ty++) {
            // Only the edge of the square: the places in it were not good.
            int step = Math.abs(ty - y) == radius ? 1 : Math.max(1, 2 * radius);
            for (int tx = x - radius; tx <= x + radius; tx += step) if (isGood(structure, tx, ty)) return new int[]{tx, ty};
        }
        return null;
    }

    /** Free ground with a street around it, so no building closes a way. */
    private boolean isGood(Structure structure, int x, int y) {
        if (Works.obstacle(realm, lord, structure, x, y) != null) return false;
        for (int ty = y - 1; ty <= y + structure.size; ty++) {
            for (int tx = x - 1; tx <= x + structure.size; tx++) if (realm.isInside(tx, ty) && realm.siteAt(tx, ty) != null) return false;
        }
        return true;
    }

    private void put(Structure structure, int x, int y) {
        Site wall = realm.siteAt(x, y);
        if (wall != null) realm.remove(wall);
        Site site = realm.raise(lord.id, structure, x, y);
        if (structure != Structure.FARM) realm.clear(site);
    }

    // --- The wall

    /** True if walls, water and trees already close the town and all its new buildings. */
    private boolean isClosed() {
        int door = realm.doorTo(centre, centre.centreX(), centre.centreY());
        Flood land = new Flood(realm.size, door, WIDEST, realm::isOpen).atLeast(Integer.MAX_VALUE);
        for (int i = 0; i < land.count(); i++) if (far(land.tile(i) % realm.size, land.tile(i) / realm.size, door) == WIDEST) return false;
        return inTown().allMatch(s -> land.has(realm.doorTo(s, centre.centreX(), centre.centreY())));
    }

    private int far(int x, int y, int from) {
        return Math.max(Math.abs(x - from % realm.size), Math.abs(y - from / realm.size));
    }

    private Stream<Site> inTown() {
        return own().stream().filter(s -> !s.structure.isBarrier() && !s.structure.fitsInWall() && s.structure != Structure.DOCK && s.structure != Structure.LIGHTHOUSE)
                .filter(s -> Math.abs(s.x - centre.x) <= NEAR + 2 && Math.abs(s.y - centre.y) <= NEAR + 2);
    }

    private void wall() {
        Ring ring = ring();
        List<int[]> gates = ring.gates(lord, centre);
        for (List<int[]> side : ring.sides) for (int[] tile : side) piece(Structure.WALL, tile);
        for (int i = 0; i < gates.size(); i++) if (gates.get(i) != null) gate(ring.sides.get(2 * i), gates.get(i));
        for (List<int[]> side : ring.sides) {
            piece(Structure.WATCH_TOWER, side.getFirst());
            piece(Structure.WATCH_TOWER, side.get(side.size() / 4));
        }
    }

    /** The smallest line around the town with the fewest places that nobody can close, such as a ford. */
    private Ring ring() {
        Ring best = new Ring(realm, centre, WIDEST);
        for (int radius = WIDEST - 1; radius >= Ring.NEAREST && isAround(radius); radius--) {
            Ring ring = new Ring(realm, centre, radius);
            if (holes(ring) <= holes(best)) best = ring;
        }
        return best;
    }

    private long holes(Ring ring) {
        return ring.sides.stream().flatMap(List::stream).filter(t -> isHole(t[0], t[1])).count();
    }

    private boolean isHole(int x, int y) {
        return realm.isOpen(x, y) && realm.obstacle(lord, Structure.WALL, x, y) != null;
    }

    /** True if all buildings of the town are in a wall of this size. Its corners are cut. */
    private boolean isAround(int radius) {
        int cut = radius / 2 + 1;
        return inTown().allMatch(s -> {
            int dx = Math.max(centre.x - s.x, s.x + s.structure.size - centre.x - centre.structure.size);
            int dy = Math.max(centre.y - s.y, s.y + s.structure.size - centre.y - centre.structure.size);
            return Math.max(dx, dy) <= radius - GAP && dx + dy <= 2 * radius - cut - GAP;
        });
    }

    /** With a cauldron on each side. */
    private void gate(List<int[]> side, int[] tile) {
        int at = side.indexOf(tile);
        piece(Structure.GATE, tile);
        piece(Structure.OIL_CAULDRON, side.get(at - 1));
        piece(Structure.OIL_CAULDRON, side.get(at + 1));
    }

    private void piece(Structure structure, int[] tile) {
        Site site = realm.isInside(tile[0], tile[1]) ? realm.siteAt(tile[0], tile[1]) : null;
        if (site != null && site.structure != Structure.WALL) return;
        if (realm.obstacle(lord, structure, tile[0], tile[1]) == null) put(structure, tile[0], tile[1]);
    }

    private void guard(Site site) {
        while (site.guards.size() < site.structure.guards()) {
            Unit unit = realm.add(lord.id, Kind.CROSSBOWMAN, site.centreX(), site.centreY());
            realm.units.remove(unit.id);
            realm.census.remove(unit);
            site.guards.add(unit);
        }
    }
}
