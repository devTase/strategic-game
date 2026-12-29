package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A computer player. It gives the same orders as a person, pays the same prices, and uses only what a person at its
 * place can see: its own town, the land that it explored, and the units in the sight of its people.
 */
final class Rival implements Serializable {
    private static final long serialVersionUID = 1;
    /** Enemies in this distance from a building are a danger. */
    private static final double DANGER = 13;
    /** An army at this distance from its goal is there. */
    private static final double ARRIVED = 11;
    private static final int WORK_RADIUS = 45;
    /** The scout looks at one place in each square of this size. */
    private static final int CELL = 12;

    private final int id;
    private final Level level;
    private int thoughts;
    /** Trees and mines that nobody can reach. */
    private final Set<Integer> closed = new LinkedHashSet<>();
    /** The soldiers who are away for an attack. */
    private final List<Integer> wave = new ArrayList<>();
    private int waveSize;
    private int waves;
    private int waveGoal;
    private int nextWave;
    /** What it wants to build or to become next. Soldiers cost only what is left. */
    private Price saving = Price.FREE;

    // What it knows in this thought.
    private transient Realm realm;
    private transient Lord lord;
    private transient Site centre;
    private transient List<Unit> villagers;
    private transient List<Unit> soldiers;
    private transient List<Site> sites;
    private transient List<Unit> dangers;
    private transient Map<Growth, Node> nearest;

    Rival(int id, Level level) {
        this.id = id;
        this.level = level;
        nextWave = level.firstAttack;
    }

    void think(Realm realm) {
        if ((realm.ticks() + id * 3) % level.pause != 0) return;
        this.realm = realm;
        lord = realm.lords.get(id);
        if (lord.isFallen || !look()) return;
        thoughts++;
        saving = Price.FREE;
        grow();
        build();
        work();
        train();
        explore();
        defend();
        attack();
    }

    private boolean look() {
        villagers = new ArrayList<>();
        soldiers = new ArrayList<>();
        sites = new ArrayList<>();
        dangers = new ArrayList<>();
        nearest = new EnumMap<>(Growth.class);
        centre = null;
        for (Site site : realm.sites.values()) {
            if (site.owner != id) continue;
            sites.add(site);
            if (centre == null && site.structure == Structure.TOWN_CENTER && site.isReady) centre = site;
        }
        for (Unit unit : realm.units.values()) {
            if (unit.owner == id) (unit.kind == Kind.VILLAGER ? villagers : soldiers).add(unit);
            else if (unit.kind.isSoldier() && realm.isVisible(id, unit.x, unit.y) && sites.stream().anyMatch(s -> Realm.gap(unit, s.x, s.y, s.structure.size) < DANGER)) dangers.add(unit);
        }
        return centre != null;
    }

    private Reply give(Order order) {
        return realm.execute(id, order);
    }

    private int count(Structure structure) {
        return (int) sites.stream().filter(s -> s.structure == structure).count();
    }

    private Site ready(Structure structure) {
        return sites.stream().filter(s -> s.structure == structure && s.isReady).findFirst().orElse(null);
    }

    private static double gap(Unit unit, Site site) {
        return Realm.gap(unit, site.x, site.y, site.structure.size);
    }

    private static List<Integer> ids(List<Unit> units) {
        return units.stream().map(u -> u.id).toList();
    }

    // --- The town

    private boolean wantsAge() {
        return !lord.age.isLast() && villagers.size() >= level.villagersForAge && centre.queue.stream().noneMatch(i -> i.age() != null);
    }

    private void grow() {
        if (wantsAge()) {
            saving = lord.age.next().price;
            give(new Order.Advance(centre.id));
        } else if (centre.queue.isEmpty() && villagers.size() < level.villagers) give(new Order.Train(centre.id, Kind.VILLAGER));
    }

    private void build() {
        Site open = sites.stream().filter(s -> !s.isReady).findFirst().orElse(null);
        if (open == null && dangers.isEmpty()) open = sites.stream().filter(s -> s.isReady && s.hp < s.structure.hp * .7).findFirst().orElse(null);
        if (open != null) {
            Site site = open;
            if (villagers.stream().noneMatch(u -> u.task == Task.BUILD && u.target == site.id)) give(new Order.Help(builders(site.x, site.y, 2), site.id));
            return;
        }
        int people = realm.people(id);
        int room = realm.room(id);
        int farms = count(Structure.FARM);
        Node tree = nearest(Growth.TREE);
        Node berries = nearest(Growth.BERRIES);
        Node gold = nearest(Growth.GOLD);
        boolean isFeudal = lord.age != Age.DARK;
        if (room < Realm.MAX_PEOPLE && people + 3 + count(Structure.BARRACKS) + count(Structure.ARCHERY_RANGE) > room) near(Structure.HOUSE, 10);
        else if (tree != null && carry(tree) > 6 && villagers.size() >= 5) at(Structure.LUMBER_CAMP, tree);
        else if (berries != null && carry(berries) > 4 && count(Structure.MILL) < 3 && villagers.size() >= 7) at(Structure.MILL, berries);
        else if (count(Structure.BARRACKS) == 0 && villagers.size() >= 11) near(Structure.BARRACKS, 12);
        else if (gold != null && carry(gold) > 4 && villagers.size() >= 12) at(Structure.MINING_CAMP, gold);
        else if (villagers.size() >= 12 && farms < villagers.size() * (berries == null ? .5 : .33)) near(Structure.FARM, 4);
        else if (isFeudal && count(Structure.ARCHERY_RANGE) == 0) near(Structure.ARCHERY_RANGE, 12);
        else if (isFeudal && count(Structure.WATCH_TOWER) < level.towers) near(Structure.WATCH_TOWER, 9);
        else if (isFeudal && level != Level.EASY && villagers.size() >= 24 && count(Structure.BARRACKS) < 2) near(Structure.BARRACKS, 13);
        else if (isFeudal && level != Level.EASY && count(Structure.STABLE) == 0 && villagers.size() >= 26) near(Structure.STABLE, 13);
        else if (level == Level.HARD && isFeudal && villagers.size() >= 32 && count(Structure.ARCHERY_RANGE) < 2) near(Structure.ARCHERY_RANGE, 13);
    }

    /** Around the town center. The direction changes, so a town grows to all sides. */
    private void near(Structure structure, double distance) {
        double turn = (sites.size() * 2.4 + id) % (2 * Math.PI);
        double far = structure == Structure.FARM ? 0 : distance;
        place(structure, (int) (centre.centreX() + Math.cos(turn) * far - structure.size / 2.0), (int) (centre.centreY() + Math.sin(turn) * far - structure.size / 2.0));
    }

    private void at(Structure structure, Node node) {
        place(structure, node.x, node.y);
    }

    /** At the free place that is nearest to a point. */
    private void place(Structure structure, int x, int y) {
        if (saving == Price.FREE) saving = structure.price;
        if (!lord.canPay(structure.price)) return;
        for (int radius = 0; radius < 16; radius++) {
            for (int ty = y - radius; ty <= y + radius; ty++) {
                for (int tx = x - radius; tx <= x + radius; tx++) {
                    if (Math.max(Math.abs(tx - x), Math.abs(ty - y)) != radius || !isGood(structure, tx, ty)) continue;
                    give(new Order.Build(builders(tx, ty, structure.size > 2 && structure != Structure.FARM ? 3 : structure == Structure.FARM ? 1 : 2), structure, tx, ty));
                    return;
                }
            }
        }
    }

    /** Free ground, and a street around it, so no building closes a way. */
    private boolean isGood(Structure structure, int x, int y) {
        if (realm.obstacle(lord, structure, x, y) != null) return false;
        if (structure == Structure.FARM) return true;
        for (int ty = y - 1; ty <= y + structure.size; ty++) {
            for (int tx = x - 1; tx <= x + structure.size; tx++) if (realm.siteAt(tx, ty) != null) return false;
        }
        return true;
    }

    private List<Integer> builders(int x, int y, int count) {
        return villagers.stream().filter(u -> u.task != Task.BUILD)
                .sorted(Comparator.comparingDouble(u -> Math.hypot(u.x - x, u.y - y) + (u.task == Task.IDLE ? -20 : 0))).limit(count).map(u -> u.id).toList();
    }

    // --- Work

    /** Distance from a node to the nearest building that takes it. */
    private double carry(Node node) {
        return carry(node, places(node.growth));
    }

    private List<Site> places(Growth growth) {
        return sites.stream().filter(s -> s.structure.takes().contains(growth.stuff)).toList();
    }

    private static double carry(Node node, List<Site> places) {
        double least = 1e9;
        for (Site s : places) least = Math.min(least, Math.hypot(node.x + .5 - s.centreX(), node.y + .5 - s.centreY()) - s.structure.size / 2.0);
        return least;
    }

    /** The known node with the shortest way to carry, or null. */
    private Node nearest(Growth growth) {
        if (nearest.containsKey(growth)) return nearest.get(growth);
        List<Site> places = places(growth);
        Node best = null;
        double bestGap = 1e9;
        for (int y = centre.y - WORK_RADIUS; y <= centre.y + WORK_RADIUS; y++) {
            for (int x = centre.x - WORK_RADIUS; x <= centre.x + WORK_RADIUS; x++) {
                Node node = realm.nodeAt(x, y);
                if (node == null || node.growth != growth || !lord.explored[y * realm.size + x] || closed.contains(node.id)) continue;
                double gap = carry(node, places) + .15 * Math.hypot(x - centre.x, y - centre.y);
                if (gap < bestGap) {
                    bestGap = gap;
                    best = node;
                }
            }
        }
        nearest.put(growth, best);
        return best;
    }

    private void work() {
        double[] wishes = {5, 3.6, villagers.size() < 10 ? 0 : lord.age == Age.DARK ? 1.6 : 3.2, villagers.size() < 20 || level.towers == 0 ? 0 : .5};
        for (int i = 0; i < 4; i++) if (lord.stock[i] > 600) wishes[i] *= .3;
        double[] workers = new double[4];
        for (Unit unit : villagers) if (unit.job != 0) workers[stuffOf(unit)]++;
        for (Unit unit : villagers) {
            if (unit.task == Task.IDLE) employ(unit, wishes, workers);
        }
        // From time to time one villager changes to the work that needs it most.
        if (thoughts % 12 != 0) return;
        int most = 0;
        int least = 0;
        for (int i = 0; i < 4; i++) {
            if (workers[i] / Math.max(.01, wishes[i]) > workers[most] / Math.max(.01, wishes[most])) most = i;
            if (wishes[i] > 0 && workers[i] / wishes[i] < workers[least] / wishes[least]) least = i;
        }
        if (most == least || workers[most] < 2) return;
        int from = most;
        villagers.stream().filter(u -> u.job != 0 && u.task == Task.GATHER && u.amount == 0 && stuffOf(u) == from).findFirst().ifPresent(u -> employ(u, wishes, workers));
    }

    private static int stuffOf(Unit unit) {
        return unit.jobGrowth == null ? Stuff.FOOD.ordinal() : unit.jobGrowth.stuff.ordinal();
    }

    private void employ(Unit unit, double[] wishes, double[] workers) {
        List<Stuff> order = new ArrayList<>(List.of(Stuff.values()));
        order.sort(Comparator.comparingDouble(s -> wishes[s.ordinal()] == 0 ? 1e9 : workers[s.ordinal()] / wishes[s.ordinal()]));
        for (Stuff stuff : order) {
            boolean hasWork = switch (stuff) {
                case FOOD -> gather(unit, Growth.MEAT) || gather(unit, Growth.BERRIES) || farm(unit);
                case WOOD -> gather(unit, Growth.TREE);
                case GOLD -> gather(unit, Growth.GOLD);
                case STONE -> gather(unit, Growth.STONE);
            };
            if (!hasWork) continue;
            workers[stuff.ordinal()]++;
            return;
        }
    }

    private boolean gather(Unit unit, Growth growth) {
        for (int attempt = 0; attempt < 3; attempt++) {
            Node node = nearest(growth);
            if (node == null || carry(node) > 16) return false;
            if (give(new Order.Gather(List.of(unit.id), node.id)).ok()) return true;
            closed.add(node.id);
            nearest.remove(growth);
        }
        return false;
    }

    private boolean farm(Unit unit) {
        for (Site site : sites) {
            if (site.structure != Structure.FARM || !site.isReady || villagers.stream().anyMatch(u -> u.job == site.id)) continue;
            return give(new Order.Gather(List.of(unit.id), site.id)).ok();
        }
        return false;
    }

    // --- Soldiers

    private void train() {
        if (soldiers.size() >= level.army) return;
        for (Site site : sites) {
            if (!site.isReady || !site.queue.isEmpty()) continue;
            Kind kind = switch (site.structure) {
                case BARRACKS -> lord.age == Age.DARK || thoughts % 3 != 0 ? Kind.MILITIA : Kind.SPEARMAN;
                case ARCHERY_RANGE -> Kind.ARCHER;
                case STABLE -> soldiers.stream().filter(u -> u.kind == Kind.SCOUT).count() < 5 ? Kind.SCOUT : null;
                default -> null;
            };
            if (kind == null) continue;
            // Before the next age, only some guards.
            if (lord.age == Age.DARK && soldiers.size() > 5) continue;
            boolean canPay = true;
            for (Stuff stuff : Stuff.values()) canPay &= lord.stock[stuff.ordinal()] - (kind.price.of(stuff) > 0 ? saving.of(stuff) : 0) >= kind.price.of(stuff);
            if (canPay) give(new Order.Train(site.id, kind));
        }
    }

    /** The scout goes to the nearest place that nobody knows. Without a scout a soldier does it, until a rival is found. */
    private void explore() {
        Unit scout = soldiers.stream().filter(u -> u.kind == Kind.SCOUT && !wave.contains(u.id)).findFirst().orElse(null);
        if (scout == null && enemySites().isEmpty()) scout = soldiers.stream().filter(u -> !wave.contains(u.id)).findFirst().orElse(null);
        if (scout == null || scout.task != Task.IDLE) return;
        int best = -1;
        double bestGap = 1e9;
        for (int y = CELL / 2; y < realm.size; y += CELL) {
            for (int x = CELL / 2; x < realm.size; x += CELL) {
                int tile = y * realm.size + x;
                double gap = Math.hypot(x - scout.x, y - scout.y) + .3 * Math.hypot(x - centre.x, y - centre.y);
                if (lord.explored[tile] || gap >= bestGap || closed.contains(-tile)) continue;
                bestGap = gap;
                best = tile;
            }
        }
        if (best < 0) return;
        // If this place is inside a forest or a lake, the scout stops beside it and then looks for a different one.
        closed.add(-best);
        give(new Order.Move(List.of(scout.id), best % realm.size + .5, best / realm.size + .5));
    }

    private void defend() {
        if (dangers.isEmpty()) return;
        for (Unit soldier : soldiers) {
            if (wave.contains(soldier.id) || soldier.task == Task.FIGHT) continue;
            dangers.stream().min(Comparator.comparingDouble(d -> Math.hypot(d.x - soldier.x, d.y - soldier.y)))
                    .filter(d -> Math.hypot(d.x - soldier.x, d.y - soldier.y) < 45)
                    .ifPresent(d -> give(new Order.Attack(List.of(soldier.id), d.id)));
        }
    }

    private List<Site> enemySites() {
        return realm.sites.values().stream().filter(s -> s.owner >= 0 && s.owner != id && !realm.lords.get(s.owner).isFallen && realm.knows(lord, s)).toList();
    }

    private void attack() {
        wave.removeIf(u -> !realm.units.containsKey(u));
        if (wave.isEmpty()) {
            List<Unit> home = soldiers.stream().filter(u -> u.kind != Kind.SCOUT || soldiers.stream().filter(s -> s.kind == Kind.SCOUT).count() > 1).toList();
            int need = Math.min(level.army * 3 / 4, level.firstWave + waves * level.firstWave / 3);
            if (realm.ticks() < nextWave || home.size() < need || !dangers.isEmpty()) return;
            Site goal = nearestTown(centre.centreX(), centre.centreY());
            if (goal == null) return;
            // Some stay and guard the town.
            wave.addAll(ids(home.subList(home.size() / 6, home.size())));
            waveSize = wave.size();
            waves++;
            march(goal);
            return;
        }
        List<Unit> army = wave.stream().map(realm.units::get).toList();
        Unit first = army.getFirst();
        Site goal = realm.sites.get(waveGoal);
        if (goal == null || realm.lords.get(goal.owner).isFallen) goal = nearestTown(first.x, first.y);
        if (goal == null || wave.size() < waveSize * .3) {
            nextWave = realm.ticks() + level.ticksBetweenAttacks;
            give(new Order.Move(ids(army), centre.centreX(), centre.y + 6));
            wave.clear();
            return;
        }
        if (goal.id != waveGoal) {
            march(goal);
            return;
        }
        for (Unit unit : army) {
            if (unit.task == Task.FIGHT && realm.units.containsKey(unit.target)) continue;
            // Who has soldiers beside him does not hit a wall.
            Unit enemy = realm.units.values().stream().filter(u -> u.owner != id && u.kind.isSoldier() && Math.hypot(u.x - unit.x, u.y - unit.y) < 5 && realm.isVisible(id, u.x, u.y))
                    .min(Comparator.comparingDouble(u -> Math.hypot(u.x - unit.x, u.y - unit.y))).orElse(null);
            if (enemy != null) give(new Order.Attack(List.of(unit.id), enemy.id));
            else if (unit.task != Task.IDLE) continue;
            else if (gap(unit, goal) < ARRIVED) give(new Order.Attack(List.of(unit.id), goal.id));
            else give(new Order.March(List.of(unit.id), goal.centreX(), goal.y + goal.structure.size + 1));
        }
    }

    private void march(Site goal) {
        waveGoal = goal.id;
        give(new Order.March(wave, goal.centreX(), goal.y + goal.structure.size + 1));
    }

    /** The nearest town center that it knows, or else the nearest building. */
    private Site nearestTown(double x, double y) {
        return enemySites().stream().min(Comparator.comparingDouble(s -> Math.hypot(s.centreX() - x, s.centreY() - y) + (s.structure == Structure.TOWN_CENTER ? 0 : 1000))).orElse(null);
    }
}
