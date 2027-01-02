package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * Puts a town from one map on a new one, with all that it has and knows. From a small map all the land comes with it. From
 * a large one to a world comes the land around the town, and the towns there are as old as the one that arrives.
 */
final class Valley {
    /** The rivals play alone for this time before the town arrives. */
    private static final int HEAD_START = 9000;
    /** The rivals wait this long with their first attack. */
    private static final int PEACE = 6000;
    private static final int CARVED = 1;
    /** So much land around the town goes to a world. The next town is not much farther away. */
    private static final int AROUND = 50;
    /** The towns of a world are up to so many ages younger, and have this much to build with. */
    private static final int YOUNGER = 2;
    private static final int START_STOCK = 1200;

    private final Realm old;
    private final Realm realm;
    /** The place of the old map on the new one. */
    private final int left;
    private final int top;
    /** All numbers of the old map become larger by this. */
    private final int shift;
    private final Site from;

    private Valley(Realm old, Realm realm) {
        this.old = old;
        this.realm = realm;
        from = centre(old);
        Site to = centre(realm);
        left = realm.isWorld() ? to.x - from.x : Math.clamp((long) to.x - from.x, 0, realm.size - old.size);
        top = realm.isWorld() ? to.y - from.y : Math.clamp((long) to.y - from.y, 0, realm.size - old.size);
        shift = realm.nextId;
        realm.nextId += old.nextId;
    }

    static Realm widen(Realm old, long seed, int size, int rivals, Level level) {
        Realm realm = new Realm(seed, size, rivals, level, old.lords.getFirst().folk);
        if (realm.isWorld()) raise(realm, old.lords.getFirst().age, new Random(seed));
        else for (int i = 0; i < HEAD_START; i++) realm.advance();
        for (Rival rival : realm.rivals) rival.rest(PEACE);
        new Valley(old, realm).move();
        return realm;
    }

    /** A strong town must not come among 99 villages of the first age. */
    private static void raise(Realm realm, Age age, Random random) {
        for (Lord lord : realm.lords.subList(1, realm.lords.size())) {
            lord.age = Age.values()[Math.max(0, age.ordinal() - random.nextInt(YOUNGER + 1))];
            for (int i = 0; i < lord.stock.length; i++) lord.stock[i] += START_STOCK * lord.age.ordinal();
            for (Site site : realm.census.sites(lord.id)) {
                if (site.structure == Structure.TOWN_CENTER) site.level = Upgrades.first(lord.age);
                site.improve(lord.age);
            }
        }
    }

    private static Site centre(Realm realm) {
        return Objects.requireNonNull(realm.centre(Realm.PLAYER));
    }

    private void move() {
        Hollow.leave(realm);
        clear();
        land();
        for (Node node : old.nodes.values()) if (isInside(node.x, node.y)) move(node);
        for (Site site : old.sites.values()) if (isComing(site)) move(site);
        for (Unit unit : old.units.values()) if (unit.owner <= Realm.PLAYER) move(unit);
        realm.sea = new Sea(realm);
        new Clans(old, old.lords.getFirst()).depart();
        realm.meetAgain(Realm.PLAYER);
        lord();
        for (Unit unit : List.copyOf(realm.units.values())) free(unit);
        if (realm.isWorld()) World.join(realm);
        else for (Site site : List.copyOf(realm.sites.values())) if (site.owner > 0 && site.structure == Structure.TOWN_CENTER) connect(site);
        Hollow.settle(realm, realm.nextId);
    }

    /** False for the other towns of the old map, and for a building that is too far from the town. The player gets its price back. */
    private boolean isComing(Site site) {
        if (site.owner > Realm.PLAYER || site.structure.isEternal()) return false;
        int last = site.structure.size - 1;
        if (!realm.isWorld() || isInside(site.x, site.y) && isInside(site.x + last, site.y + last)) return true;
        Lord lord = old.lords.getFirst();
        if (site.owner == Realm.PLAYER) lord.refund(site.paid());
        return false;
    }

    /** True for a tile of the old map that comes to the new one. The edge is not straight, so nobody sees a square. */
    private boolean isInside(int x, int y) {
        double edge = 3 + 1.6 * Math.sin(x * .31) + 1.2 * Math.sin(y * .37 + 1);
        if (realm.isWorld() && Math.hypot(x - from.centreX(), y - from.centreY()) > AROUND - edge) return false;
        return x > edge && y > edge && x < old.size - 1 - edge && y < old.size - 1 - edge;
    }

    private boolean isMoved(int x, int y) {
        return isInside(x - left, y - top);
    }

    /** Everything of the player and everything on the ground of the old map goes away. */
    private void clear() {
        for (Unit unit : List.copyOf(realm.units.values())) {
            boolean isWildHere = unit.owner == Realm.WILD && isMoved(unit.tileX(), unit.tileY());
            if (unit.owner == Realm.PLAYER || isWildHere) realm.units.remove(unit.id);
        }
        for (Site site : List.copyOf(realm.sites.values())) {
            boolean isHere = isMoved(site.x, site.y) || isMoved(site.x + site.structure.size - 1, site.y + site.structure.size - 1);
            if (site.owner == Realm.PLAYER || isHere) realm.remove(site);
        }
        for (Node node : List.copyOf(realm.nodes.values())) if (isMoved(node.x, node.y)) realm.remove(node);
    }

    private void land() {
        for (int y = 0; y < old.size; y++) {
            for (int x = 0; x < old.size; x++) if (isInside(x, y)) realm.land[(y + top) * realm.size + x + left] = old.terrain(x, y);
        }
        // A river that ends here becomes a lake with a beach.
        for (int y = Math.max(1, top); y < Math.min(realm.size - 1, top + old.size); y++) {
            for (int x = Math.max(1, left); x < Math.min(realm.size - 1, left + old.size); x++) {
                boolean isBeach = realm.terrain(x, y) == Terrain.GRASS && (isWater(x - 1, y) || isWater(x + 1, y) || isWater(x, y - 1) || isWater(x, y + 1));
                if (isBeach) realm.land[y * realm.size + x] = Terrain.SAND;
            }
        }
    }

    private boolean isWater(int x, int y) {
        return realm.terrain(x, y).isWet();
    }

    private void move(Node node) {
        Node copy = new Node(node.id + shift, node.growth, node.x + left, node.y + top);
        copy.amount = node.amount;
        copy.revision = ++realm.revision;
        realm.put(copy);
    }

    private void move(Site site) {
        for (int y = site.y; y < site.y + site.structure.size; y++) {
            for (int x = site.x; x < site.x + site.structure.size; x++) {
                Node node = realm.nodeAt(x + left, y + top);
                if (node != null) realm.remove(node);
                realm.land[(y + top) * realm.size + x + left] = old.terrain(x, y);
            }
        }
        Site copy = new Site(site.id + shift, site.owner, site.structure, site.x + left, site.y + top);
        copy.hp = site.hp;
        copy.most = site.most;
        copy.paid = site.paid;
        copy.work = site.work;
        copy.isReady = site.isReady;
        copy.queue.addAll(site.queue);
        copy.progress = site.progress;
        copy.level = site.level;
        if (site.levelAt > 0) copy.levelAt = site.levelAt + realm.ticks() - old.ticks();
        if (site.rallyX >= 0) {
            copy.rallyX = site.rallyX + left;
            copy.rallyY = site.rallyY + top;
        }
        if (site.rallyNode != 0) copy.rallyNode = site.rallyNode + shift;
        for (Unit guard : site.guards) {
            Unit soldier = new Unit(guard.id + shift, guard.owner, guard.kind, guard.x + left, guard.y + top);
            soldier.hp = guard.hp;
            copy.guards.add(soldier);
        }
        realm.put(copy);
    }

    private void move(Unit unit) {
        if (unit.horde > 0 || unit.kind == Kind.LURKER || unit.kind.isDemon() || unit.kind.isStory()) return;
        if (unit.pet != null) {
            // It comes again beside its hero.
            unit.pet.unit = 0;
            return;
        }
        Unit copy = new Unit(unit.id + shift, unit.owner, unit.kind, unit.x + left, unit.y + top);
        copy.hp = unit.hp;
        copy.homeX = unit.homeX + left;
        copy.homeY = unit.homeY + top;
        copy.load = unit.load;
        copy.amount = unit.amount;
        boolean isWork = unit.task == Task.GATHER || unit.task == Task.CARRY || unit.task == Task.BUILD;
        if (isWork) {
            copy.task = unit.task;
            copy.target = unit.target + shift;
        }
        if (unit.job != 0) {
            copy.job = unit.job + shift;
            copy.jobGrowth = unit.jobGrowth;
            copy.jobX = unit.jobX + left;
            copy.jobY = unit.jobY + top;
            if (!isWork) {
                copy.task = Task.GATHER;
                copy.target = copy.job;
            }
        }
        Venture.move(unit, copy);
        copy.squad = unit.squad;
        copy.isCalled = unit.isCalled;
        copy.isRoaming = unit.isRoaming;
        copy.hero = unit.hero;
        if (unit.crew != null) copy.crew = unit.crew.moved(shift);
        if (unit.hero != null) unit.hero.unit = copy.id;
        realm.enlist(copy);
    }

    private void lord() {
        Lord lord = old.lords.getFirst();
        Sight known = new Sight(realm.size);
        for (int y = 0; y < old.size; y++) for (int x = 0; x < old.size; x++) if (lord.known.has(x, y) && (!realm.isWorld() || isInside(x, y))) known.add(x + left, y + top);
        lord.known = known;
        lord.view = new Sight(realm.size);
        lord.exploredRevision = ++realm.revision;
        lord.lastAlarm = realm.ticks();
        lord.ageAt = realm.ticks();
        lord.notices.clear();
        for (Hero hero : lord.heroes) {
            hero.readyAt = 0;
            hero.powerAt = 0;
        }
        for (Squad squad : lord.squads) squad.endsAt += realm.ticks() - old.ticks();
        lord.boardUntil = 0;
        lord.eggs.replaceAll(e -> e.sooner(old.ticks() - realm.ticks()));
        for (Pet pet : lord.pets) pet.readyAt = 0;
        lord.feastFrom = lord.deeds[realm.season.duty.ordinal()];
        // The place of the treasure is not on this map.
        if (lord.hunt != null) lord.pieces += Treasure.PIECES;
        lord.hunt = null;
        // The tournament stays behind, and its hero is at home.
        if (old.tale != null && old.tale.hero != null) lord.hero(old.tale.hero).unit = 0;
        if (lord.delve != null) {
            lord.delve.shift(left, top, old.size, realm.size);
            lord.delve.readyAt = lord.delve.time(realm);
            lord.delve.cryUntil = 0;
            lord.delve.hits.clear();
        }
        lord.ringAt = new int[Realm.WORLD_RIVALS + 1];
        lord.estate.move(realm.ticks() - old.ticks());
        lord.waresUntil += realm.ticks() - old.ticks();
        lord.feastUntil += realm.ticks() - old.ticks();
        lord.drumsUntil += realm.ticks() - old.ticks();
        lord.shop.masonsUntil += realm.ticks() - old.ticks();
        Set<Integer> seen = new LinkedHashSet<>();
        for (int id : lord.seen) seen.add(id + shift);
        lord.seen = seen;
        lord.heard.clear();
        for (int i = 0; i < lord.heroes.size(); i++) if (lord.heroes.get(i).unit > 0 && realm.units.get(lord.heroes.get(i).unit) == null) lord.heroes.get(i).unit = 0;
        realm.lords.set(Realm.PLAYER, lord);
        lord.plot.move();
        realm.plots = new Plots(realm);
        new Ornaments(realm, lord).arrive(left, top, this::isInside);
        for (Lord other : realm.lords.subList(1, realm.lords.size())) other.seen.removeIf(id -> !realm.sites.containsKey(id));
        lord.tell(Notice.Tone.GOOD, realm.isWorld() ? "Your town is in the world now. 99 other towns live here." : "Your valley is part of a larger land now. Other towns live here too.", -1, -1);
        new Conquest(realm, lord).leave();
        new Fairs(realm, lord).move();
    }

    /** Nobody can stand in the water or in a tree of the other map. */
    private void free(Unit unit) {
        boolean isShip = unit.kind.isShip();
        if (realm.isWorld() && unit.owner == Realm.PLAYER && !isInside(unit.tileX() - left, unit.tileY() - top)) {
            Site home = centre(realm);
            unit.x = home.centreX();
            unit.y = home.y + home.structure.size + 1.0;
        }
        if (isShip ? realm.isWater(unit.tileX(), unit.tileY()) : realm.isOpen(unit.tileX(), unit.tileY())) return;
        int tile = realm.freeTile(Math.clamp(unit.tileX(), 0, realm.size - 1), Math.clamp(unit.tileY(), 0, realm.size - 1), isShip);
        unit.x = tile % realm.size + .5;
        unit.y = tile / realm.size + .5;
        unit.stand();
    }

    /** Makes a way to a rival if there is none. */
    private void connect(Site town) {
        Site home = centre(realm);
        int tile = realm.freeTile(home.x - 1, home.y + home.structure.size + 1);
        if (realm.hasWay(town, tile)) return;
        double startX = tile % realm.size + .5;
        double startY = tile / realm.size + .5;
        double length = Math.hypot(town.x - startX, town.y - startY);
        List<Node> trees = new ArrayList<>();
        for (double t = 0; t <= length; t += .5) {
            int cx = (int) (startX + (town.x - startX) * t / length);
            int cy = (int) (startY + (town.y - startY) * t / length);
            for (int y = cy - CARVED; y <= cy + CARVED; y++) {
                for (int x = cx - CARVED; x <= cx + CARVED; x++) {
                    if (!realm.isInside(x, y)) continue;
                    if (isWater(x, y)) realm.land[y * realm.size + x] = Terrain.FORD;
                    Node node = realm.nodeAt(x, y);
                    if (node != null && node.growth == Growth.TREE) trees.add(node);
                }
            }
        }
        for (Node tree : trees) if (realm.nodes.containsKey(tree.id)) realm.remove(tree);
    }
}
