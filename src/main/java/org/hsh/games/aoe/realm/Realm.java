package org.hsh.games.aoe.realm;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The complete medieval game: the land, all units and all buildings. It has no threads, no clock and no output, and all
 * chance comes from {@code random}, so the same seed and the same orders give the same game.
 */
public final class Realm implements Serializable {
    private static final long serialVersionUID = 1;

    /** Tiles on each side of a normal map, and of the small valley without rivals. */
    public static final int SIZE = 240;
    public static final int SMALL = 96;
    public static final int MAX_RIVALS = 3;
    public static final int TICKS_PER_SECOND = 10;
    public static final int PLAYER = 0;
    /** Owner of the animals and the bandits. */
    public static final int WILD = -1;
    public static final int MAX_PEOPLE = 100;
    /** Ticks between two looks at what each player sees. */
    private static final int SIGHT_TICKS = 5;

    /** An arrow in the air, for the page. */
    public record Shot(int tick, double fromX, double fromY, double toX, double toY) implements Serializable {
    }

    /** A unit that fell, for the page. */
    public record Fallen(int tick, int id, Kind kind, int owner, double x, double y) implements Serializable {
    }

    /** The map has this many tiles on each side. */
    int size;
    final Random random;
    final Terrain[] land;
    final Map<Integer, Unit> units = new LinkedHashMap<>();
    final Map<Integer, Site> sites = new LinkedHashMap<>();
    final Map<Integer, Node> nodes = new LinkedHashMap<>();
    final List<Lord> lords = new ArrayList<>();
    /** The computer players. Rival 1 thinks for lord 1. */
    List<Rival> rivals = new ArrayList<>();
    final List<Shot> shots = new ArrayList<>();
    final List<Fallen> fallen = new ArrayList<>();
    /** Nodes that are gone, with the revision of the moment. */
    final Map<Integer, Long> gone = new LinkedHashMap<>();
    long revision = 1;
    private final int[] nodeAt;
    private final int[] siteAt;
    private int nextId = 1;
    private int tick;

    private transient Paths paths;
    private transient int[] crowd;
    private transient Labour labour;
    private transient Battle battle;

    /** A small valley without rivals. */
    public Realm(long seed) {
        this(seed, SMALL, 0, Level.NORMAL);
    }

    public Realm(long seed, int size, int rivals, Level level) {
        if (rivals < 0 || rivals > MAX_RIVALS) throw new IllegalArgumentException("Rivals " + rivals);
        random = new Random(seed);
        this.size = size;
        land = new Terrain[size * size];
        nodeAt = new int[size * size];
        siteAt = new int[size * size];
        for (int id = PLAYER; id <= rivals; id++) lords.add(new Lord(id, size * size));
        for (int id = 1; id <= rivals; id++) this.rivals.add(new Rival(id, level));
        prepare();
        new MapMaker(this).make();
        look();
    }

    private void prepare() {
        paths = new Paths(this);
        crowd = new int[size * size];
        labour = new Labour(this);
        battle = new Battle(this);
    }

    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        // The first version had one size and no rivals.
        if (size == 0) size = (int) Math.sqrt(land.length);
        if (rivals == null) rivals = new ArrayList<>();
        for (Lord lord : lords) {
            if (lord.seen != null) continue;
            lord.seen = new LinkedHashSet<>();
            for (Site site : sites.values()) if (touches(lord.explored, site, size)) lord.seen.add(site.id);
        }
        prepare();
    }

    public int ticks() {
        return tick;
    }

    /** Moves the game one tick, a tenth of a second at normal speed. */
    public void advance() {
        tick++;
        shots.removeIf(s -> tick - s.tick > TICKS_PER_SECOND);
        fallen.removeIf(f -> tick - f.tick > 5 * TICKS_PER_SECOND);
        for (Rival rival : rivals) rival.think(this);
        for (Unit unit : new ArrayList<>(units.values())) {
            if (unit.hp > 0) act(unit);
        }
        for (Site site : new ArrayList<>(sites.values())) {
            if (!site.isReady || site.hp <= 0) continue;
            if (!site.queue.isEmpty()) train(site);
            if (site.structure.arrows() > 0) battle.guard(site);
        }
        if (tick % SIGHT_TICKS == 0) look();
        if (tick % TICKS_PER_SECOND != 0) return;
        lords.forEach(this::checkTown);
        checkGoal(lords.getFirst());
    }

    private void act(Unit unit) {
        if (unit.wait > 0) unit.wait--;
        switch (unit.task) {
            case IDLE -> battle.watch(unit);
            case MOVE -> {
                if (unit.isMarching && battle.meets(unit)) return;
                if (walk(unit)) unit.rest();
            }
            case GATHER -> labour.gather(unit);
            case CARRY -> labour.carry(unit);
            case BUILD -> labour.build(unit);
            case FIGHT -> battle.fight(unit);
        }
    }

    public Reply execute(int player, Order order) {
        Lord lord = lords.get(player);
        return lord.isFallen ? Reply.no("Your town has fallen.") : new Orders(this, lord, labour).execute(order);
    }

    // --- The land

    Terrain terrain(int x, int y) {
        return land[y * size + x];
    }

    boolean isInside(int x, int y) {
        return x >= 0 && y >= 0 && x < size && y < size;
    }

    /** A unit can stand here. */
    boolean isOpen(int x, int y) {
        if (!isInside(x, y)) return false;
        int tile = y * size + x;
        if (!land[tile].isOpen) return false;
        if (nodeAt[tile] != 0 && nodes.get(nodeAt[tile]).growth.blocks) return false;
        return siteAt[tile] == 0 || sites.get(siteAt[tile]).structure == Structure.FARM;
    }

    /** Null if a building of this size can stand here, or the reason why not. */
    String obstacle(Lord lord, Structure structure, int x, int y) {
        for (int ty = y; ty < y + structure.size; ty++) {
            for (int tx = x; tx < x + structure.size; tx++) {
                if (!isInside(tx, ty)) return "That is outside the map.";
                int tile = ty * size + tx;
                if (!lord.explored[tile]) return "Explore this place first.";
                if (!land[tile].canBuild) return "The ground is too wet here.";
                if (nodeAt[tile] != 0 || siteAt[tile] != 0) return "Something is in the way.";
            }
        }
        return null;
    }

    /** The nearest tile where a unit can stand, with nothing else on it. */
    int freeTile(int x, int y) {
        for (int radius = 0; radius < size; radius++) {
            for (int ty = y - radius; ty <= y + radius; ty++) {
                for (int tx = x - radius; tx <= x + radius; tx++) {
                    if (Math.max(Math.abs(tx - x), Math.abs(ty - y)) == radius && isOpen(tx, ty)) return ty * size + tx;
                }
            }
        }
        return y * size + x;
    }

    Node grow(Growth growth, int x, int y) {
        Node node = new Node(nextId++, growth, x, y);
        node.revision = ++revision;
        nodes.put(node.id, node);
        nodeAt[y * size + x] = node.id;
        return node;
    }

    /** An animal becomes meat on the nearest tile without a different thing. */
    Node growNear(Growth growth, double x, double y) {
        for (int radius = 0; radius < 8; radius++) {
            for (int ty = (int) y - radius; ty <= y + radius; ty++) {
                for (int tx = (int) x - radius; tx <= x + radius; tx++) {
                    if (isOpen(tx, ty) && nodeAt[ty * size + tx] == 0 && siteAt[ty * size + tx] == 0) return grow(growth, tx, ty);
                }
            }
        }
        return null;
    }

    /** Null if this tile has no tree, bush or mine. */
    Node nodeAt(int x, int y) {
        return isInside(x, y) ? nodes.get(nodeAt[y * size + x]) : null;
    }

    /** Null if this tile has no building. */
    Site siteAt(int x, int y) {
        return isInside(x, y) ? sites.get(siteAt[y * size + x]) : null;
    }

    void take(Node node) {
        node.revision = ++revision;
        if (--node.amount > 0) return;
        nodes.remove(node.id);
        nodeAt[node.y * size + node.x] = 0;
        gone.put(node.id, revision);
    }

    // --- Units and buildings

    Unit add(int owner, Kind kind, double x, double y) {
        Unit unit = new Unit(nextId++, owner, kind, x, y);
        units.put(unit.id, unit);
        return unit;
    }

    /** A new building. */
    Site place(int owner, Structure structure, int x, int y) {
        Site site = new Site(nextId++, owner, structure, x, y);
        sites.put(site.id, site);
        for (int ty = y; ty < y + structure.size; ty++) {
            for (int tx = x; tx < x + structure.size; tx++) siteAt[ty * size + tx] = site.id;
        }
        return site;
    }

    /** A building that is complete at once. */
    Site raise(int owner, Structure structure, int x, int y) {
        Site site = place(owner, structure, x, y);
        site.finish();
        return site;
    }

    void remove(Site site) {
        site.hp = 0;
        sites.remove(site.id);
        for (Lord lord : lords) lord.seen.remove(site.id);
        for (int ty = site.y; ty < site.y + site.structure.size; ty++) {
            for (int tx = site.x; tx < site.x + site.structure.size; tx++) siteAt[ty * size + tx] = 0;
        }
    }

    void remove(Unit unit) {
        unit.hp = 0;
        units.remove(unit.id);
        fallen.add(new Fallen(tick, unit.id, unit.kind, unit.owner, unit.x, unit.y));
    }

    int people(int owner) {
        return (int) units.values().stream().filter(u -> u.owner == owner).count();
    }

    int room(int owner) {
        return Math.min(MAX_PEOPLE, sites.values().stream().filter(s -> s.owner == owner && s.isReady).mapToInt(s -> s.structure.room).sum());
    }

    private void train(Site site) {
        Lord lord = lords.get(site.owner);
        Site.Item item = site.queue.getFirst();
        // The place is counted at the start and not at the end, so nobody loses a unit that is almost ready.
        if (site.progress == 0 && item.kind() != null) {
            long started = sites.values().stream().filter(s -> s.owner == site.owner && s.progress > 0 && s.queue.getFirst().kind() != null).count();
            boolean isFull = people(site.owner) + started >= room(site.owner);
            if (isFull && !site.isWaitingForRoom) lord.tell(Notice.Tone.ALARM, "Build more houses.", site.centreX(), site.centreY());
            site.isWaitingForRoom = isFull;
            if (isFull) return;
        }
        if (++site.progress < item.ticks()) return;
        site.queue.removeFirst();
        site.progress = 0;
        if (item.age() != null) {
            lord.age = item.age();
            lord.tell(Notice.Tone.GOOD, "You are now in the " + lord.age.label + ".", site.centreX(), site.centreY());
            for (Lord other : lords) if (other != lord && !other.isFallen) other.tell(Notice.Tone.NEWS, lord.name() + " is now in the " + lord.age.label + ".", -1, -1);
            return;
        }
        boolean hasRally = site.rallyX >= 0;
        double aimX = hasRally ? site.rallyX : site.centreX();
        double aimY = hasRally ? site.rallyY : site.y + site.structure.size + 1;
        int tile = doorTo(site, aimX, aimY);
        Unit unit = add(site.owner, item.kind(), tile % size + .5, tile / size + .5);
        Node node = nodes.get(site.rallyNode);
        if (hasRally && unit.kind == Kind.VILLAGER && site.rallyNode != 0) labour.sendTo(unit, node, site.rallyX, site.rallyY);
        else if (hasRally) send(List.of(unit), aimX, aimY);
        else send(List.of(unit), unit.x, unit.y);
    }

    /** The open tile beside the building that is nearest to a point. */
    private int doorTo(Site site, double x, double y) {
        int best = -1;
        double bestGap = Double.MAX_VALUE;
        for (int ty = site.y - 1; ty <= site.y + site.structure.size; ty++) {
            for (int tx = site.x - 1; tx <= site.x + site.structure.size; tx++) {
                if (site.covers(tx, ty) || !isOpen(tx, ty)) continue;
                double gap = Math.hypot(tx + .5 - x, ty + .5 - y);
                if (gap < bestGap) {
                    bestGap = gap;
                    best = ty * size + tx;
                }
            }
        }
        return best >= 0 ? best : freeTile(site.x, site.y);
    }

    // --- Walking

    /** Number of units that stand on each tile or go there. */
    private int[] crowd(Unit except) {
        Arrays.fill(crowd, 0);
        for (Unit unit : units.values()) {
            if (unit == except) continue;
            crowd[unit.way == null || unit.way.length == 0 ? unit.tileY() * size + unit.tileX() : unit.way[unit.way.length - 1]]++;
        }
        return crowd;
    }

    /** Starts the way to a tile beside the area. False if there is none. */
    boolean route(Unit unit, int x, int y, int size, int reach) {
        unit.way = paths.find(unit.x, unit.y, new Paths.Goal(x, y, x + size - 1, y + size - 1, reach), crowd(unit), false);
        unit.step = 0;
        return unit.way != null;
    }

    /** Starts the way to a point, or to the nearest place that the unit can reach. */
    void routeNear(Unit unit, int x, int y) {
        unit.way = paths.find(unit.x, unit.y, new Paths.Goal(x, y, x, y, 0), null, true);
        unit.step = 0;
    }

    /** Moves a group. Each unit gets its own tile near the point. */
    void send(List<Unit> group, double x, double y) {
        int cx = Math.clamp((int) x, 0, size - 1);
        int cy = Math.clamp((int) y, 0, size - 1);
        boolean[] used = new boolean[size * size];
        for (Unit unit : units.values()) {
            if (unit.task == Task.IDLE && !group.contains(unit)) used[unit.tileY() * size + unit.tileX()] = true;
        }
        for (Unit unit : group) {
            int tile = place(cx, cy, used);
            unit.rest();
            unit.job = 0;
            unit.task = Task.MOVE;
            routeNear(unit, tile % size, tile / size);
            unit.homeX = tile % size + .5;
            unit.homeY = tile / size + .5;
        }
    }

    private int place(int x, int y, boolean[] used) {
        for (int radius = 0; radius < 12; radius++) {
            for (int ty = y - radius; ty <= y + radius; ty++) {
                for (int tx = x - radius; tx <= x + radius; tx++) {
                    if (Math.max(Math.abs(tx - x), Math.abs(ty - y)) != radius || !isOpen(tx, ty) || used[ty * size + tx]) continue;
                    used[ty * size + tx] = true;
                    return ty * size + tx;
                }
            }
        }
        return y * size + x;
    }

    /** Sends everybody away from the ground of a new building. Who has bushes on all sides makes one large step. */
    void clear(Site site) {
        for (Unit unit : units.values()) {
            if (!site.covers(unit.tileX(), unit.tileY())) continue;
            int end = unit.way == null || unit.way.length == 0 ? -1 : unit.way[unit.way.length - 1];
            // Who only walks across this ground leaves it without help.
            if (end >= 0 && !site.covers(end % size, end / size)) continue;
            int tile = freeTile(unit.tileX(), unit.tileY());
            routeNear(unit, tile % size, tile / size);
            if (unit.way.length == 0) {
                unit.x = tile % size + .5;
                unit.y = tile / size + .5;
                unit.stand();
            } else if (unit.task == Task.IDLE) unit.task = Task.MOVE;
            else if (unit.task == Task.BUILD) unit.stand();
        }
    }

    /** One step on the way. True at the end of it. */
    boolean walk(Unit unit) {
        if (unit.way == null || unit.step >= unit.way.length) {
            unit.stand();
            return true;
        }
        double left = unit.kind.speed * (land[unit.tileY() * size + unit.tileX()] == Terrain.FORD ? .6 : 1);
        while (left > 0 && unit.step < unit.way.length) {
            int tile = unit.way[unit.step];
            double dx = tile % size + .5 - unit.x;
            double dy = tile / size + .5 - unit.y;
            double gap = Math.hypot(dx, dy);
            double part = gap <= left ? 1 : left / gap;
            double x = unit.x + dx * part;
            double y = unit.y + dy * part;
            boolean isNewTile = (int) x != unit.tileX() || (int) y != unit.tileY();
            if (isNewTile && !isOpen((int) x, (int) y) && isOpen(unit.tileX(), unit.tileY())) {
                // Somebody built here after the unit started.
                int end = unit.way[unit.way.length - 1];
                routeNear(unit, end % size, end / size);
                return false;
            }
            unit.x = x;
            unit.y = y;
            left -= gap;
            if (part == 1) unit.step++;
        }
        if (unit.step < unit.way.length) return false;
        unit.stand();
        return true;
    }

    /** Distance from a unit to the edge of an area. */
    static double gap(Unit unit, int x, int y, int size) {
        double dx = Math.max(Math.max(x - unit.x, unit.x - x - size), 0);
        double dy = Math.max(Math.max(y - unit.y, unit.y - y - size), 0);
        return Math.hypot(dx, dy);
    }

    // --- Sight and goals

    private void look() {
        for (Lord lord : lords) {
            boolean[] visible = new boolean[size * size];
            boolean isNew = false;
            for (Unit unit : units.values()) {
                if (unit.owner == lord.id) isNew |= see(lord, visible, unit.x, unit.y, unit.kind.sight);
            }
            for (Site site : sites.values()) {
                if (site.owner == lord.id) isNew |= see(lord, visible, site.centreX(), site.centreY(), site.isReady ? site.structure.sight : 2);
            }
            lord.visible = visible;
            for (Site site : sites.values()) if (site.owner != lord.id && !lord.seen.contains(site.id) && touches(visible, site, size)) lord.seen.add(site.id);
            if (isNew) lord.exploredRevision = ++revision;
        }
    }

    private boolean see(Lord lord, boolean[] visible, double x, double y, int radius) {
        boolean isNew = false;
        for (int ty = Math.max(0, (int) y - radius); ty <= Math.min(size - 1, y + radius); ty++) {
            for (int tx = Math.max(0, (int) x - radius); tx <= Math.min(size - 1, x + radius); tx++) {
                if (Math.hypot(tx + .5 - x, ty + .5 - y) > radius + .3) continue;
                int tile = ty * size + tx;
                visible[tile] = true;
                if (lord.explored[tile]) continue;
                lord.explored[tile] = true;
                isNew = true;
                Node node = nodes.get(nodeAt[tile]);
                if (node != null) node.revision = ++revision;
            }
        }
        return isNew;
    }

    boolean isVisible(int player, double x, double y) {
        return isInside((int) x, (int) y) && lords.get(player).visible[(int) y * size + (int) x];
    }

    /** Who loses the last town center loses the game: the people leave, and the buildings burn down. */
    private void checkTown(Lord lord) {
        if (lord.isFallen) {
            for (Site site : List.copyOf(sites.values())) {
                if (site.owner == lord.id && (site.hp -= site.structure.hp * .05) <= 0) remove(site);
            }
            return;
        }
        if (sites.values().stream().anyMatch(s -> s.owner == lord.id && s.isReady && s.structure == Structure.TOWN_CENTER)) return;
        lord.isFallen = true;
        units.values().removeIf(u -> u.owner == lord.id);
        for (Site site : sites.values()) if (site.owner == lord.id) site.queue.clear();
        for (Lord other : lords) {
            other.tell(other == lord ? Notice.Tone.ALARM : Notice.Tone.GOOD, other == lord ? "Your town has fallen." : lord.name() + " has fallen.", -1, -1);
        }
    }

    /** Rivals that still have a town. */
    int rivalsLeft(Lord lord) {
        return (int) lords.stream().filter(l -> l != lord && !l.isFallen).count();
    }

    /** What the units and the buildings of a town cost, divided by 10. */
    int score(Lord lord) {
        double sum = lord.age.price.sum();
        for (Unit unit : units.values()) if (unit.owner == lord.id) sum += unit.kind.price.sum();
        for (Site site : sites.values()) if (site.owner == lord.id && site.isReady) sum += site.structure.price.sum();
        return (int) (sum / 10);
    }

    /** True if the player saw this building one time. It stays on the map, as a memory. */
    boolean knows(Lord lord, Site site) {
        return lord.seen.contains(site.id);
    }

    private static boolean touches(boolean[] tiles, Site site, int size) {
        for (int y = site.y; y < site.y + site.structure.size; y++) {
            for (int x = site.x; x < site.x + site.structure.size; x++) if (tiles[y * size + x]) return true;
        }
        return false;
    }

    private void checkGoal(Lord lord) {
        Goal[] goals = Goal.values();
        if (lord.goal >= goals.length || goals[lord.goal].done(this, lord) < goals[lord.goal].amount(this)) return;
        lord.goal++;
        // Without rivals there is nothing after the bandits.
        if (lord.goal < goals.length && goals[lord.goal].amount(this) == 0) lord.goal++;
        if (lord.goal == goals.length) lord.tell(Notice.Tone.GOOD, "The valley is yours.", -1, -1);
    }
}
