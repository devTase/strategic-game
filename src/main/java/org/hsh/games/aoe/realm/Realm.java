package org.hsh.games.aoe.realm;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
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
    public static final int HUGE = 320;
    public static final int MAX_RIVALS = 3;
    private static final int TOWNS = MAX_RIVALS + 1;
    public static final int TICKS_PER_SECOND = 10;
    public static final int PLAYER = 0;
    /** Owner of the animals and the bandits. */
    public static final int WILD = -1;
    /** Ticks between two new chests on the map. */
    private static final int CHEST_TICKS = 1500;
    /** One chest for this many tiles of the length of a side. */
    private static final int CHEST_TILES = 8;
    /** A hero who fell rests this long. */
    private static final int REST_TICKS = 900;
    /** Distance and strength of a church. A monk is the same for a smaller area. */
    private static final double CHURCH_RANGE = 9;
    private static final double MONK_RANGE = 5;
    private static final int HEAL = 2;
    /** Ships near an own dock get healthy again. */
    private static final double DOCK_RANGE = 6;
    /** A new fishing boat finds its first fish in this distance. */
    private static final int FISH_RANGE = 24;
    /** The place for a unit of a group is not farther away than this. */
    private static final int GROUP_RANGE = 12;
    /** Without the player the villagers do this part of their work, and only for so many seconds. */
    private static final double WORK_PART = 32;
    private static final int WORK_SECONDS = 8 * 3600;
    private static final int MAX_REST = 30 * 24 * 3600;
    /** A new soldier walks to its squad if the squad is not farther away than this. */
    private static final double SQUAD_WAY = 30;
    /** Ticks between two looks at what each player sees. */
    private static final int SIGHT_TICKS = 5;
    /** The first weather lasts so long. */
    private static final int FIRST_WEATHER = 900;
    /** The player finds the first egg in this chest at the latest. */
    private static final int CHEST_WITH_EGG = 2;
    /** The chance in percent for a piece of a treasure map in a chest. */
    private static final int PIECE_CHANCE = 40;
    /** Spikes make an enemy slower. */
    private static final double SPIKES = .5;
    /** The player knows the land around another town center up to this distance. */
    private static final int TOWN_NEWS = 13;

    /** An arrow, a stone or a ball in the air, for the page. {@code by} is null for a building, and {@code from} for a unit. */
    public record Shot(int tick, double fromX, double fromY, double toX, double toY, Kind by, Structure from) implements Serializable {
        Shot(int tick, double fromX, double fromY, double toX, double toY, Kind by) {
            this(tick, fromX, fromY, toX, toY, by, null);
        }
    }

    /** A unit that fell, for the page, and the gold for the town that defeated it. */
    public record Fallen(int tick, int id, Kind kind, int owner, double x, double y, int by, int gold) implements Serializable {
    }

    /** The map has this many tiles on each side. */
    int size;
    final Random random;
    Terrain[] land;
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
    private int[] nodeAt;
    private int[] siteAt;
    /** The first tile of the first map. Both are 0 until new land appears in front of it. */
    int shiftX;
    int shiftY;
    /** How many times new land appeared, and the revision of the last time. */
    int steps;
    long stretched;
    /** For the land behind the edge. 0 before the first use. */
    long landSeed;
    int nextId = 1;
    private int tick;

    private transient Paths paths;
    private transient int[] crowd;
    /** The tiles of {@code crowd} that are not 0. */
    private transient List<Integer> crowded;
    private transient Labour labour;
    private transient Battle battle;
    transient Might might;
    transient Fortune fortune;
    transient Quests quests;
    transient Merchant merchant;
    transient Daily daily;
    transient Wilds wilds;
    transient Envoys envoys;
    transient Caravans caravans;
    transient Sea sea;
    transient Depths depths;
    transient Arena arena;
    transient Skies skies;
    transient Stable stable;
    transient Treasure treasure;
    transient Siege siege;
    transient Wards wards;
    transient Tales tales;
    transient Upgrades upgrades;
    /** The town of the player is safe until it has the level {@link Upgrades#SAFE}. */
    boolean hasShelter;
    /** What each two towns are to each other: the one of towns a and b is at {@code a * TOWNS + b} and at {@code b * TOWNS + a}. */
    private Bond[] bonds;
    /** The chance for the enemies that appear. It has its own numbers, so it does not change the fights of the others. */
    Random wildLuck;
    /** The same for the dungeons. */
    Random deepLuck;
    /** The season, the tick of its start, and the winters that are over. */
    Season season = Season.SPRING;
    int seasonAt;
    int years;
    Weather weather = Weather.CLEAR;
    int weatherUntil = FIRST_WEATHER;
    /** The rivers are ice, so people walk on them. */
    boolean isFrozen;
    private transient boolean ignoresIce;
    /** The chance for the weather. */
    Random skyLuck;
    Night night = new Night();
    /** The ring of light around the town of the player, or null. */
    Ward ward;
    /** From this tick on the next ring costs nothing. */
    int wardReadyAt;
    /** The dragon, the tournament or the plague that is in the town now, or null, and the first tick for the next one. */
    Tale tale;
    int taleAt;
    int lastTale;
    Omen lastOmen;
    /** When the player looked at the town for the last time, in the milliseconds of the caller, or 0. */
    private long leftAt;

    /** A small valley without rivals. */
    public Realm(long seed) {
        this(seed, SMALL, 0, Level.NORMAL);
    }

    public Realm(long seed, int size, int rivals, Level level) {
        this(seed, size, rivals, level, Folk.HEARTH);
    }

    /** @param folk the people of the player. Each rival gets a different one. */
    public Realm(long seed, int size, int rivals, Level level, Folk folk) {
        if (rivals < 0 || rivals > MAX_RIVALS) throw new IllegalArgumentException("Rivals " + rivals);
        random = new Random(seed);
        wildLuck = new Random(seed * 31 + 7);
        deepLuck = new Random(seed * 37 + 11);
        skyLuck = new Random(seed * 41 + 13);
        this.size = size;
        land = new Terrain[size * size];
        nodeAt = new int[size * size];
        siteAt = new int[size * size];
        for (int id = PLAYER; id <= rivals; id++) lords.add(new Lord(id, size * size));
        for (int id = 1; id <= rivals; id++) this.rivals.add(new Rival(id, level));
        settle(folk);
        meet();
        prepare();
        new MapMaker(this).make();
        sea = new Sea(this);
        sea.stock(Integer.MAX_VALUE);
        fortune.hide(size / CHEST_TILES);
        depths.open();
        look();
    }

    private void settle(Folk folk) {
        List<Folk> others = new ArrayList<>(List.of(Folk.values()));
        others.remove(folk);
        Collections.shuffle(others, new Random(deepLuck.nextLong()));
        for (Lord lord : lords) lord.folk = lord.id == PLAYER ? folk : others.get(lord.id - 1);
    }

    /** All towns are at war at the start. */
    private void meet() {
        bonds = new Bond[TOWNS * TOWNS];
        for (int one = 0; one < TOWNS; one++) {
            for (int two = one + 1; two < TOWNS; two++) bonds[one * TOWNS + two] = bonds[two * TOWNS + one] = new Bond(one, two);
        }
    }

    /** This town starts from zero with all the others. */
    void meetAgain(int lord) {
        for (int other = 0; other < TOWNS; other++) if (other != lord) bonds[lord * TOWNS + other] = bonds[other * TOWNS + lord] = new Bond(Math.min(lord, other), Math.max(lord, other));
    }

    /** Only for two different towns. */
    Bond bond(int one, int two) {
        return bonds[one * TOWNS + two];
    }

    /** The wild is the enemy of every town. */
    boolean isEnemy(int one, int two) {
        return one != two && (one < 0 || two < 0 || bond(one, two).pact == Pact.WAR);
    }

    boolean isAlly(int one, int two) {
        return one != two && one >= 0 && two >= 0 && bond(one, two).pact == Pact.ALLIANCE;
    }

    private void prepare() {
        paths = new Paths(this);
        crowd = new int[size * size];
        crowded = new ArrayList<>();
        labour = new Labour(this);
        battle = new Battle(this);
        might = new Might(this);
        fortune = new Fortune(this);
        quests = new Quests(this);
        merchant = new Merchant(this);
        daily = new Daily(this);
        wilds = new Wilds(this);
        envoys = new Envoys(this);
        caravans = new Caravans(this);
        depths = new Depths(this);
        arena = new Arena(this);
        skies = new Skies(this);
        stable = new Stable(this);
        treasure = new Treasure(this);
        siege = new Siege(this);
        wards = new Wards(this);
        tales = new Tales(this);
        upgrades = new Upgrades(this);
        if (land[0] != null) sea = new Sea(this);
    }

    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        // The first version had one size and no rivals.
        if (size == 0) size = (int) Math.sqrt(land.length);
        if (rivals == null) rivals = new ArrayList<>();
        boolean hasHeroes = lords.getFirst().heroes != null;
        if (season == null) {
            season = Season.SPRING;
            seasonAt = tick;
            weather = Weather.CLEAR;
            weatherUntil = tick + FIRST_WEATHER;
            skyLuck = new Random(41L * tick + 13);
            night = new Night();
        }
        for (Lord lord : lords) {
            lord.update();
            if (lord.seen != null) continue;
            lord.seen = new LinkedHashSet<>();
            for (Site site : sites.values()) if (touches(lord.explored, site, size)) lord.seen.add(site.id);
        }
        if (wildLuck == null) wildLuck = new Random(31L * tick + 7);
        if (deepLuck == null) deepLuck = new Random(37L * tick + 11);
        for (Site site : sites.values()) {
            if (site.guards == null) site.guards = new ArrayList<>();
            if (site.most == 0) site.most = site.structure.hp;
            if (site.owner == WILD) continue;
            Upgrades.update(site, lords.get(site.owner));
            site.improve(lords.get(site.owner).age);
        }
        if (bonds == null) meet();
        prepare();
        if (!hasHeroes) fortune.hide(size / CHEST_TILES);
    }

    /** The same town on a large map with rivals. This game must not go on after that. */
    public Realm widen(long seed, int newSize, int newRivals, Level level) {
        return Valley.widen(this, seed, newSize, newRivals, level);
    }

    public boolean isSmall() {
        return size == SMALL && !lords.getFirst().isFallen;
    }

    public long leftAt() {
        return leftAt;
    }

    public void leaveAt(long time) {
        leftAt = time;
    }

    /**
     * The time without the player. The villagers work slowly, missions and tired heroes go on with full speed, and
     * everybody gets healthy. The rivals and the bandits rest too, so nobody loses something.
     */
    public Away rest(long seconds) {
        Lord lord = lords.getFirst();
        int prize = lord.prize;
        List<Integer> stock = new ArrayList<>();
        int passed = (int) (Math.min(seconds, MAX_REST) * TICKS_PER_SECOND);
        for (Stuff stuff : Stuff.values()) {
            double gain = lord.isFallen ? 0 : lord.income[stuff.ordinal()] * Math.min(seconds, WORK_SECONDS) / WORK_PART;
            lord.stock[stuff.ordinal()] += gain;
            stock.add((int) Math.round(gain));
        }
        if (lord.isFallen) return new Away(seconds, stock, prize);
        for (Hero hero : lord.heroes) hero.readyAt -= passed;
        for (Site site : sites.values()) if (site.owner == PLAYER && site.levelAt > 0) site.levelAt = Math.max(tick + 1, site.levelAt - passed);
        for (Squad squad : lord.squads) squad.endsAt -= passed;
        lord.eggs.replaceAll(e -> e.sooner(passed));
        for (Pet pet : lord.pets) pet.readyAt -= passed;
        lord.boardUntil -= passed;
        lord.waresUntil -= passed;
        for (Unit unit : units.values()) if (unit.owner == PLAYER) unit.hp = unit.maxHp();
        quests.check(lord);
        merchant.check(lord);
        return new Away(seconds, stock, prize);
    }

    /** A new real day brings a gift and three tasks. The engine has no clock, so the caller counts the days. */
    public void dawn(long day) {
        Lord lord = lords.getFirst();
        if (!lord.isFallen) daily.dawn(lord, day);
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
        for (Lord lord : lords) {
            if (lord.delve != null) depths.advance(lord);
            if (lord.duel != null) arena.advance(lord);
        }
        for (Site site : new ArrayList<>(sites.values())) {
            if (!site.isReady || site.hp <= 0) continue;
            if (!site.queue.isEmpty()) train(site);
            if (site.canShoot()) battle.guard(site);
            if (site.levelAt > 0 && tick >= site.levelAt) upgrades.finish(site);
        }
        battle.sting();
        tales.advance();
        if (tick % SIGHT_TICKS == 0) look();
        if (tick % TICKS_PER_SECOND != 0) return;
        lords.forEach(this::checkTown);
        skies.advance();
        wards.advance();
        siege.advance();
        envoys.advance();
        wilds.advance();
        caravans.ambush();
        sea.advance();
        depths.check();
        heal();
        if (tick % CHEST_TICKS == 0 && nodes.values().stream().filter(n -> n.growth == Growth.CHEST).count() < size / CHEST_TILES) fortune.hide(1);
        for (Lord lord : lords) {
            if (lord.isFallen) continue;
            lord.count(season == Season.WINTER);
            quests.check(lord);
            merchant.check(lord);
        }
        if (!lords.getFirst().isFallen) {
            stable.check(lords.getFirst());
            treasure.check(lords.getFirst());
            Museum.check(this, lords.getFirst());
        }
        checkGoal(lords.getFirst());
        Horizon.check(this);
    }

    /** Makes room for more land. All that is on the map moves by (dx, dy), and the new tiles are empty. */
    void stretch(int dx, int dy, int now) {
        int old = size;
        land = moved(land, new Terrain[now * now], dx, dy, now);
        nodeAt = moved(nodeAt, new int[now * now], dx, dy, now);
        siteAt = moved(siteAt, new int[now * now], dx, dy, now);
        for (Unit unit : units.values()) unit.shift(dx, dy, old, now);
        for (Node node : nodes.values()) {
            node.x += dx;
            node.y += dy;
        }
        for (Site site : sites.values()) {
            site.x += dx;
            site.y += dy;
            if (site.rallyX >= 0) {
                site.rallyX += dx;
                site.rallyY += dy;
            }
            for (Unit guard : site.guards) guard.shift(dx, dy, old, now);
        }
        for (Lord lord : lords) {
            lord.explored = moved(lord.explored, new boolean[now * now], dx, dy, now);
            lord.visible = moved(lord.visible, new boolean[now * now], dx, dy, now);
            List<Notice> notices = lord.notices.stream().map(n -> n.x() < 0 ? n : new Notice(n.number(), n.tone(), n.text(), n.x() + dx, n.y() + dy)).toList();
            lord.notices.clear();
            lord.notices.addAll(notices);
            for (Squad squad : lord.squads) if (squad.journey != null) for (Unit unit : squad.journey.people()) unit.shift(dx, dy, old, now);
            if (lord.delve != null) lord.delve.shift(dx, dy, old, now);
            if (lord.hunt != null) lord.hunt.shift(dx, dy);
        }
        shots.replaceAll(s -> new Shot(s.tick, s.fromX + dx, s.fromY + dy, s.toX + dx, s.toY + dy, s.by, s.from));
        fallen.replaceAll(f -> new Fallen(f.tick, f.id, f.kind, f.owner, f.x + dx, f.y + dy, f.by, f.gold));
        for (Rival rival : rivals) rival.shift(dx, dy, old, now);
        if (ward != null) ward.shift(dx, dy);
        if (tale != null) tale.shift(dx, dy, old, now);
        size = now;
        shiftX += dx;
        shiftY += dy;
        steps++;
        stretched = ++revision;
        for (Lord lord : lords) lord.exploredRevision = stretched;
        prepare();
    }

    /** Copies the rows of a map to their place in a larger one. */
    @SuppressWarnings("SuspiciousSystemArraycopy")
    private <T> T moved(T from, T to, int dx, int dy, int now) {
        for (int y = 0; y < size; y++) System.arraycopy(from, y * size, to, (y + dy) * now + dx, size);
        return to;
    }

    /** Tiles that the page added to a place because of land that appeared before its answer. */
    public int shiftX() {
        return shiftX;
    }

    public int shiftY() {
        return shiftY;
    }

    private void act(Unit unit) {
        if (unit.wait > 0) unit.wait--;
        if (unit.hero != null) open(unit);
        if (tales.isInBed(unit)) {
            unit.stand();
            return;
        }
        switch (unit.task) {
            case IDLE -> battle.watch(unit);
            case MOVE -> {
                if (unit.isMarching && battle.meets(unit)) return;
                if (walk(unit) && !battle.breaks(unit)) unit.rest();
            }
            case GATHER -> labour.gather(unit);
            case CARRY -> labour.carry(unit);
            case BUILD -> labour.build(unit);
            case FIGHT -> battle.fight(unit);
            case ENTER -> enter(unit);
            case TRADE -> caravans.advance(unit);
            case ESCORT -> battle.escort(unit);
        }
    }

    /** Goes to a tower and becomes one of its guards. */
    private void enter(Unit unit) {
        Node den = nodes.get(unit.target);
        if (den != null) {
            depths.enter(unit, den);
            return;
        }
        Site site = sites.get(unit.target);
        if (site == null || site.guards.size() >= site.structure.guards()) {
            unit.rest();
            return;
        }
        if (gap(unit, site.x, site.y, site.structure.size) > 1) {
            if (unit.way == null && !route(unit, site.x, site.y, site.structure.size, 1)) unit.rest();
            else walk(unit);
            return;
        }
        unit.rest();
        if (unit.squad != 0) lords.get(unit.owner).squad(unit.squad).want(unit.kind, -1);
        unit.squad = 0;
        units.remove(unit.id);
        site.guards.add(unit);
    }

    /** These guards come down and stand beside the tower. */
    void leave(Site site, List<Unit> group) {
        site.guards.removeAll(group);
        int tile = doorTo(site, site.centreX(), site.y + site.structure.size + 1);
        for (Unit unit : group) {
            unit.x = tile % size + .5;
            unit.y = tile / size + .5;
            units.put(unit.id, unit);
        }
        send(group, tile % size + .5, tile / size + 1.5);
    }

    int guards(int owner) {
        return sites.values().stream().filter(s -> s.owner == owner).mapToInt(s -> s.guards.size()).sum();
    }

    /** A hero opens the chest below its feet. */
    private void open(Unit unit) {
        Node node = nodeAt(unit.tileX(), unit.tileY());
        if (node == null || node.growth != Growth.CHEST) return;
        take(node);
        Lord lord = lords.get(unit.owner);
        lord.chests++;
        lord.did(Duty.CHEST, 1);
        fortune.open(lord, false, unit.x, unit.y);
        treasure.perhaps(lord, PIECE_CHANCE, unit.x, unit.y);
        if (lord.id == PLAYER && lord.lastEgg == 0 && lord.chests >= CHEST_WITH_EGG) stable.find(lord, false, unit.x, unit.y);
    }

    /** Churches, monks and some heroes heal, and heroes also heal alone. */
    private void heal() {
        for (Site site : sites.values()) {
            if (site.isReady && (site.structure == Structure.CHURCH || site.structure == Structure.VILLAGE_GREEN)) heal(site.owner, site.centreX(), site.centreY(), CHURCH_RANGE);
            if (site.isReady && site.structure == Structure.DOCK) repair(site);
        }
        for (Site site : sites.values()) for (Unit unit : site.guards) unit.hp = Math.min(unit.maxHp(), unit.hp + 1);
        for (Unit unit : units.values()) {
            if (unit.kind == Kind.MONK) heal(unit.owner, unit.x, unit.y, MONK_RANGE);
            if (unit.kind == Kind.WHITE_STAG) heal(unit.owner, unit.x, unit.y, Stable.STAG_RANGE);
            if (unit.pet != null && unit.task != Task.FIGHT) unit.hp = Math.min(unit.maxHp(), unit.hp + 1 + unit.maxHp() / 60);
            if (unit.hero == null) continue;
            if (unit.hero.champion.talent == Talent.HEALER) heal(unit.owner, unit.x, unit.y, Talent.RANGE);
            if (unit.task != Task.FIGHT) unit.hp = Math.min(unit.maxHp(), unit.hp + 1 + unit.maxHp() / 100);
        }
    }

    private void repair(Site dock) {
        for (Unit unit : units.values()) {
            if (unit.owner == dock.owner && unit.kind.isShip() && unit.hp < unit.maxHp() && gap(unit, dock.x, dock.y, dock.structure.size) <= DOCK_RANGE) unit.hp = Math.min(unit.maxHp(), unit.hp + HEAL);
        }
    }

    private void heal(int owner, double x, double y, double range) {
        for (Unit unit : units.values()) {
            if (unit.owner == owner && unit.kind.isAlive() && unit.hp < unit.maxHp() && Math.hypot(unit.x - x, unit.y - y) <= range) unit.hp = Math.min(unit.maxHp(), unit.hp + HEAL);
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
        return isOpen(x, y, Paths.NOBODY);
    }

    /** People of this owner can walk here. A gate is open for its own town and for those who are at peace with it. */
    boolean isOpen(int x, int y, int owner) {
        if (!isInside(x, y)) return false;
        int tile = y * size + x;
        if (!land[tile].isOpen && (!isFrozen || ignoresIce || land[tile] != Terrain.WATER)) return false;
        if (nodeAt[tile] != 0 && nodes.get(nodeAt[tile]).growth.blocks) return false;
        if (ward != null && owner != Paths.NOBODY && isWarded(owner, x + .5, y + .5)) return false;
        if (siteAt[tile] == 0) return true;
        Site site = sites.get(siteAt[tile]);
        return site.isFlat() || site.structure == Structure.GATE && owner != Paths.NOBODY && !isEnemy(owner, site.owner);
    }

    /** No enemy can attack the town of the player while it is small. For each real game, also from an old save. */
    public void shelter() {
        hasShelter = true;
    }

    /** True if the ring of light protects this place from an owner. */
    boolean isWarded(int owner, double x, double y) {
        return ward != null && ward.covers(x, y) && isEnemy(owner, PLAYER);
    }

    /** A ship can be here. */
    boolean isWater(int x, int y) {
        return isInside(x, y) && land[y * size + x].isWet() && siteAt[y * size + x] == 0 && !isIce(x, y);
    }

    /** Water where people can walk now. The deep water never freezes. */
    boolean isIce(int x, int y) {
        return isFrozen && isInside(x, y) && land[y * size + x] == Terrain.WATER;
    }

    private boolean isOpen(int x, int y, Unit unit) {
        return unit.kind.isShip() ? isWater(x, y) : isOpen(x, y, unit.owner);
    }

    /** True if a unit can come near enough to a target to hit it. Exactly one of the two targets is null. */
    boolean canReach(Unit unit, Unit enemy, Site site) {
        if (enemy != null && enemy.kind.isShip() == unit.kind.isShip()) return true;
        if (enemy == null && !unit.kind.isShip() && site.structure != Structure.DOCK) return true;
        int near = near(unit);
        return enemy != null ? canCome(unit, enemy.tileX(), enemy.tileY(), 1, near) : canCome(unit, site.x, site.y, site.structure.size, near);
    }

    /** Whole tiles that a unit wants between itself and its target. */
    static int near(Unit unit) {
        return Math.max(1, (int) (unit.reach() * .6));
    }

    /** True if there is a tile for this unit in the distance from an area. The land and the water have an edge that nobody crosses. */
    boolean canCome(Unit unit, int x, int y, int width, int distance) {
        for (int ty = y - distance; ty < y + width + distance; ty++) {
            for (int tx = x - distance; tx < x + width + distance; tx++) if (isOpen(tx, ty, unit)) return true;
        }
        return false;
    }

    /** Null if a building of this size can stand here, or the reason why not. */
    String obstacle(Lord lord, Structure structure, int x, int y) {
        boolean isDock = structure == Structure.DOCK;
        for (int ty = y; ty < y + structure.size; ty++) {
            for (int tx = x; tx < x + structure.size; tx++) {
                if (!isInside(tx, ty)) return "That is outside the map.";
                int tile = ty * size + tx;
                if (!lord.explored[tile]) return "Explore this place first.";
                if (!isDock && !land[tile].canBuild) return "The ground is too wet here.";
                Site site = sites.get(siteAt[tile]);
                boolean isOwnWall = site != null && site.structure == Structure.WALL && site.owner == lord.id && structure.fitsInWall();
                if (nodeAt[tile] != 0 || site != null && !isOwnWall || tales.isTaken(tile % size, tile / size)) return "Something is in the way.";
            }
        }
        return isDock ? sea.noDock(x, y) : null;
    }

    /** The nearest tile where a unit can stand, with nothing else on it. */
    int freeTile(int x, int y) {
        return freeTile(x, y, false);
    }

    int freeTile(int x, int y, boolean isShip) {
        for (int radius = 0; radius < size; radius++) {
            for (int ty = y - radius; ty <= y + radius; ty++) {
                for (int tx = x - radius; tx <= x + radius; tx++) {
                    if (Math.max(Math.abs(tx - x), Math.abs(ty - y)) == radius && (isShip ? isWater(tx, ty) : isOpen(tx, ty))) return ty * size + tx;
                }
            }
        }
        return y * size + x;
    }

    Node grow(Growth growth, int x, int y) {
        return put(new Node(nextId++, growth, x, y));
    }

    Node put(Node node) {
        node.revision = ++revision;
        nodes.put(node.id, node);
        nodeAt[node.y * size + node.x] = node.id;
        return node;
    }

    /** An animal becomes meat on the nearest tile without a different thing. */
    Node growNear(Growth growth, double x, double y) {
        for (int radius = 0; radius < 8; radius++) {
            for (int ty = (int) y - radius; ty <= y + radius; ty++) {
                for (int tx = (int) x - radius; tx <= x + radius; tx++) {
                    if (isOpen(tx, ty) && !isIce(tx, ty) && nodeAt[ty * size + tx] == 0 && siteAt[ty * size + tx] == 0) return grow(growth, tx, ty);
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
        if (--node.amount <= 0) remove(node);
    }

    void remove(Node node) {
        nodes.remove(node.id);
        nodeAt[node.y * size + node.x] = 0;
        gone.put(node.id, ++revision);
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
        if (owner != WILD) {
            site.level = Upgrades.start(structure, lords.get(owner).age);
            site.improve(lords.get(owner).age);
        }
        return put(site);
    }

    Site put(Site site) {
        sites.put(site.id, site);
        for (int ty = site.y; ty < site.y + site.structure.size; ty++) {
            for (int tx = site.x; tx < site.x + site.structure.size; tx++) siteAt[ty * size + tx] = site.id;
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
        List<Unit> guards = List.copyOf(site.guards);
        for (Lord lord : lords) {
            lord.seen.remove(site.id);
            lord.heard.remove(site.id);
        }
        for (int ty = site.y; ty < site.y + site.structure.size; ty++) {
            for (int tx = site.x; tx < site.x + site.structure.size; tx++) siteAt[ty * size + tx] = 0;
        }
        // The guards of a tower that falls are on the ground again.
        if (!guards.isEmpty()) leave(site, guards);
    }

    void remove(Unit unit) {
        remove(unit, WILD, 0);
    }

    /** @param by who defeated it, and gets the gold */
    void remove(Unit unit, int by, int gold) {
        unit.hp = 0;
        units.remove(unit.id);
        fallen.add(new Fallen(tick, unit.id, unit.kind, unit.owner, unit.x, unit.y, by, gold));
        if (unit.hero != null) tire(unit);
        if (unit.pet != null) stable.tire(unit);
    }

    /** A hero who fell must rest. */
    void tire(Unit unit) {
        unit.hero.unit = 0;
        unit.hero.squad = unit.squad;
        unit.hero.readyAt = tick + (int) (REST_TICKS / (1 + upgrades.best(unit.owner, Structure.HERO_HALL)));
    }

    /** Puts a hero of the hall on the map. */
    void summon(Hero hero, Site hall) {
        int tile = doorTo(hall, hall.centreX(), hall.y + hall.structure.size + 1);
        Unit unit = add(hall.owner, Kind.HERO, tile % size + .5, tile / size + .5);
        unit.hero = hero;
        unit.hp = hero.hp();
        hero.unit = unit.id;
        unit.squad = hero.squad;
        if (hall.rallyX >= 0) send(List.of(unit), hall.rallyX, hall.rallyY);
    }

    /** Puts a squad that was away beside a building. The units get new numbers. */
    void welcome(Site home, List<Unit> people) {
        welcome(home.owner, doorTo(home, home.centreX(), home.y + home.structure.size + 1), people);
    }

    /** The same on an open tile. */
    void welcome(int owner, int tile, List<Unit> people) {
        List<Unit> group = new ArrayList<>();
        for (int i = 0; i < people.size(); i++) {
            Unit old = people.get(i);
            Unit unit = add(owner, old.kind, tile % size + .5, tile / size + .5);
            unit.hp = old.hp;
            unit.squad = old.squad;
            unit.hero = old.hero;
            if (unit.hero != null) unit.hero.unit = unit.id;
            people.set(i, unit);
            group.add(unit);
        }
        send(group, tile % size + .5, tile / size + 2.5);
    }

    /** Who is missing in a squad and not in training already. */
    Map<Kind, Integer> missing(Lord lord, Squad squad) {
        Map<Kind, Integer> missing = new EnumMap<>(squad.wish);
        for (Unit unit : quests.units(lord, squad.number)) missing.merge(unit.kind, -1, Integer::sum);
        if (lord.delve != null) for (Unit unit : lord.delve.people) if (unit.squad == squad.number) missing.merge(unit.kind, -1, Integer::sum);
        if (squad.journey != null) for (Unit unit : squad.journey.people()) missing.merge(unit.kind, -1, Integer::sum);
        for (Site site : sites.values()) {
            if (site.owner == lord.id) for (Site.Item item : site.queue) if (item.squad() == squad.number) missing.merge(item.kind(), -1, Integer::sum);
        }
        missing.values().removeIf(count -> count <= 0);
        return missing;
    }

    /** A hero needs no room, but soldiers on a mission keep theirs. */
    int people(int owner) {
        int away = 0;
        for (Squad squad : owner < 0 ? List.<Squad>of() : lords.get(owner).squads) if (squad.journey != null) for (Unit unit : squad.journey.people()) if (unit.hero == null) away++;
        if (owner >= 0 && lords.get(owner).delve != null) for (Unit unit : lords.get(owner).delve.people) if (unit.hero == null) away++;
        return away + guards(owner) + (int) units.values().stream().filter(u -> u.owner == owner && u.hero == null && u.pet == null).count();
    }

    int room(int owner) {
        Lord lord = lords.get(owner);
        return Math.min(lord.age.people + upgrades.town(lord) / Upgrades.LEVELS_FOR_PERSON, sites.values().stream().filter(s -> s.owner == owner && s.isReady).mapToInt(Upgrades::room).sum());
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
            if (isFull) {
                // An age or a craft needs no room, so it does not wait behind somebody who does.
                site.queue.stream().filter(i -> i.kind() == null).findFirst().ifPresent(i -> {
                    site.queue.remove(i);
                    site.queue.addFirst(i);
                    site.isWaitingForRoom = false;
                });
                return;
            }
        }
        boolean isQuick = lord.folk == Folk.NORTH && lord.hasSeat && item.kind() != null && item.kind().isSoldier() && tick % Folk.MEAD == 0;
        site.progress += (isQuick ? 2 : 1) + (site.structure.perk() == Perk.TOWN || site.structure.perk() == Perk.DRILL ? Upgrades.extra(tick, Upgrades.bonus(site)) : 0);
        if (site.progress < item.ticks()) return;
        site.queue.removeFirst();
        site.progress = 0;
        if (item.age() != null) {
            lord.age = item.age();
            lord.ageAt = tick;
            upgrades.advance(lord);
            lord.tell(Notice.Tone.GOOD, "You are now in the " + lord.age.label + ".", site.centreX(), site.centreY());
            for (Lord other : lords) if (other != lord && !other.isFallen) other.tell(Notice.Tone.NEWS, lord.name() + " is now in the " + lord.age.label + ".", -1, -1);
            return;
        }
        if (item.craft() != null) {
            lord.crafts[item.craft().ordinal()] = item.level();
            lord.tell(Notice.Tone.GOOD, item.craft().label + " complete.", site.centreX(), site.centreY());
            return;
        }
        boolean hasRally = site.rallyX >= 0;
        double aimX = hasRally ? site.rallyX : site.centreX();
        double aimY = hasRally ? site.rallyY : site.y + site.structure.size + 1;
        int tile = doorTo(site, aimX, aimY, item.kind().isShip());
        Unit unit = add(site.owner, item.kind(), tile % size + .5, tile / size + .5);
        unit.squad = item.squad();
        if (unit.kind.isSoldier()) lord.did(Duty.SOLDIERS, 1);
        Unit friend = unit.squad == 0 ? null : quests.units(lord, unit.squad).stream().filter(u -> u != unit && Math.hypot(u.x - unit.x, u.y - unit.y) < SQUAD_WAY).findFirst().orElse(null);
        if (friend != null) {
            send(List.of(unit), friend.x, friend.y);
            return;
        }
        Node node = nodes.get(site.rallyNode);
        if (hasRally && unit.kind.isWorker() && site.rallyNode != 0) labour.sendTo(unit, node, site.rallyX, site.rallyY);
        else if (hasRally) send(List.of(unit), aimX, aimY);
        else {
            Node shoal = unit.kind == Kind.FISHING_BOAT ? sea.shoal(lord, unit.x, unit.y, FISH_RANGE) : null;
            if (shoal == null || !labour.start(unit, shoal)) send(List.of(unit), unit.x, unit.y);
        }
    }

    /** The open tile beside the building that is nearest to a point. */
    private int doorTo(Site site, double x, double y) {
        return doorTo(site, x, y, false);
    }

    private int doorTo(Site site, double x, double y, boolean isShip) {
        int best = -1;
        double bestGap = Double.MAX_VALUE;
        for (int ty = site.y - 1; ty <= site.y + site.structure.size; ty++) {
            for (int tx = site.x - 1; tx <= site.x + site.structure.size; tx++) {
                if (site.covers(tx, ty) || !(isShip ? isWater(tx, ty) : isOpen(tx, ty))) continue;
                double gap = Math.hypot(tx + .5 - x, ty + .5 - y);
                if (gap < bestGap) {
                    bestGap = gap;
                    best = ty * size + tx;
                }
            }
        }
        return best >= 0 ? best : freeTile(site.x, site.y, isShip);
    }

    // --- Walking

    /** Number of units that stand on each tile or go there. */
    private int[] crowd(Unit except) {
        for (int tile : crowded) crowd[tile] = 0;
        crowded.clear();
        for (Unit unit : units.values()) {
            if (unit == except) continue;
            int tile = unit.way == null || unit.way.length == 0 ? unit.tileY() * size + unit.tileX() : unit.way[unit.way.length - 1];
            if (crowd[tile]++ == 0) crowded.add(tile);
        }
        return crowd;
    }

    /** Starts the way to a tile beside the area. False if there is none. */
    boolean route(Unit unit, int x, int y, int size, int reach) {
        find(unit, new Paths.Goal(x, y, x + size - 1, y + size - 1, reach), crowd(unit), false);
        return unit.way != null;
    }

    /** True if somebody can walk from a building to this tile, when no wall is in between and the rivers are not frozen. */
    boolean hasWay(Site site, int tile) {
        ignoresIce = true;
        int door = doorTo(site, site.centreX(), site.y + site.structure.size + 1);
        boolean hasWay = paths.find(door % size + .5, door / size + .5, new Paths.Goal(tile % size, tile / size, tile % size, tile / size, 0), null, false, Paths.NOBODY, true) != null;
        ignoresIce = false;
        return hasWay;
    }

    /** The farmer of a burnt field starts it again. */
    void rebuild(Unit unit, Site site) {
        labour.startBuilding(unit, site);
    }

    /** Sends somebody against a unit or a building, through every wall on the way. */
    void assault(Unit unit, int target) {
        battle.attack(unit, target);
    }

    /** Starts the way to a point, or to the nearest place that the unit can reach. */
    void routeNear(Unit unit, int x, int y) {
        find(unit, new Paths.Goal(x, y, x, y, 0), null, true);
    }

    private void find(Unit unit, Paths.Goal goal, int[] crowd, boolean nearest) {
        double goalX = (goal.x0() + goal.x1() + 1) / 2.0;
        double goalY = (goal.y0() + goal.y1() + 1) / 2.0;
        if (!unit.kind.isShip() && isWarded(unit.owner, goalX, goalY)) {
            if (!nearest) {
                unit.way = null;
                unit.wall = 0;
                return;
            }
            // Nobody comes into the ring of light, so a long search would find nothing. The way ends in front of it.
            double gap = Math.max(.1, Math.hypot(unit.x - ward.x, unit.y - ward.y));
            int x = (int) (ward.x + (unit.x - ward.x) / gap * (ward.radius + 2));
            int y = (int) (ward.y + (unit.y - ward.y) / gap * (ward.radius + 2));
            goal = new Paths.Goal(x, y, x, y, 2);
        }
        boolean breaks = unit.kind.isSoldier() && !unit.kind.isShip() && (unit.task == Task.FIGHT || unit.isMarching);
        unit.way = paths.find(unit.x, unit.y, goal, crowd, nearest, unit.owner, breaks, unit.kind.isShip());
        unit.wall = paths.wall;
        unit.step = 0;
    }

    /** Moves a group. Each unit gets its own tile near the point. */
    void send(List<Unit> group, double x, double y) {
        send(group, x, y, false);
    }

    /** On a march the soldiers fight everybody, and they break the walls that close their way. */
    void send(List<Unit> group, double x, double y, boolean isMarch) {
        int cx = Math.clamp((int) x, 0, size - 1);
        int cy = Math.clamp((int) y, 0, size - 1);
        boolean[] used = new boolean[size * size];
        for (Unit unit : units.values()) {
            if (unit.task == Task.IDLE && !group.contains(unit)) take(used, unit.tileY() * size + unit.tileX(), unit.kind.isShip());
        }
        for (Unit unit : group) {
            int tile = place(cx, cy, used, unit.kind.isShip());
            unit.rest();
            unit.job = 0;
            unit.task = Task.MOVE;
            unit.isMarching = isMarch && unit.kind.isSoldier();
            routeNear(unit, tile % size, tile / size);
            unit.homeX = tile % size + .5;
            unit.homeY = tile / size + .5;
        }
    }

    /** A ship is larger than a tile, so it needs the tiles around it too. */
    private void take(boolean[] used, int tile, boolean isShip) {
        int around = isShip ? 1 : 0;
        for (int y = tile / size - around; y <= tile / size + around; y++) {
            for (int x = tile % size - around; x <= tile % size + around; x++) if (isInside(x, y)) used[y * size + x] = true;
        }
    }

    private int place(int x, int y, boolean[] used, boolean isShip) {
        for (int radius = 0; radius < GROUP_RANGE; radius++) {
            for (int ty = y - radius; ty <= y + radius; ty++) {
                for (int tx = x - radius; tx <= x + radius; tx++) {
                    if (Math.max(Math.abs(tx - x), Math.abs(ty - y)) != radius || !(isShip ? isWater(tx, ty) : isOpen(tx, ty)) || used[ty * size + tx]) continue;
                    take(used, ty * size + tx, isShip);
                    return ty * size + tx;
                }
            }
        }
        // A point in the middle of the sea, or of the land for a ship: the nearest coast.
        return freeTile(x, y, isShip);
    }

    /** Sends everybody away from the ground of a new building. Who has bushes on all sides makes one large step. */
    void clear(Site site) {
        for (Unit unit : units.values()) {
            if (!site.covers(unit.tileX(), unit.tileY())) continue;
            int end = unit.way == null || unit.way.length == 0 ? -1 : unit.way[unit.way.length - 1];
            // Who only walks across this ground leaves it without help.
            if (end >= 0 && !site.covers(end % size, end / size)) continue;
            stepOut(unit);
        }
    }

    /** Sends one person from closed ground to the nearest open tile. A builder finds its way when it goes on. */
    void stepOut(Unit unit) {
        int tile = freeTile(unit.tileX(), unit.tileY(), unit.kind.isShip());
        routeNear(unit, tile % size, tile / size);
        if (unit.way.length == 0) {
            unit.x = tile % size + .5;
            unit.y = tile / size + .5;
            unit.stand();
        } else if (unit.task == Task.IDLE) unit.task = Task.MOVE;
        else if (unit.task == Task.BUILD) unit.stand();
    }

    /** One step on the way. True at the end of it. */
    boolean walk(Unit unit) {
        if (unit.way == null || unit.step >= unit.way.length) {
            unit.stand();
            return true;
        }
        double speed = might.speed(unit) * skies.speed(unit) * (battle.spikes(unit) == null ? 1 : SPIKES);
        double left = (unit.pace > 0 && unit.task == Task.MOVE ? Math.min(unit.pace, speed) : speed) * (land[unit.tileY() * size + unit.tileX()] == Terrain.FORD ? .6 : 1);
        while (left > 0 && unit.step < unit.way.length) {
            int tile = unit.way[unit.step];
            double dx = tile % size + .5 - unit.x;
            double dy = tile / size + .5 - unit.y;
            double gap = Math.hypot(dx, dy);
            double part = gap <= left ? 1 : left / gap;
            double x = unit.x + dx * part;
            double y = unit.y + dy * part;
            boolean isNewTile = (int) x != unit.tileX() || (int) y != unit.tileY();
            if (isNewTile && !isOpen((int) x, (int) y, unit) && isOpen(unit.tileX(), unit.tileY(), unit)) {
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
                if (unit.owner == lord.id || isAlly(unit.owner, lord.id)) isNew |= see(lord, visible, unit.x, unit.y, unit.kind.sight);
            }
            for (Site site : sites.values()) {
                if (site.owner == lord.id || isAlly(site.owner, lord.id)) isNew |= see(lord, visible, site.centreX(), site.centreY(), site.isReady ? site.structure.sight : 2);
            }
            lord.visible = visible;
            for (Site site : sites.values()) if (site.owner != lord.id && !lord.seen.contains(site.id) && touches(visible, site, size)) lord.seen.add(site.id);
            if (lord.id == PLAYER) isNew |= hear(lord);
            if (isNew) lord.exploredRevision = ++revision;
        }
    }

    /** Travellers tell the player about the other towns: where they are, and what they build. They do not tell about people. */
    private boolean hear(Lord lord) {
        boolean isNew = false;
        for (Site site : sites.values()) {
            if (site.owner <= PLAYER || !lord.heard.add(site.id)) continue;
            lord.seen.add(site.id);
            isNew |= see(lord, null, site.centreX(), site.centreY(), site.structure == Structure.TOWN_CENTER ? TOWN_NEWS : site.structure.size + 2);
        }
        return isNew;
    }

    /** @param visible null if nobody is there now */
    private boolean see(Lord lord, boolean[] visible, double x, double y, int radius) {
        boolean isNew = false;
        for (int ty = Math.max(0, (int) y - radius); ty <= Math.min(size - 1, y + radius); ty++) {
            for (int tx = Math.max(0, (int) x - radius); tx <= Math.min(size - 1, x + radius); tx++) {
                if (Math.hypot(tx + .5 - x, ty + .5 - y) > radius + .3) continue;
                int tile = ty * size + tx;
                if (visible != null) visible[tile] = true;
                if (lord.explored[tile]) continue;
                lord.explored[tile] = true;
                isNew = true;
                Node node = nodes.get(nodeAt[tile]);
                if (node == null) continue;
                node.revision = ++revision;
                Den den = lord.id == PLAYER ? Den.of(node.growth) : null;
                if (den != null) lord.tell(Notice.Tone.NEWS, "You know a dungeon: " + den.label + ".", node.x + .5, node.y + .5);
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
                if (site.owner == lord.id && (site.hp -= site.most * .05) <= 0) remove(site);
            }
            return;
        }
        lord.hasMonument = sites.values().stream().anyMatch(s -> s.owner == lord.id && s.isReady && s.structure == Structure.MONUMENT);
        lord.glory = upgrades.best(lord.id, Structure.MONUMENT);
        lord.hasMuseum = sites.values().stream().anyMatch(s -> s.owner == lord.id && s.isReady && s.structure == Structure.MUSEUM);
        lord.hasSeat = sites.values().stream().anyMatch(s -> s.owner == lord.id && s.isReady && s.structure == lord.folk.seat);
        if (lord.hasSeat && lord.folk == Folk.STONE) {
            lord.stock[Stuff.GOLD.ordinal()] += Folk.FORGE;
            lord.stock[Stuff.STONE.ordinal()] += Folk.FORGE;
        }
        if (lord.hasSeat && lord.folk == Folk.SAND) lord.stock[Stuff.GOLD.ordinal()] += Folk.INN;
        Rates.recover(lord.rates);
        if (sites.values().stream().anyMatch(s -> s.owner == lord.id && s.isReady && s.structure == Structure.TOWN_CENTER)) return;
        lord.isFallen = true;
        units.values().removeIf(u -> u.owner == lord.id);
        for (Site site : sites.values()) if (site.owner == lord.id) site.guards.clear();
        for (Squad squad : lord.squads) squad.journey = null;
        lord.delve = null;
        lord.duel = null;
        for (Site site : sites.values()) if (site.owner == lord.id) site.queue.clear();
        for (Lord other : lords) {
            other.tell(other == lord ? Notice.Tone.ALARM : Notice.Tone.GOOD, other == lord ? "Your town has fallen." : lord.name() + " has fallen.", -1, -1);
        }
    }

    /** Rivals that still have a town. An ally is not a rival. */
    int rivalsLeft(Lord lord) {
        return (int) lords.stream().filter(l -> l != lord && !l.isFallen && !isAlly(l.id, lord.id)).count();
    }

    /** What the units and the buildings of a town cost, divided by 10. */
    int score(Lord lord) {
        double sum = lord.age.cost();
        for (Hero hero : lord.heroes) sum += 60 * hero.level;
        for (Craft craft : Craft.values()) for (int level = 1; level <= lord.craft(craft); level++) sum += craft.price(level).sum();
        for (Unit unit : units.values()) if (unit.owner == lord.id) sum += unit.kind.price.sum();
        for (Squad squad : lord.squads) if (squad.journey != null) for (Unit unit : squad.journey.people()) sum += unit.kind.price.sum();
        if (lord.delve != null) for (Unit unit : lord.delve.people) sum += unit.kind.price.sum();
        for (Site site : sites.values()) if (site.owner == lord.id) for (Unit unit : site.guards) sum += unit.kind.price.sum();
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
        lord.gems += Goal.GEMS;
        // Without rivals there is nothing after the monument.
        if (lord.goal < goals.length && goals[lord.goal].amount(this) == 0) lord.goal++;
        if (lord.goal == goals.length) lord.tell(Notice.Tone.GOOD, "The valley is yours.", -1, -1);
    }
}
