package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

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
    /** A hero goes to a chest in this distance from the town. */
    private static final double CHEST_RANGE = 60;
    /** Soldiers go to a camp of bandits in this distance from the town. */
    private static final double CAMP_RANGE = 75;
    private static final int CAMP_ARMY = 14;
    /** More things than this in its bag are for sale. */
    private static final int MOST_THINGS = 12;
    /** More than this of one resource is for the market. */
    private static final int SURPLUS = 700;
    private static final int MACHINES = 5;
    private static final int MONKS = 3;
    /** Villagers that a town has before it goes to the sea. */
    private static final int VILLAGERS_FOR_DOCK = 15;
    /** It looks for the coast in this distance from the town center. */
    private static final int COAST = 42;
    /** Fish in this distance from a dock are for its boats. */
    private static final int FISH_RANGE = 26;
    /** Warships leave the harbour for enemies in this distance from it. */
    private static final double SEA_GUARD = 24;
    /** Enemies in this distance from a wall are a danger. */
    private static final double DANGER_AT_WALL = 4;
    /** A boss so near to a villager is a danger, also far from the town. */
    private static final double DANGER_AT_WORK = 14;
    /** Villagers that a town has before it thinks of a wall. */
    private static final int VILLAGERS_FOR_WALL = 13;
    /** Wood that it keeps for houses and farms when it pays a wall. */
    private static final int WOOD_FOR_TOWN = 60;
    /** The wish for wood while the wall has holes. */
    private static final double WOOD_WISH_FOR_WALL = 5;
    /** Pieces of a wall that it pays at one time. */
    private static final int WALL_PART = 12;
    /** Nobody answers a call for help at once. */
    private static final int THINKING = 40;
    /** Soldiers that it needs before it helps, and the trust that a town without an alliance needs. */
    private static final int HELPERS = 10;
    private static final double TRUST_FOR_HELP = 10;
    /** The army waits at this distance from the boss for the attack of its friend, and only for this time. */
    private static final double MUSTER = 18;
    private static final double MUSTERED = 7;
    private static final int MUSTER_TICKS = 3000;
    /** Thoughts between two buildings that get a better level. */
    private static final int THOUGHTS_FOR_LEVEL = 8;
    /** Buildings that each town has one time, in the order of their use. */
    private static final List<Structure> PLAN = List.of(Structure.ARCHERY_RANGE, Structure.HERO_HALL, Structure.STABLE, Structure.BLACKSMITH, Structure.MARKET,
            Structure.CASTLE, Structure.CHURCH, Structure.SIEGE_WORKSHOP, Structure.MONUMENT);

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
    private boolean isAtCamp;
    private int nextWave;
    /** Tiles from the town center to its wall, or 0 before it has a plan. */
    private int radius;
    /** The wall still has holes that it can close. */
    private boolean isWallOpen;
    /** The first attack of the ships after this tick. 0 before the first one. */
    private int nextVoyage;
    /** What it wants to build or to become next. Soldiers cost only what is left. */
    private Price saving = Price.FREE;

    /** The boss against which its army helps a friend, or 0, this friend, and when the army left. */
    private int prey;
    private int friend;
    private int preySince;
    private boolean isHunt;
    /** Its farmers do other work until the spring. */
    private boolean isWinter;

    // What it knows in this thought.
    private transient Realm realm;
    private transient Lord lord;
    private transient Site centre;
    /** The line of the wall, or null before it has a plan. */
    private transient Ring ring;
    private transient List<Unit> villagers;
    private transient List<Unit> soldiers;
    private transient List<Unit> boats;
    private transient List<Unit> warships;
    private transient List<Unit> traders;
    private transient List<Site> sites;
    private transient List<Unit> dangers;
    private transient Map<Growth, Node> nearest;

    Rival(int id, Level level) {
        this.id = id;
        this.level = level;
        nextWave = level.firstAttack;
    }

    /** The map got more land. The numbers below zero are places that the scout knows. */
    void shift(int dx, int dy, int before, int now) {
        List<Integer> all = List.copyOf(closed);
        closed.clear();
        for (int one : all) closed.add(one < 0 ? -Horizon.moved(-one, dx, dy, before, now) : one);
    }

    /** No new attack for this time. */
    void rest(int ticks) {
        nextWave = Math.max(nextWave, 0) + ticks;
    }

    int id() {
        return id;
    }

    Level level() {
        return level;
    }

    void think(Realm realm) {
        if ((realm.ticks() + id * 3) % level.pause != 0) return;
        this.realm = realm;
        lord = realm.lords.get(id);
        if (lord.isFallen || !look()) return;
        thoughts++;
        saving = Price.FREE;
        new Council(realm, lord, level).think();
        grow();
        build();
        wall();
        work();
        train();
        guard();
        heroes();
        craft();
        improve();
        trade();
        explore();
        defend();
        answer();
        attack();
        sail();
        send();
    }

    private boolean look() {
        villagers = new ArrayList<>();
        soldiers = new ArrayList<>();
        boats = new ArrayList<>();
        warships = new ArrayList<>();
        traders = new ArrayList<>();
        sites = new ArrayList<>();
        dangers = new ArrayList<>();
        nearest = new EnumMap<>(Growth.class);
        centre = null;
        double wide = 0;
        for (Site site : realm.census.sites(id)) {
            sites.add(site);
            if (centre == null && site.structure == Structure.TOWN_CENTER && site.isReady) centre = site;
        }
        if (centre == null) return false;
        for (Site site : sites) wide = Math.max(wide, gap(site, centre.centreX(), centre.centreY()) + site.structure.size);
        for (Unit unit : realm.census.units(id)) if (!realm.thrones.isAway(unit)) list(unit.kind).add(unit);
        List<Unit> bosses = realm.wilds.bosses().stream().filter(b -> !b.kind.isStory() && realm.isVisible(id, b.x, b.y)).toList();
        for (Unit unit : realm.census.near(centre.centreX(), centre.centreY(), wide + DANGER_AT_WALL + DANGER)) {
            if (unit.owner != id && unit.kind.isSoldier() && !unit.kind.isStory() && !unit.kind.isShip() && realm.isEnemy(id, unit.owner) && realm.isVisible(id, unit.x, unit.y) && canBeat(unit) && sites.stream().anyMatch(s -> Realm.gap(unit, s.x, s.y, s.structure.size) < (s.structure.isBarrier() ? DANGER_AT_WALL : DANGER))) dangers.add(unit);
        }
        for (Unit boss : bosses) if (canBeat(boss) && !dangers.contains(boss) && villagers.stream().anyMatch(v -> Math.hypot(v.x - boss.x, v.y - boss.y) < DANGER_AT_WORK)) dangers.add(boss);
        ring = radius == 0 ? null : new Ring(realm, centre, radius);
        return true;
    }

    private List<Unit> list(Kind kind) {
        if (kind == Kind.VILLAGER) return villagers;
        if (kind == Kind.FISHING_BOAT) return boats;
        return kind.isTrader() ? traders : kind.isShip() ? warships : soldiers;
    }

    /** A town does not send some soldiers against a boss. */
    private boolean canBeat(Unit unit) {
        Boss boss = Boss.of(unit.kind);
        return boss == null || realm.census.units(id).stream().filter(u -> u.owner == id && u.kind.isSoldier()).count() >= boss.army;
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
        return !lord.age.isLast() && villagers.size() >= level.villagersForAge && (lord.age == Age.DARK || realm.ticks() - lord.ageAt >= level.ticksInAge)
                && lord.age.landmarks().stream().filter(s -> ready(s) != null).count() >= lord.age.landmarksNeeded() && centre.queue.stream().noneMatch(i -> i.age() != null);
    }

    private void grow() {
        if (wantsAge()) {
            boolean isReady = realm.upgrades.town(lord) >= Upgrades.last(lord.age);
            saving = isReady ? lord.age.next().price : Upgrades.price(centre, lord.age);
            give(isReady ? new Order.Advance(centre.id) : new Order.Improve(List.of(centre.id)));
        } else if (centre.queue.isEmpty() && villagers.size() < level.villagers + lord.age.ordinal()) give(new Order.Train(centre.id, Kind.VILLAGER));
    }

    private void build() {
        Site open = sites.stream().filter(s -> !s.isReady && !s.structure.isBarrier()).findFirst().orElse(null);
        if (open == null && dangers.isEmpty()) open = sites.stream().filter(s -> s.isReady && s.hp < s.most * .7 && !s.structure.isBarrier()).findFirst().orElse(null);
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
        Structure next = nextOfPlan();
        if (room < lord.age.people && people + 3 + count(Structure.BARRACKS) + count(Structure.ARCHERY_RANGE) + count(Structure.STABLE) > room) near(Structure.HOUSE, 10);
        else if (tree != null && carry(tree) > 6 && villagers.size() >= 5) at(Structure.LUMBER_CAMP, tree);
        else if (berries != null && carry(berries) > 4 && count(Structure.MILL) < 3 && villagers.size() >= 7) at(Structure.MILL, berries);
        else if (count(Structure.BARRACKS) == 0 && villagers.size() >= 11) near(Structure.BARRACKS, 12);
        else if (gold != null && carry(gold) > 4 && villagers.size() >= 12) at(Structure.MINING_CAMP, gold);
        else if (villagers.size() >= VILLAGERS_FOR_DOCK && count(Structure.DOCK) == 0 && thoughts % 5 == 0 && dock()) return;
        else if (villagers.size() >= 12 && farms < villagers.size() * (berries == null ? .5 : .33)) near(Structure.FARM, 4);
        else if (next != null) near(next, 13);
        else if (isFeudal && count(Structure.WATCH_TOWER) < level.towers) tower();
        else if (isFeudal && level != Level.EASY && villagers.size() >= 24 && count(Structure.BARRACKS) < 2) near(Structure.BARRACKS, 13);
        else if (level == Level.HARD && isFeudal && villagers.size() >= 32 && count(Structure.ARCHERY_RANGE) < 2) near(Structure.ARCHERY_RANGE, 13);
    }

    /** The next building that the town does not have, or null. A town saves for the monument only behind a strong army. */
    private Structure nextOfPlan() {
        if (villagers.size() < 13) return null;
        if (lord.age != Age.DARK && count(lord.folk.seat) == 0 && count(Structure.ARCHERY_RANGE) > 0) return lord.folk.seat;
        return PLAN.stream().filter(s -> s.age.compareTo(lord.age) <= 0 && count(s) == 0)
                .filter(s -> s != Structure.MONUMENT || soldiers.size() >= level.army * 2 / 3 || lord.canPay(s.price)).findFirst().orElse(null);
    }

    /** At the nearest place of the coast that its builders can reach. False if it knows none. */
    private boolean dock() {
        if (realm.sea.size() == 0) return false;
        int best = -1;
        double least = COAST;
        for (int y = centre.y - COAST; y <= centre.y + COAST; y++) {
            for (int x = centre.x - COAST; x <= centre.x + COAST; x++) {
                double gap = Math.hypot(x - centre.x, y - centre.y);
                if (gap >= least || !realm.isInside(x, y) || realm.terrain(x, y).canBuild && realm.terrain(x, y) != Terrain.SAND || realm.obstacle(lord, Structure.DOCK, x, y) != null) continue;
                least = gap;
                best = y * realm.size + x;
            }
        }
        if (best < 0 || !lord.canPay(Structure.DOCK.price)) return false;
        int x = best % realm.size;
        int y = best / realm.size;
        int land = realm.freeTile(x + 1, y + 1);
        if (Math.max(Math.abs(land % realm.size - x - 1), Math.abs(land / realm.size - y - 1)) > 2 || !realm.hasWay(centre, land)) return false;
        return give(new Order.Build(builders(x, y, 3), Structure.DOCK, x, y)).ok();
    }

    /** Around the town center. The direction changes, so a town grows to all sides. */
    private void near(Structure structure, double distance) {
        double turn = (sites.stream().filter(s -> !s.structure.isBarrier()).count() * 2.4 + id) % (2 * Math.PI);
        double far = structure == Structure.FARM ? 0 : distance;
        place(structure, (int) (centre.centreX() + Math.cos(turn) * far - structure.size / 2.0), (int) (centre.centreY() + Math.sin(turn) * far - structure.size / 2.0));
    }

    private void at(Structure structure, Node node) {
        place(structure, node.x, node.y);
    }

    /** At the free place that is nearest to a point. */
    private void place(Structure structure, int x, int y) {
        Price price = structure.price(lord.age);
        if (saving == Price.FREE) saving = price;
        if (!lord.canPay(price)) return;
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
        if (ring != null && ring.touches(x, y, structure.size)) return false;
        if (sites.stream().anyMatch(s -> s.structure == Structure.GATE && s.x >= x - Ring.STREET && s.y >= y - Ring.STREET && s.x < x + structure.size + Ring.STREET && s.y < y + structure.size + Ring.STREET)) return false;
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

    // --- The wall

    /** The wall grows from its gates, a part at a time, so nobody is ever closed in. Trees and mines on its line are a wall until they are gone. */
    private void wall() {
        if (!dangers.isEmpty() || villagers.size() < VILLAGERS_FOR_WALL || count(Structure.BARRACKS) == 0) return;
        if (villagers.stream().anyMatch(u -> u.task == Task.BUILD && realm.sites.containsKey(u.target) && realm.sites.get(u.target).structure.isBarrier())) return;
        int builders = Math.clamp(villagers.size() / 12, 2, 4);
        Site open = sites.stream().filter(s -> s.structure.isBarrier() && (!s.isReady || s.hp < s.most * .7)).findFirst().orElse(null);
        if (open != null) {
            give(new Order.Help(builders(open.x, open.y, builders), open.id));
            return;
        }
        if (thoughts % 4 != 0) return;
        if (radius == 0) {
            radius = Ring.bestRadius(realm, lord, centre);
            ring = new Ring(realm, centre, radius);
        }
        isWallOpen = gate(builders);
        if (isWallOpen || count(Structure.GATE) == 0) return;
        Price piece = Structure.WALL.price(lord.age);
        for (List<int[]> side : ring.sides) {
            List<int[]> part = part(side);
            if (part.isEmpty()) continue;
            isWallOpen = true;
            int count = part.size();
            while (count > 0 && !canSpare(new Price(0, piece.wood() * count + WOOD_FOR_TOWN, piece.gold() * count, piece.stone() * count))) count--;
            if (count < Math.min(part.size(), WALL_PART / 3)) return;
            int[] from = part.getFirst();
            int[] to = part.get(count - 1);
            give(new Order.Wall(builders(from[0], from[1], builders), from[0], from[1], to[0], to[1]));
            return;
        }
    }

    /** Builds the first gate that is missing. False if there is nothing to do. */
    private boolean gate(int builders) {
        boolean[] hasGate = new boolean[ring.sides.size()];
        for (int i = 0; i < hasGate.length; i += 2) hasGate[i] = ring.sides.get(i).stream().map(t -> realm.siteAt(t[0], t[1])).anyMatch(s -> s != null && s.owner == id && s.structure == Structure.GATE);
        if (hasGate[0] && hasGate[2] && hasGate[4] && hasGate[6]) return false;
        List<int[]> places = ring.gates(lord, centre);
        for (int i = 0; i < places.size(); i++) {
            int[] place = places.get(i);
            if (hasGate[2 * i] || place == null) continue;
            if (canSpare(Structure.GATE.price(lord.age))) give(new Order.Build(builders(place[0], place[1], builders), Structure.GATE, place[0], place[1]));
            return true;
        }
        return false;
    }

    /** The first tiles of this side that have no wall and are free. */
    private List<int[]> part(List<int[]> side) {
        List<int[]> part = new ArrayList<>();
        for (int[] tile : side) {
            boolean isFree = realm.siteAt(tile[0], tile[1]) == null && realm.obstacle(lord, Structure.WALL, tile[0], tile[1]) == null;
            if (isFree) part.add(tile);
            if (!isFree && !part.isEmpty() || part.size() == WALL_PART) break;
        }
        return part;
    }

    /** A tower stands in a corner of the wall, far from the other towers. Without a wall it stands in the town. */
    private void tower() {
        if (ring == null) {
            near(Structure.WATCH_TOWER, 9);
            return;
        }
        Site corner = null;
        double most = -1;
        for (List<int[]> side : ring.sides) {
            Site site = realm.siteAt(side.getFirst()[0], side.getFirst()[1]);
            if (site == null || site.owner != id || !site.isReady || site.structure != Structure.WALL) continue;
            double far = sites.stream().filter(s -> s.structure == Structure.WATCH_TOWER).mapToDouble(s -> Math.hypot(s.x - site.x, s.y - site.y)).min().orElse(0);
            if (far <= most) continue;
            most = far;
            corner = site;
        }
        if (corner == null) return;
        Price price = Structure.WATCH_TOWER.price(lord.age);
        if (saving == Price.FREE) saving = price;
        if (lord.canPay(price)) give(new Order.Build(builders(corner.x, corner.y, 2), Structure.WATCH_TOWER, corner.x, corner.y));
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
                if (node == null || node.growth != growth || !lord.known.has(x, y) || closed.contains(node.id)) continue;
                double way = .15 * Math.hypot((double) x - centre.x, (double) y - centre.y);
                double gap = way >= bestGap ? way : carry(node, places) + way;
                if (gap >= bestGap) continue;
                bestGap = gap;
                best = node;
            }
        }
        nearest.put(growth, best);
        return best;
    }

    private void work() {
        double[] wishes = {5, isWallOpen ? WOOD_WISH_FOR_WALL : 3.6, villagers.size() < 10 ? 0 : lord.age == Age.DARK ? 1.6 : lord.age.compareTo(Age.GUILDS) <= 0 ? 3.2 : 4, stoneWish()};
        for (int i = 0; i < 4; i++) if (lord.stock[i] > 600) wishes[i] *= .3;
        double[] workers = new double[4];
        for (Unit unit : villagers) if (unit.job != 0) workers[stuffOf(unit)]++;
        season(wishes, workers);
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

    /** Farms give nothing in the winter, so the farmers cut trees and dig. In the spring some of them go back. */
    private void season(double[] wishes, double[] workers) {
        int food = Stuff.FOOD.ordinal();
        if (realm.skies.farm() == 0) {
            isWinter = true;
            // The farms that are there still count for the wish, so not everybody looks for food.
            if (nearest(Growth.BERRIES) == null) wishes[food] = 0;
            for (Unit unit : villagers) {
                if (unit.job == 0 || unit.jobGrowth != null || unit.task != Task.GATHER) continue;
                workers[food]--;
                employ(unit, wishes, workers);
            }
            return;
        }
        if (!isWinter) return;
        isWinter = false;
        double all = Arrays.stream(wishes).sum();
        for (Unit unit : villagers) {
            if (workers[food] >= villagers.size() * wishes[food] / all) return;
            if (unit.job == 0 || unit.jobGrowth == null || unit.jobGrowth.stuff == Stuff.FOOD || unit.task != Task.GATHER || unit.amount > 0) continue;
            int old = stuffOf(unit);
            if (!farm(unit)) return;
            workers[old]--;
            workers[food]++;
        }
    }

    private double stoneWish() {
        if (lord.age.compareTo(Age.GUILDS) >= 0 && count(Structure.CASTLE) == 0) return 1.6;
        return villagers.size() < 20 || level.towers == 0 ? 0 : .5;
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
        if (realm.skies.farm() == 0) return false;
        for (Site site : sites) {
            if (site.structure != Structure.FARM || !site.isReady || villagers.stream().anyMatch(u -> u.job == site.id)) continue;
            return give(new Order.Gather(List.of(unit.id), site.id)).ok();
        }
        return false;
    }

    // --- Soldiers

    private void train() {
        launch();
        if (soldiers.size() >= level.army) return;
        for (Site site : sites) {
            if (!site.isReady || !site.queue.isEmpty()) continue;
            Kind kind = switch (site.structure) {
                case BARRACKS -> thoughts % 3 != 0 ? best(Kind.HALBERDIER, Kind.SWORDSMAN, Kind.MILITIA) : best(Kind.HALBERDIER, Kind.SPEARMAN, Kind.MILITIA);
                case ARCHERY_RANGE -> best(Kind.GUNNER, Kind.CROSSBOWMAN, Kind.ARCHER);
                case STABLE -> number(Kind.SCOUT) == 0 ? Kind.SCOUT : best(Kind.ROYAL_KNIGHT, Kind.KNIGHT, number(Kind.SCOUT) < 5 ? Kind.SCOUT : null);
                case CASTLE -> best(Kind.ROYAL_GUARD);
                case CHURCH -> number(Kind.MONK) < MONKS ? best(Kind.MONK) : null;
                case SIEGE_WORKSHOP -> soldiers.stream().filter(u -> u.kind.isMachine()).count() < MACHINES ? best(Kind.CANNON, thoughts % 2 == 0 ? Kind.CATAPULT : Kind.RAM, Kind.RAM) : null;
                default -> site.structure == lord.folk.seat ? lord.folk.soldier : null;
            };
            if (kind == null) continue;
            // Before the next age, only some guards.
            if (lord.age == Age.DARK && soldiers.size() > 5) continue;
            // A town with few soldiers does not save for something else.
            boolean isWeak = lord.age != Age.DARK && soldiers.size() < level.army / 3;
            if (isWeak ? lord.canPay(kind.price) : canSpare(kind.price)) give(new Order.Train(site.id, kind));
        }
    }

    /** Ships for its docks, and carts for its market. */
    private void launch() {
        boolean canTrade = lord.age.compareTo(Age.GUILDS) >= 0 && traders.size() < level.traders;
        for (Site site : sites) {
            if (!site.isReady || !site.queue.isEmpty()) continue;
            Kind kind = null;
            if (site.structure == Structure.DOCK) {
                if (boats.size() < level.fishingBoats && realm.sea.shoal(lord, site.centreX(), site.centreY(), FISH_RANGE) != null) kind = Kind.FISHING_BOAT;
                else if (warships.size() < level.warships && soldiers.size() >= level.army / 3) kind = best(Kind.GALLEON, Kind.GALLEY);
                if (kind == null && canTrade && partner(Kind.MERCHANT_SHIP) != null) kind = Kind.MERCHANT_SHIP;
            } else if (site.structure == Structure.MARKET && canTrade && partner(Kind.CART) != null) kind = Kind.CART;
            if (kind != null && canSpare(kind.price)) give(new Order.Train(site.id, kind));
        }
    }

    /** The known market or dock of a town at peace that is nearest, or null. */
    private Site partner(Kind trader) {
        return realm.lords.stream().filter(l -> l != lord && !realm.isEnemy(id, l.id)).flatMap(l -> realm.census.sites(l.id).stream()).filter(s -> s.isReady && realm.knows(lord, s) && Caravans.isPlace(trader, s.structure))
                .min(Comparator.comparingDouble(s -> gap(s, centre.centreX(), centre.centreY()))).orElse(null);
    }

    /** Carts and merchant ships without work go to a friend, and boats go to the fish. */
    private void send() {
        for (Unit unit : traders) {
            Site partner = unit.task == Task.IDLE ? partner(unit.kind) : null;
            if (partner != null) give(new Order.Route(List.of(unit.id), partner.id));
        }
        Site dock = ready(Structure.DOCK);
        for (Unit boat : boats) {
            if (dock == null || boat.task != Task.IDLE) continue;
            Node fish = realm.sea.shoal(lord, dock.centreX(), dock.centreY(), FISH_RANGE);
            if (fish != null) give(new Order.Gather(List.of(boat.id), fish.id));
        }
    }

    /** Warships guard the harbour. When there are enough of them, they attack a dock that the town knows. */
    private void sail() {
        Site dock = ready(Structure.DOCK);
        if (dock == null || warships.isEmpty()) return;
        List<Unit> free = warships.stream().filter(u -> u.task == Task.IDLE).toList();
        if (free.isEmpty()) return;
        Unit danger = realm.census.near(dock.centreX(), dock.centreY(), SEA_GUARD + 4).stream().filter(u -> realm.isEnemy(id, u.owner) && u.kind.isShip() && realm.isVisible(id, u.x, u.y) && gap(u, dock) < SEA_GUARD)
                .min(Comparator.comparingDouble(u -> gap(u, dock))).orElse(null);
        if (danger != null) {
            give(new Order.Attack(ids(free), danger.id));
            return;
        }
        if (nextVoyage == 0) nextVoyage = level.firstAttack * 3 / 2;
        if (realm.ticks() >= nextVoyage && free.size() >= level.warships) {
            Site goal = enemySites().stream().filter(s -> s.structure == Structure.DOCK).min(Comparator.comparingDouble(s -> gap(s, dock.centreX(), dock.centreY()))).orElse(null);
            nextVoyage = realm.ticks() + level.ticksBetweenAttacks;
            if (goal != null) give(new Order.Attack(ids(free), goal.id));
            return;
        }
        List<Integer> far = free.stream().filter(u -> gap(u, dock) > ARRIVED).map(u -> u.id).toList();
        if (!far.isEmpty()) give(new Order.Move(far, dock.centreX(), dock.centreY()));
    }

    /** Each tower gets as many guards as the town wants towers. */
    private void guard() {
        for (Site site : sites) {
            if (site.structure != Structure.WATCH_TOWER || !site.isReady || site.guards.size() >= Math.max(1, level.towers)) continue;
            if (soldiers.stream().anyMatch(u -> u.task == Task.ENTER && u.target == site.id)) continue;
            soldiers.stream().filter(u -> u.kind.canGuard() && u.task == Task.IDLE && !wave.contains(u.id))
                    .min(Comparator.comparingDouble(u -> (u.kind.reach > 0 ? 0 : 1000) + gap(u, site))).ifPresent(u -> give(new Order.Enter(List.of(u.id), site.id)));
        }
    }

    /** True if the town can pay this and still has what it saves. */
    private boolean canSpare(Price price) {
        for (Stuff stuff : Stuff.values()) {
            if (price.of(stuff) > 0 && lord.stock[stuff.ordinal()] - saving.of(stuff) < price.of(stuff)) return false;
        }
        return true;
    }

    private long number(Kind kind) {
        return soldiers.stream().filter(u -> u.kind == kind).count();
    }

    /** The first of these that this age has, or null. */
    private Kind best(Kind... kinds) {
        return Arrays.stream(kinds).filter(k -> k != null && k.age.compareTo(lord.age) <= 0).findFirst().orElse(null);
    }

    // --- Heroes, blacksmith and market

    private void heroes() {
        if (ready(Structure.HERO_HALL) == null) return;
        if (lord.age != Age.DARK && canSpare(Fortune.CHEST) && lord.stock[Stuff.GOLD.ordinal()] > saving.gold() + 2 * Fortune.CHEST.gold()) give(new Order.OpenChest(false));
        if (lord.gems >= Fortune.ROYAL_CHEST) give(new Order.OpenChest(true));
        if (lord.heroesOut() < lord.age.heroes) {
            lord.heroes.stream().filter(h -> h.unit == 0 && h.readyAt <= realm.ticks()).max(Comparator.comparingInt(Rival::worth)).ifPresent(h -> give(new Order.Summon(h.champion)));
        }
        duel();
        // A power can defeat a boss, and its chest can bring a new hero.
        for (Hero hero : List.copyOf(lord.heroes)) {
            Unit unit = realm.units.get(hero.unit);
            if (unit == null) continue;
            Gear better = lord.bag.stream().filter(g -> !hero.gear.containsKey(g.slot()) || hero.gear.get(g.slot()).power() < g.power()).findFirst().orElse(null);
            if (better != null) give(new Order.Equip(hero.champion, better.id()));
            if (realm.powers.isWorth(hero)) give(new Order.UsePower(hero.champion));
            if (unit.task == Task.IDLE && !wave.contains(unit.id) && dangers.isEmpty() && unit.hp > unit.maxHp() * .7) fetch(unit);
        }
        if (lord.bag.size() > MOST_THINGS) give(new Order.SellGear(lord.bag.stream().min(Comparator.comparingInt(Gear::power)).orElseThrow().id()));
    }

    /** The computers fight each other for the ranking. Only the player decides when the player fights. */
    private void duel() {
        Hero hero = Arena.champion(lord);
        if (lord.duel != null || hero == null || hero.unit == Hero.AWAY) return;
        realm.lords.stream().filter(l -> l != lord && l.id != Realm.PLAYER && !l.isFallen && lord.ringAt[l.id] <= realm.ticks() && World.hears(realm, id, l.id) && Arena.champion(l) != null).findFirst()
                .ifPresent(l -> give(new Order.Challenge(l.id, 0, hero.champion)));
    }

    private static int worth(Hero hero) {
        return hero.hp() + 10 * hero.attack();
    }

    /** Sends a hero to the nearest chest that the town knows. */
    private void fetch(Unit unit) {
        realm.census.nodes(Growth.CHEST).stream().filter(n -> lord.known.has(n.x, n.y) && !closed.contains(n.id))
                .filter(n -> Math.hypot(n.x - centre.x, n.y - centre.y) < CHEST_RANGE)
                .min(Comparator.comparingDouble(n -> Math.hypot(n.x - unit.x, n.y - unit.y)))
                .ifPresent(n -> {
                    closed.add(n.id);
                    give(new Order.Move(List.of(unit.id), n.x + .5, n.y + .5));
                });
    }

    /**
     * The town center comes first, then the building with the lowest level. It uses only what the town does not need for something else.
     * The army comes before the levels of the other buildings.
     * In the last age the monument comes before the levels. The town saves for both, so that it sells and buys on the market.
     */
    private void improve() {
        if (villagers.size() < level.villagersForAge - 2) return;
        if (lord.age.isLast() && count(Structure.MONUMENT) == 0) {
            if (saving == Price.FREE) saving = Structure.MONUMENT.price;
            return;
        }
        if (realm.upgrades.obstacle(lord, centre) == null) {
            Price price = Upgrades.price(centre, lord.age);
            if (canSpare(price)) give(new Order.Improve(List.of(centre.id)));
            else if (saving == Price.FREE) saving = price;
            return;
        }
        if (thoughts % THOUGHTS_FOR_LEVEL != 0 || lord.age.compareTo(Age.GUILDS) < 0 || soldiers.size() < level.army * 2 / 3) return;
        sites.stream().filter(s -> s != centre && realm.upgrades.obstacle(lord, s) == null).min(Comparator.comparingInt(s -> s.level))
                .filter(s -> canSpare(Upgrades.price(s, lord.age))).ifPresent(s -> give(new Order.Improve(List.of(s.id))));
    }

    private void craft() {
        Site smith = ready(Structure.BLACKSMITH);
        if (smith == null || !smith.queue.isEmpty()) return;
        for (Craft craft : Craft.values()) {
            int level = lord.craft(craft) + 1;
            if (level > Craft.LEVELS || Craft.age(level).compareTo(lord.age) > 0 || !canSpare(craft.price(level))) continue;
            give(new Order.Research(smith.id, craft));
            return;
        }
    }

    /** Sells what it has too much of, and buys what it needs for the thing that it saves for. */
    private void trade() {
        if (ready(Structure.MARKET) == null || thoughts % 4 != 0) return;
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        for (Stuff stuff : List.of(Stuff.FOOD, Stuff.WOOD, Stuff.STONE)) {
            double left = lord.stock[stuff.ordinal()] - saving.of(stuff);
            if (left > SURPLUS && gold < saving.gold() + SURPLUS) give(new Order.Trade(stuff, true));
            else if (left < 0 && gold > saving.gold() + 200) give(new Order.Trade(stuff, false));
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
                if (gap >= bestGap || lord.known.has(x, y) || realm.isWorld() && Math.hypot((double) x - centre.x, (double) y - centre.y) > World.AROUND || closed.contains(-tile)) continue;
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
            if (wave.contains(soldier.id) || soldier.task == Task.FIGHT || soldier.lostUntil > realm.ticks()) continue;
            Unit danger = dangers.stream().min(Comparator.comparingDouble(d -> Math.hypot(d.x - soldier.x, d.y - soldier.y))).orElseThrow();
            if (Math.hypot(danger.x - soldier.x, danger.y - soldier.y) >= 45) continue;
            if (soldier.kind.reach == 0 && Boss.of(danger.kind) == null && isBehindWall(danger)) waitFor(soldier, danger);
            else give(new Order.Attack(List.of(soldier.id), danger.id));
        }
    }

    /** True if the wall is complete and this enemy is still outside of it. */
    private boolean isBehindWall(Unit enemy) {
        return ring != null && !isWallOpen && far(enemy) > radius;
    }

    private double far(Unit unit) {
        return Math.max(Math.abs(unit.x - centre.centreX()), Math.abs(unit.y - centre.centreY()));
    }

    /** Only archers shoot over the wall. The others do not go out one by one: they stand behind it, where the enemy will come in. */
    private void waitFor(Unit soldier, Unit enemy) {
        double part = (radius - 3) / far(enemy);
        double x = centre.centreX() + (enemy.x - centre.centreX()) * part;
        double y = centre.centreY() + (enemy.y - centre.centreY()) * part;
        if (soldier.task == Task.IDLE && Math.hypot(x - soldier.x, y - soldier.y) > ARRIVED / 2) give(new Order.Move(List.of(soldier.id), x, y));
    }

    /** Nobody starts an attack against a town in a ring of light, also not against its buildings outside. */
    private boolean isWarded(int owner) {
        return owner == Realm.PLAYER && realm.ward != null;
    }

    private List<Site> enemySites() {
        return realm.lords.stream().filter(l -> realm.isEnemy(id, l.id) && !isWarded(l.id) && !l.isFallen && World.hears(realm, id, l.id)).flatMap(l -> realm.census.sites(l.id).stream()).filter(s -> s.structure != Structure.SPIKES && realm.knows(lord, s)).toList();
    }

    // --- Help for a friend

    /** Answers the towns that ask for help against a boss. */
    private void answer() {
        for (Lord other : realm.lords) {
            if (other == lord || other.isFallen) continue;
            Bond.Call call = realm.bond(id, other.id).call;
            if (call == null || call.from() == id || call.isYes() != null || realm.ticks() - call.since() < THINKING) continue;
            boolean isAlly = realm.envoys.standsWith(id, other.id);
            List<Unit> army = soldiers.stream().filter(u -> u.kind != Kind.SCOUT && u.kind != Kind.RAM && !wave.contains(u.id)).toList();
            String reason = !isAlly && realm.bond(id, other.id).trust(id) + level.temper < TRUST_FOR_HELP ? "They do not trust you enough. Gifts and trade help."
                    : !dangers.isEmpty() ? "They defend their own town." : !wave.isEmpty() ? "Their army is away." : army.size() < HELPERS ? "Their army is too small." : null;
            if (!give(new Order.AnswerCall(other.id, reason == null, reason)).ok() || reason != null) continue;
            // An ally sends more of its army than others.
            wave.addAll(ids(army.subList(army.size() / (isAlly ? 5 : 2), army.size())));
            waveSize = wave.size();
            prey = call.boss();
            friend = other.id;
            preySince = realm.ticks();
            isHunt = false;
        }
    }

    /** The army goes near the boss, waits for the friend, and fights with it. Everybody hears where a boss lives, and the friend tells when the fight starts. */
    private void hunt() {
        Unit boss = realm.units.get(prey);
        boolean isLate = !isHunt && realm.ticks() - preySince > MUSTER_TICKS;
        if (boss == null || isLate || realm.isEnemy(id, friend) || wave.size() < waveSize * .3) {
            if (!wave.isEmpty()) give(new Order.Move(List.copyOf(wave), centre.centreX(), centre.y + 6));
            wave.clear();
            prey = 0;
            return;
        }
        List<Unit> army = wave.stream().map(realm.units::get).toList();
        if (boss.part(friend) > 0) isHunt = true;
        if (isHunt) {
            for (Unit unit : army) {
                if (unit.task == Task.FIGHT && realm.units.containsKey(unit.target)) continue;
                if (!realm.isVisible(id, boss.x, boss.y) || !give(new Order.Attack(List.of(unit.id), boss.id)).ok()) give(new Order.March(List.of(unit.id), boss.homeX, boss.homeY));
            }
            return;
        }
        double gap = Math.hypot(centre.centreX() - boss.homeX, centre.centreY() - boss.homeY);
        double x = boss.homeX + (centre.centreX() - boss.homeX) * MUSTER / gap;
        double y = boss.homeY + (centre.centreY() - boss.homeY) * MUSTER / gap;
        // Trees or water can be in this place. Who stands not far from the boss is near enough.
        List<Unit> far = army.stream().filter(u -> Math.hypot(u.x - x, u.y - y) > MUSTERED && (u.task != Task.IDLE || Math.hypot(u.x - boss.x, u.y - boss.y) > 1.6 * MUSTER)).toList();
        if (far.size() < army.size() * .4) realm.envoys.arrive(lord, friend);
        List<Integer> idle = far.stream().filter(u -> u.task == Task.IDLE).map(u -> u.id).toList();
        // Who marches attacks all enemies on the way, and near the boss this wakes it too early.
        List<Integer> near = far.stream().filter(u -> Math.hypot(u.x - boss.x, u.y - boss.y) < 2 * MUSTER && (u.isMarching || u.task == Task.IDLE || u.target == boss.id)).map(u -> u.id).toList();
        if (!near.isEmpty()) give(new Order.Move(near, x, y));
        List<Integer> others = idle.stream().filter(u -> !near.contains(u)).toList();
        if (!others.isEmpty()) give(new Order.March(others, x, y));
    }

    private void attack() {
        wave.removeIf(u -> !realm.units.containsKey(u));
        if (prey != 0) {
            hunt();
            return;
        }
        if (wave.isEmpty()) {
            List<Unit> home = soldiers.stream().filter(u -> u.kind != Kind.SCOUT || soldiers.stream().filter(s -> s.kind == Kind.SCOUT).count() > 1).toList();
            int need = Math.min(level.army * 3 / 4, level.firstWave + waves * level.firstWave / 3);
            if (!dangers.isEmpty()) return;
            Site goal = realm.ticks() < nextWave || home.size() < need ? null : nearestTown(centre.centreX(), centre.centreY());
            boolean isCamp = goal == null;
            // Bandits are for the time between two attacks, or for a town that knows no other town.
            if (isCamp && home.size() >= CAMP_ARMY && (realm.ticks() < nextWave || enemySites().isEmpty())) goal = nearestCamp();
            // Nobody marches below the red moon.
            if (goal == null || !isCamp && realm.siege.isNight()) return;
            // Some stay and guard the town.
            wave.addAll(ids(home.subList(home.size() / 6, home.size())));
            waveSize = wave.size();
            if (!isCamp) waves++;
            march(goal);
            return;
        }
        List<Unit> army = wave.stream().map(realm.units::get).toList();
        Unit first = army.getFirst();
        Site goal = realm.sites.get(waveGoal);
        if (goal == null && isAtCamp) goal = nextTent(first);
        else if (goal == null || goal.owner >= 0 && (realm.lords.get(goal.owner).isFallen || !realm.isEnemy(id, goal.owner) || isWarded(goal.owner))) goal = nearestTown(first.x, first.y);
        if (goal == null || wave.size() < waveSize * .3) {
            nextWave = isAtCamp ? nextWave : realm.ticks() + level.ticksBetweenAttacks;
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
            Unit enemy = realm.census.near(unit.x, unit.y, 5).stream().filter(u -> realm.isEnemy(id, u.owner) && u.kind.isSoldier() && !u.kind.isStory() && !u.kind.isShip() && !realm.isWarded(id, u.x, u.y) && realm.isVisible(id, u.x, u.y))
                    .min(Comparator.comparingDouble(u -> Math.hypot(u.x - unit.x, u.y - unit.y))).orElse(null);
            if (enemy != null) give(new Order.Attack(List.of(unit.id), enemy.id));
            else if (unit.task != Task.IDLE) continue;
            else if (gap(unit, goal) < ARRIVED) give(new Order.Attack(List.of(unit.id), goal.id));
            else give(new Order.March(List.of(unit.id), goal.centreX(), goal.y + goal.structure.size + 1));
        }
    }

    private void march(Site goal) {
        waveGoal = goal.id;
        isAtCamp = goal.structure == Structure.TENT;
        give(new Order.March(wave, goal.centreX(), goal.y + goal.structure.size + 1));
    }

    /** The nearest tent that it knows, if it is not too far. */
    private Site nearestCamp() {
        return tents().filter(s -> gap(s, centre.centreX(), centre.centreY()) < CAMP_RANGE).min(Comparator.comparingDouble(s -> gap(s, centre.centreX(), centre.centreY()))).orElse(null);
    }

    private Site nextTent(Unit unit) {
        return tents().filter(s -> gap(s, unit.x, unit.y) < 2 * ARRIVED).findFirst().orElse(null);
    }

    private Stream<Site> tents() {
        return realm.census.sites(Realm.WILD).stream().filter(s -> s.structure == Structure.TENT && realm.knows(lord, s));
    }

    private static double gap(Site site, double x, double y) {
        return Math.hypot(site.centreX() - x, site.centreY() - y);
    }

    /** The nearest town center that it knows, or else the nearest building. */
    private Site nearestTown(double x, double y) {
        return enemySites().stream().min(Comparator.comparingDouble(s -> Math.hypot(s.centreX() - x, s.centreY() - y) + (s.structure == Structure.TOWN_CENTER ? 0 : s.structure.isBarrier() ? 5000 : 1000))).orElse(null);
    }
}
