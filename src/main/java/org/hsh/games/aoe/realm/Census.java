package org.hsh.games.aoe.realm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Finds the people and the buildings of one town, and the people near a place, without a look at the whole land. A
 * world has 100 towns with some thousands of people, so nothing that runs often can look at all of them.
 *
 * <p>The lists have the same order as the maps of the realm. Who changes the maps directly is not a problem: a list
 * with a wrong number of members is made again.
 */
final class Census {
    /** Tiles on each side of a cell. */
    private static final int CELL = 16;
    /** Nobody walks farther than this in one tick. */
    private static final double STEP = 2;
    /** The page asks ten times each second, so it never needs more changes than this. */
    private static final int CHANGES = 4000;

    private final Realm realm;
    private final int side;
    private List<List<Unit>> units = List.of();
    private int unitCount = -1;
    private List<List<Site>> sites = List.of();
    private int siteCount = -1;
    private Map<Growth, Set<Node>> rare;
    private final List<List<Unit>> cells = new ArrayList<>();
    private int cellsAt = -1;
    /** The last changes of nodes. {@code before} is the revision of the first one that is not in it any more. */
    private final ArrayDeque<Change> recent = new ArrayDeque<>();
    private long before;

    private record Change(Node node, long revision) {
    }

    Census(Realm realm) {
        this.realm = realm;
        side = realm.size / CELL + 1;
        before = realm.revision;
    }

    /** Everybody of this owner, without guards and people on a mission. Do not change the list. */
    List<Unit> units(int owner) {
        if (unitCount != realm.units.size()) {
            units = lists();
            for (Unit unit : realm.units.values()) units.get(unit.owner + 1).add(unit);
            unitCount = realm.units.size();
        }
        return Collections.unmodifiableList(units.get(owner + 1));
    }

    /** All buildings of this owner. Do not change the list. */
    List<Site> sites(int owner) {
        if (siteCount != realm.sites.size()) {
            sites = lists();
            for (Site site : realm.sites.values()) sites.get(site.owner + 1).add(site);
            siteCount = realm.sites.size();
        }
        return Collections.unmodifiableList(sites.get(owner + 1));
    }

    private <T> List<List<T>> lists() {
        List<List<T>> lists = new ArrayList<>();
        for (int owner = Realm.WILD; owner < realm.lords.size(); owner++) lists.add(new ArrayList<>());
        return lists;
    }

    /** Everybody in this distance from a place. */
    List<Unit> near(double x, double y, double range) {
        if (cellsAt != realm.ticks()) sort();
        List<Unit> near = new ArrayList<>();
        double far = range + STEP;
        for (int row = cell(y - far); row <= cell(y + far); row++) {
            for (int column = cell(x - far); column <= cell(x + far); column++) {
                for (Unit unit : cells.get(row * side + column)) {
                    double dx = unit.x - x;
                    double dy = unit.y - y;
                    if (dx * dx + dy * dy <= far * far && Math.hypot(unit.x - x, unit.y - y) <= range && realm.units.get(unit.id) == unit) near.add(unit);
                }
            }
        }
        near.sort(Comparator.comparingLong(u -> u.turn));
        return near;
    }

    private int cell(double place) {
        return Math.clamp((int) place / CELL, 0, side - 1);
    }

    private void sort() {
        if (cells.isEmpty()) for (int i = 0; i < side * side; i++) cells.add(new ArrayList<>());
        cells.forEach(Collection::clear);
        cellsAt = realm.ticks();
        long turn = 0;
        for (Unit unit : realm.units.values()) put(unit, turn++);
    }

    private void put(Unit unit, long turn) {
        unit.turn = turn;
        cells.get(cell(unit.y) * side + cell(unit.x)).add(unit);
    }

    /** Somebody is on another place without a walk, so the cells are wrong. */
    void jump() {
        cellsAt = -1;
    }

    /** All chests, all fish or all entrances of one dungeon. */
    Collection<Node> nodes(Growth growth) {
        if (rare == null) {
            rare = new EnumMap<>(Growth.class);
            for (Node node : realm.nodes.values()) add(node);
        }
        return Collections.unmodifiableCollection(rare.getOrDefault(growth, Set.of()));
    }

    private static boolean isRare(Growth growth) {
        return growth == Growth.CHEST || growth == Growth.FISH || Den.of(growth) != null;
    }

    /** Nodes that changed, for the page. */
    void touched(Node node) {
        recent.addLast(new Change(node, node.revision));
        if (recent.size() > CHANGES) before = recent.removeFirst().revision;
    }

    /** Nodes that are new or different since a revision. Some of them can be here two times. */
    Stream<Node> nodesSince(long revision) {
        if (revision < before) return realm.nodes.values().stream().filter(n -> n.revision > revision);
        return recent.reversed().stream().takeWhile(c -> c.revision > revision).map(Change::node).distinct().filter(n -> realm.nodes.get(n.id) == n);
    }

    void add(Node node) {
        if (rare != null && isRare(node.growth)) rare.computeIfAbsent(node.growth, g -> new LinkedHashSet<>()).add(node);
    }

    void remove(Node node) {
        if (rare != null && rare.containsKey(node.growth)) rare.get(node.growth).remove(node);
    }

    void add(Unit unit) {
        if (unitCount == realm.units.size() - 1) {
            units.get(unit.owner + 1).add(unit);
            unitCount++;
        } else unitCount = -1;
        if (cellsAt == realm.ticks()) put(unit, Long.MAX_VALUE - 1_000_000_000L + unit.id);
    }

    void remove(Unit unit) {
        unitCount = unitCount == realm.units.size() + 1 && units.get(unit.owner + 1).remove(unit) ? unitCount - 1 : -1;
    }

    void add(Site site) {
        if (siteCount == realm.sites.size() - 1) {
            sites.get(site.owner + 1).add(site);
            siteCount++;
        } else siteCount = -1;
    }

    void remove(Site site) {
        siteCount = siteCount == realm.sites.size() + 1 && sites.get(site.owner + 1).remove(site) ? siteCount - 1 : -1;
    }
}
