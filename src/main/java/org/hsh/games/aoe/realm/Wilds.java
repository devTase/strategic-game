package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Enemies and bosses that appear on the map during the game, everywhere but in the heart of a town. */
final class Wilds {
    /** No enemy appears nearer to a town center than this. */
    static final double HEART = 14;
    /** A boss follows people for some way, so it needs more distance. */
    static final double BOSS_HEART = 27;
    private static final int FIRST_PACK = 1800;
    private static final int PACK_TICKS = 250;
    private static final int BOSS_TICKS = 4200;
    /** One enemy for this many tiles of the map. */
    private static final int TILES = 1000;
    /** One of so many times when a boss can appear, it is the dragon, and it stays for so many ticks. */
    static final int RARE = 25;
    static final int RARE_STAY = 9000;
    /** One boss for this many tiles of the length of a side. */
    private static final int BOSS_TILES = 60;
    /** One of so many groups appears near a town, not farther away than this. */
    private static final int NEAR = 3;
    private static final double NEAR_RANGE = 38;
    /** Nobody appears beside a person. */
    private static final double GAP = 6;
    private static final int TRIES = 60;
    /** A boss that does not fight gets this part of its health back in each second. */
    private static final double REST = .01;
    /** Ticks between two titans, and how long one stays. */
    static final int TITAN_TICKS = 15_000;
    static final int TITAN_STAY = 7200;
    private static final double TITAN_HEART = 38;
    /** The titan comes to the one of so many places that is best for all towns. */
    private static final int TITAN_PLACES = 12;

    private final Realm realm;

    Wilds(Realm realm) {
        this.realm = realm;
    }

    /** One time each second. */
    void advance() {
        int tick = realm.ticks();
        if (tick >= FIRST_PACK && tick % PACK_TICKS == 0) for (int i = 0; i < packs() && count() < area() / TILES; i++) appear();
        if (tick % BOSS_TICKS == 0) wake();
        if (tick % TITAN_TICKS == 0) rise();
        for (Unit boss : bosses()) {
            if (boss.task == Task.FIGHT) continue;
            boss.hp = Math.min(boss.maxHp(), boss.hp + (int) (boss.maxHp() * REST));
            // Who hurt it before this moment has no part in the next fight.
            if (boss.hp == boss.maxHp()) boss.harm = null;
            if (boss.leavesAt == 0 || boss.leavesAt > tick) continue;
            realm.units.remove(boss.id);
            for (Lord lord : realm.lords) lord.tell(Notice.Tone.NEWS, boss.kind.label + " goes back to sleep.", -1, -1);
        }
    }

    /** A titan comes for a short time. Its strength fits the age of the player. */
    void rise() {
        List<Site> centres = centres();
        Lord player = realm.lords.getFirst();
        Boss boss = Boss.titan(player.age);
        if (boss == null || centres.isEmpty() || centres.getFirst().owner != player.id || bosses().stream().anyMatch(b -> Boss.of(b.kind).isTitan())) return;
        List<Integer> places = new ArrayList<>();
        for (int i = 0; i < TITAN_PLACES; i++) {
            int tile = place(centres, null, TITAN_HEART);
            if (tile >= 0) places.add(tile);
        }
        // Between the player and the nearest of the other towns, so two armies can meet there.
        places.sort(Comparator.comparingDouble(t -> gap(centres.getFirst(), t) + centres.stream().filter(s -> s.owner != player.id).mapToDouble(s -> gap(s, t)).min().orElse(0)));
        for (int tile : places) {
            if (!realm.hasWay(centres.getFirst(), tile)) continue;
            Unit unit = realm.add(Realm.WILD, boss.kind, tile % realm.size + .5, tile / realm.size + .5);
            unit.most = unit.hp = boss.health(player.age);
            unit.leavesAt = realm.ticks() + TITAN_STAY;
            for (Lord lord : realm.lords) lord.tell(Notice.Tone.NEWS, boss.kind.label + " wakes up. Go there with a friend.", unit.x, unit.y);
            return;
        }
    }

    List<Unit> bosses() {
        return realm.census.units(Realm.WILD).stream().filter(u -> Boss.of(u.kind) != null).toList();
    }

    /** On a very large map the enemies stay near the towns, so there are not more of them. */
    private int area() {
        int side = realm.isWorld() ? realm.size : Math.min(realm.size, Realm.HUGE);
        return side * side;
    }

    /** The towns of a world have as many enemies as the ones of a normal map. */
    private int packs() {
        return Math.max(1, realm.lords.size() / (Realm.MAX_RIVALS + 1));
    }

    private long count() {
        return realm.units.values().stream().filter(u -> u.isRoaming).count();
    }

    private List<Site> centres() {
        return realm.sites.values().stream().filter(s -> s.owner >= 0 && s.isReady && s.structure == Structure.TOWN_CENTER).toList();
    }

    private void appear() {
        Random random = realm.wildLuck;
        List<Site> centres = centres();
        if (centres.isEmpty()) return;
        Site near = random.nextInt(NEAR) == 0 ? centres.get(random.nextInt(centres.size())) : null;
        int tile = place(centres, near, HEART);
        if (tile < 0) return;
        Age age = age(centres, tile);
        List<Pack> packs = Pack.in(age);
        Pack pack = packs.get(random.nextInt(packs.size()));
        // A town in its first age has no army, so an enemy near it comes alone.
        boolean isAlone = age == Age.DARK && gap(centres, tile) < NEAR_RANGE;
        int count = isAlone ? 1 : pack.least + random.nextInt(pack.most - pack.least + 1) + pack.more(age);
        put(pack.kind, count, tile);
    }

    /** A boss comes, if there is room for it. */
    void wake() {
        List<Site> centres = centres();
        if (centres.isEmpty()) return;
        int tile = place(centres, null, BOSS_HEART);
        if (tile < 0) return;
        Age age = age(centres, tile);
        if (age.compareTo(Boss.DRAGON.age) >= 0 && realm.wildLuck.nextInt(RARE) == 0 && visit(Boss.DRAGON, centres, tile)) return;
        List<Boss> free = Boss.in(age).stream().filter(b -> bosses().stream().noneMatch(u -> u.kind == b.kind)).toList();
        if (free.isEmpty() || !realm.hasWay(centres.getFirst(), tile)) return;
        Boss boss = free.get(realm.wildLuck.nextInt(free.size()));
        if (!hasPlace(boss)) return;
        Unit unit = realm.add(Realm.WILD, boss.kind, tile % realm.size + .5, tile / realm.size + .5);
        if (boss.guard != null) put(boss.guard, boss.guards, tile);
        for (Lord lord : realm.lords) lord.tell(Notice.Tone.NEWS, boss.kind.label + " is in this land.", unit.x, unit.y);
    }

    /** A rare boss comes, and after some time it goes away again. Answers false if it cannot come now. */
    boolean visit(Boss boss, List<Site> centres, int tile) {
        if (bosses().stream().anyMatch(b -> b.kind == boss.kind) || !realm.hasWay(centres.getFirst(), tile)) return false;
        int row = tile / realm.size;
        Unit unit = realm.add(Realm.WILD, boss.kind, tile % realm.size + .5, row + .5);
        unit.leavesAt = realm.ticks() + RARE_STAY;
        for (Lord lord : realm.lords) lord.tell(Notice.Tone.NEWS, boss.kind.label + " is awake. Few people ever see it.", unit.x, unit.y);
        return true;
    }

    /** If the map has all its bosses, a weak one that nobody sees goes away for a stronger one. */
    private boolean hasPlace(Boss boss) {
        List<Unit> all = bosses().stream().filter(b -> Boss.of(b.kind).isRoaming()).toList();
        if (all.size() < Math.max(1, (realm.isWorld() ? 2 * World.AROUND : realm.size) / BOSS_TILES)) return true;
        Unit weakest = all.stream().min(Comparator.comparing(u -> Boss.of(u.kind))).orElseThrow();
        boolean isSeen = realm.lords.stream().anyMatch(l -> !l.isFallen && realm.isVisible(l.id, weakest.x, weakest.y));
        if (isSeen || weakest.task == Task.FIGHT || Boss.of(weakest.kind).compareTo(boss) >= 0) return false;
        realm.units.remove(weakest.id);
        return true;
    }

    /** A group of enemies around a tile. */
    void put(Kind kind, int count, int tile) {
        for (int i = 0; i < count; i++) {
            int x = tile % realm.size + realm.wildLuck.nextInt(5) - 2;
            int y = tile / realm.size + realm.wildLuck.nextInt(5) - 2;
            int free = realm.freeTile(x, y);
            realm.add(Realm.WILD, kind, free % realm.size + .5, free / realm.size + .5).isRoaming = true;
        }
    }

    /** An open tile outside the heart of each town, or -1. With {@code near} it is not far from this town center. */
    private int place(List<Site> centres, Site near, double heart) {
        Random random = realm.wildLuck;
        for (int i = 0; i < TRIES; i++) {
            int[] spot = World.spot(realm, random);
            int x = spot[0];
            int y = spot[1];
            if (near == null && realm.size > Realm.HUGE && heart == HEART) {
                Site town = centres.get(random.nextInt(centres.size()));
                x = Math.clamp(town.x + random.nextInt(Realm.HUGE) - Realm.HUGE / 2, 4, realm.size - 5);
                y = Math.clamp(town.y + random.nextInt(Realm.HUGE) - Realm.HUGE / 2, 4, realm.size - 5);
            }
            if (near != null) {
                double turn = random.nextDouble() * 2 * Math.PI;
                double far = heart + 1 + random.nextDouble() * (NEAR_RANGE - heart - 1);
                x = (int) (near.centreX() + Math.cos(turn) * far);
                y = (int) (near.centreY() + Math.sin(turn) * far);
            }
            // Some tiles around it, because a group stands around its place.
            if (isFree(x, y) && gap(centres, y * realm.size + x) > heart + 3) return y * realm.size + x;
        }
        return -1;
    }

    private boolean isFree(int x, int y) {
        for (int ty = y - 1; ty <= y + 1; ty++) for (int tx = x - 1; tx <= x + 1; tx++) if (!realm.isOpen(tx, ty, Realm.WILD) || realm.siteAt(tx, ty) != null) return false;
        return !realm.thrones.isTaken(x, y) && realm.census.near(x, y, GAP).stream().noneMatch(u -> u.owner >= 0);
    }

    private double gap(List<Site> centres, int tile) {
        return centres.stream().mapToDouble(s -> gap(s, tile)).min().orElse(1e9);
    }

    private double gap(Site site, int tile) {
        return Math.hypot(site.centreX() - tile % realm.size - .5, site.centreY() - tile / realm.size - .5);
    }

    /** The age of the nearest town. */
    private Age age(List<Site> centres, int tile) {
        Site nearest = centres.getFirst();
        for (Site site : centres) if (gap(site, tile) < gap(nearest, tile)) nearest = site;
        return realm.lords.get(nearest.owner).age;
    }
}
