package org.hsh.games.aoe.realm;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

/** The enemies that only the story brings. They fight only with the player, and nobody else sees them as an enemy. */
final class Foes {
    /** More health and harder hits for each chapter after the first one. */
    private static final double HEALTH = .5;
    private static final double FORCE = .3;
    /** The first time Tallow goes away with this part of his health. */
    static final double GONE = .3;
    /** The last time he stands up with this part. */
    static final double RISEN = 1.0 / 3;
    /** The wax of the boar is so hard when it is cold, and the boar is so slow when it is soft. */
    private static final int WAX = 5;
    private static final double SLOWEST = .5;
    /** The thread is so much faster and hits so much harder at its end. */
    private static final double FASTER = .8;
    private static final double HARDER = .5;
    /** The ogre stops so often to count, for so many ticks. */
    private static final int COUNT_SECONDS = 9;
    private static final int COUNT_TICKS = 25;
    /** Seconds between two orders to the ones who attack a place. */
    static final int PUSH_SECONDS = 4;

    private final Realm realm;
    private final Plot plot;

    Foes(Realm realm) {
        this.realm = realm;
        plot = realm.lords.getFirst().plot;
    }

    /** True if these two leave each other alone, because one of them is from the story and the other one is not the player. */
    static boolean areApart(int owner, Kind kind, Unit other) {
        return kind != null && kind.isStory() && other.owner != Realm.PLAYER || other.kind.isStory() && owner != Realm.PLAYER;
    }

    List<Unit> all() {
        return plot.foes.stream().map(realm.units::get).filter(Objects::nonNull).toList();
    }

    long count(Kind kind) {
        return all().stream().filter(u -> u.kind == kind).count();
    }

    Unit put(Kind kind, double x, double y) {
        Unit unit = realm.enlist(new Unit(plot.nextFoe(), Realm.WILD, kind, x, y));
        if (Boss.of(kind) == null) unit.most = unit.hp = (int) Math.round(kind.hp * (1 + HEALTH * plot.chapter));
        plot.foes.add(unit.id);
        return unit;
    }

    private Unit put(Kind kind, int tile) {
        int x = tile % realm.size;
        int y = tile / realm.size;
        return put(kind, x + .5, y + .5);
    }

    /** A group around a point. */
    List<Unit> put(Kind kind, int count, double x, double y, double radius) {
        return IntStream.range(0, count).mapToObj(i -> {
            double turn = 2 * Math.PI * i / count + .6;
            int tile = realm.freeTile((int) (x + Math.cos(turn) * radius), (int) (y + Math.sin(turn) * radius));
            return put(kind, tile);
        }).toList();
    }

    /** A group that attacks a place from about this point, one behind the other. Each one stands on a way to it, never between trees without an exit. */
    void attack(int count, double x, double y, double toX, double toY) {
        Paths.Goal from = new Paths.Goal((int) x, (int) y, (int) x, (int) y, 0);
        int[] way = realm.paths.find(toX, toY, from, null, true, Realm.WILD, false);
        List<Unit> group = IntStream.range(0, count).mapToObj(i -> {
            int tile = way == null || way.length == 0 ? realm.freeTile((int) toX, (int) toY) : way[Math.max(0, way.length - 1 - i)];
            return put(Kind.WAX_THIEF, tile);
        }).toList();
        realm.send(group, toX, toY, true);
    }

    /** Nobody who attacks waits somewhere on the way: without this one thief would stop the mission. */
    void push(double x, double y) {
        List<Unit> idle = all().stream().filter(u -> u.task != Task.FIGHT && u.way == null).toList();
        if (!idle.isEmpty()) realm.send(idle, x, y, true);
    }

    void remove(Unit unit) {
        realm.units.remove(unit.id);
        realm.census.remove(unit);
        plot.foes.remove((Integer) unit.id);
    }

    void clear() {
        for (Unit unit : all()) remove(unit);
        plot.foes.clear();
    }

    /** Who fell is not in the list any more. */
    void check() {
        plot.foes.removeIf(id -> !realm.units.containsKey(id));
        for (Unit unit : all()) {
            if (Boss.of(unit.kind) != null && unit.hp == unit.maxHp()) plot.candles = Plot.CANDLES;
            // He looks at his fingers, and forgets to hit.
            if (unit.kind == Kind.GRABB && unit.task == Task.FIGHT && realm.ticks() / Realm.TICKS_PER_SECOND % COUNT_SECONDS == 0) unit.wait = COUNT_TICKS;
        }
    }

    // --- What is special in a fight

    private static double burnt(Unit unit) {
        return 1 - Math.clamp((double) unit.hp / unit.maxHp(), 0, 1);
    }

    double force(Unit unit) {
        if (unit.kind == Kind.LONG_THREAD) return 1 + HARDER * burnt(unit);
        return Boss.of(unit.kind) != null ? 1 : 1 + FORCE * plot.chapter;
    }

    static double pace(Unit unit) {
        if (unit.kind == Kind.DRIPSNOUT) return 1 - (1 - SLOWEST) * burnt(unit);
        return unit.kind == Kind.LONG_THREAD ? 1 + FASTER * burnt(unit) : 1;
    }

    static int armour(Unit unit) {
        return unit.kind == Kind.DRIPSNOUT ? (int) Math.round(WAX * (1 - burnt(unit))) : unit.kind.armour;
    }

    /** After a hit. Tallow gives up before the end, and with a candle he stands up again. */
    void suffer(Unit unit) {
        if (unit.kind == Kind.TALLOW && unit.hp <= unit.maxHp() * GONE) unit.hp = 0;
        if (unit.kind != Kind.TALLOW_LAST || unit.hp > 0 || plot.candles == 0) return;
        plot.candles--;
        unit.hp = (int) (unit.maxHp() * RISEN);
        realm.lords.getFirst().tell(Notice.Tone.NEWS, "Wendric Tallow lights " + (plot.candles == 0 ? "his last candle." : "his second candle."), unit.x, unit.y);
    }
}
