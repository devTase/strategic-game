package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The work of the villagers: gather, carry and build. */
final class Labour {
    static final int LOAD = 10;
    /** A villager can touch things that are this far from its place. */
    private static final double TOUCH = .95;
    /** A villager looks for a new tree or mine in this distance from the old one. */
    private static final double SEARCH = 14;
    private static final double SEARCH_SITE = 12;
    /** A piece of a wall with a builder is this many tiles worse than a free one. */
    private static final double SHARED_PIECE = 6;
    /** Each worker at the same tree makes it this many tiles worse. */
    private static final double SHARE = 1.2;
    private static final int TRIES = 6;
    /** A repair is this much slower than new work. */
    private static final double REPAIR = .22;

    private final Realm realm;

    Labour(Realm realm) {
        this.realm = realm;
    }

    /** Starts to work at a node, or at a similar one near it if many others are there. */
    boolean start(Unit unit, Node node) {
        unit.rest();
        unit.job = node.id;
        unit.jobGrowth = node.growth;
        unit.jobX = node.x;
        unit.jobY = node.y;
        return next(unit, 5);
    }

    void startFarm(Unit unit, Site farm) {
        unit.rest();
        unit.job = farm.id;
        unit.jobGrowth = null;
        unit.task = Task.GATHER;
        unit.target = farm.id;
    }

    /** For a new villager: work at the rally point. The node can be gone by now. */
    void sendTo(Unit unit, Node node, double x, double y) {
        if (node != null && canWork(unit, node)) {
            start(unit, node);
            return;
        }
        Site farm = realm.siteAt((int) x, (int) y);
        if (farm != null && farm.structure == Structure.FARM && farm.isReady && farmer(farm, unit) == null) startFarm(unit, farm);
        else realm.send(List.of(unit), x, y);
    }

    /** The villager that has this farm. */
    Unit farmer(Site farm, Unit except) {
        return realm.census.units(farm.owner).stream().filter(u -> u != except && u.job == farm.id).findFirst().orElse(null);
    }

    /** Finds the best node of the same type near the last one. */
    private boolean next(Unit unit, double distance) {
        Sight known = realm.lords.get(unit.owner).known;
        record Choice(Node node, double score) {
        }
        List<Choice> choices = near(unit.jobX, unit.jobY, distance).stream()
                .filter(n -> n.growth == unit.jobGrowth && known.has(n.x, n.y))
                .filter(n -> canWork(unit, n) && (unit.kind.isShip() || hasOpenSide(n)))
                .map(n -> new Choice(n, Math.hypot(n.x - unit.jobX, n.y - unit.jobY) + SHARE * workers(n, unit)
                        + .15 * Math.hypot(n.x + .5 - unit.x, n.y + .5 - unit.y)))
                .sorted(Comparator.comparingDouble(Choice::score)).limit(TRIES).toList();
        for (Choice choice : choices) {
            Node node = choice.node;
            if (!touches(unit, node.x, node.y, 1) && !route(unit, node.x, node.y, 1, 1)) continue;
            unit.task = Task.GATHER;
            unit.target = unit.job = node.id;
            unit.jobX = node.x;
            unit.jobY = node.y;
            return true;
        }
        return false;
    }

    /** Boats take fish, and villagers all the rest. */
    static boolean canWork(Unit unit, Node node) {
        return node.growth.stuff != null && unit.kind.isShip() == (node.growth == Growth.FISH);
    }

    private List<Node> near(double x, double y, double distance) {
        List<Node> nodes = new ArrayList<>();
        for (int ty = (int) (y - distance); ty <= y + distance; ty++) {
            for (int tx = (int) (x - distance); tx <= x + distance; tx++) {
                Node node = Math.hypot(tx - x, ty - y) <= distance ? realm.nodeAt(tx, ty) : null;
                if (node != null) nodes.add(node);
            }
        }
        return nodes;
    }

    private long workers(Node node, Unit except) {
        return realm.census.units(except.owner).stream().filter(u -> u != except && u.job == node.id).count();
    }

    boolean hasOpenSide(Node node) {
        for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) if (realm.isOpen(node.x + dx, node.y + dy)) return true;
        return false;
    }

    /** Starts the way to a work place. False if there is none. */
    private boolean route(Unit unit, int x, int y, int size, int reach) {
        if (!realm.route(unit, x, y, size, reach)) return false;
        // A worker at the far edge of the correct tile cannot touch its work, so it goes to the middle of the tile.
        if (unit.way.length == 0) unit.way = new int[]{unit.tileY() * realm.size + unit.tileX()};
        return true;
    }

    private static boolean touches(Unit unit, int x, int y, int size) {
        return Realm.gap(unit, x, y, size) <= TOUCH;
    }

    void gather(Unit unit) {
        Site farm = realm.sites.get(unit.target);
        if (farm != null) {
            farm(unit, farm);
            return;
        }
        Node node = realm.nodes.get(unit.target);
        if (node == null) {
            unit.stand();
            if (unit.jobGrowth != null && next(unit, SEARCH)) return;
            if (unit.amount > 0 && carryHome(unit)) unit.job = 0;
            else end(unit);
            return;
        }
        if (!touches(unit, node.x, node.y, 1)) {
            if (unit.way == null && !route(unit, node.x, node.y, 1, 1)) {
                if (!next(unit, SEARCH)) end(unit);
                return;
            }
            realm.walk(unit);
            return;
        }
        // To the centre of the tile first, so people do not work on top of each other.
        if (unit.way != null && !realm.walk(unit)) return;
        int pace = node.growth == Growth.FISH ? node.growth.pace * 100 / realm.season.fish : node.growth.pace;
        if (piece(unit, node.growth.stuff, pace)) realm.take(node);
    }

    private void farm(Unit unit, Site farm) {
        if (farm.structure != Structure.FARM || !farm.isReady || farmer(farm, unit) != null) {
            Site other = realm.census.sites(unit.owner).stream()
                    .filter(s -> s.owner == unit.owner && s.structure == Structure.FARM && s.isReady && farmer(s, unit) == null)
                    .filter(s -> Math.hypot(s.x - farm.x, s.y - farm.y) < SEARCH_SITE)
                    .min(Comparator.comparingDouble(s -> Math.hypot(s.x - farm.x, s.y - farm.y))).orElse(null);
            if (other == null) end(unit);
            else startFarm(unit, other);
            return;
        }
        boolean isInside = farm.covers(unit.tileX(), unit.tileY());
        if (!isInside && unit.way == null && !route(unit, farm.x, farm.y, farm.structure.size, 0)) {
            end(unit);
            return;
        }
        if (unit.way != null && !realm.walk(unit) || !isInside) return;
        // In the winter the farmer waits for the spring.
        int work = realm.might.farm(realm.lords.get(unit.owner));
        if (work > 0 && piece(unit, Stuff.FOOD, (int) Math.round(Growth.FARM_PACE * 100.0 / work / (1 + Upgrades.bonus(farm)))) && unit.amount % 4 == 0 && unit.task == Task.GATHER) {
            realm.routeNear(unit, farm.x + realm.random.nextInt(farm.structure.size), farm.y + realm.random.nextInt(farm.structure.size));
        }
    }

    /** One tick of work. True if the villager has a new piece. */
    private boolean piece(Unit unit, Stuff stuff, int pace) {
        if (unit.load != stuff) {
            unit.load = stuff;
            unit.amount = 0;
            unit.wait = pace;
        }
        if (unit.amount >= realm.might.load(unit)) {
            if (!carryHome(unit)) end(unit);
            return false;
        }
        if (unit.wait > 0) return false;
        unit.wait = realm.might.pace(unit, stuff, pace);
        unit.amount++;
        if (unit.amount >= realm.might.load(unit) && !carryHome(unit)) end(unit);
        return true;
    }

    /** Starts the way to the nearest building that takes the load. */
    private boolean carryHome(Unit unit) {
        List<Site> places = realm.census.sites(unit.owner).stream()
                .filter(s -> s.owner == unit.owner && s.isReady && s.structure.takes().contains(unit.load) && (s.structure == Structure.DOCK) == unit.kind.isShip())
                .sorted(Comparator.comparingDouble(s -> Realm.gap(unit, s.x, s.y, s.structure.size))).limit(3).toList();
        for (Site place : places) if (deliver(unit, place)) return true;
        return false;
    }

    boolean deliver(Unit unit, Site place) {
        unit.stand();
        if (!touches(unit, place.x, place.y, place.structure.size) && !route(unit, place.x, place.y, place.structure.size, 1)) return false;
        unit.task = Task.CARRY;
        unit.target = place.id;
        return true;
    }

    void carry(Unit unit) {
        Site place = realm.sites.get(unit.target);
        if (place == null) {
            if (!carryHome(unit)) end(unit);
            return;
        }
        if (!touches(unit, place.x, place.y, place.structure.size)) {
            if (unit.way == null && !route(unit, place.x, place.y, place.structure.size, 1)) end(unit);
            else realm.walk(unit);
            return;
        }
        realm.lords.get(unit.owner).stock[unit.load.ordinal()] += unit.amount * (place.structure.perk() == Perk.STORE ? 1 + Upgrades.bonus(place) : 1);
        realm.lords.get(unit.owner).brought[unit.load.ordinal()] += unit.amount;
        realm.lords.get(unit.owner).did(Duty.values()[unit.load.ordinal()], unit.amount);
        unit.amount = 0;
        unit.load = null;
        unit.stand();
        resume(unit);
    }

    /** Back to the work from before the way home or the fight. */
    void resume(Unit unit) {
        if (unit.job == 0) {
            unit.rest();
            return;
        }
        unit.stand();
        unit.task = Task.GATHER;
        unit.target = unit.job;
    }

    void end(Unit unit) {
        unit.rest();
        unit.job = 0;
    }

    void startBuilding(Unit unit, Site site) {
        unit.rest();
        unit.job = 0;
        unit.task = Task.BUILD;
        unit.target = site.id;
    }

    void build(Unit unit) {
        Site site = realm.sites.get(unit.target);
        if (site == null || site.isReady && !site.isDamaged()) {
            after(unit, site);
            return;
        }
        if (!touches(unit, site.x, site.y, site.structure.size) || !site.isFlat() && site.covers(unit.tileX(), unit.tileY())) {
            if (unit.way == null && !route(unit, site.x, site.y, site.structure.size, 1)) end(unit);
            else realm.walk(unit);
            return;
        }
        if (unit.way != null && !realm.walk(unit)) return;
        if (site.isReady) {
            site.hp = Math.min(site.most, site.hp + REPAIR * (1 + realm.lords.get(site.owner).gain(Research.REPAIR_CREWS)) * site.most / site.structure.work);
            return;
        }
        long builders = realm.census.units(site.owner).stream().filter(u -> u.task == Task.BUILD && u.target == site.id && u.way == null).count();
        // Two builders are faster than one, but not two times as fast.
        double part = 3.0 / (builders + 2) * (1 + realm.lords.get(site.owner).gain(Research.CRANES) + realm.lords.get(site.owner).atlas.good(Isle.TURTLE) + Parcels.masons(realm.lords.get(site.owner), realm.ticks()));
        site.work += part;
        site.hp = Math.min(site.most, site.hp + part * site.most * .9 / site.structure.work);
        if (site.work < site.structure.work) return;
        site.finish();
        if (site.structure.isPiece()) {
            finishWall(unit, site);
            return;
        }
        realm.lords.get(site.owner).did(Duty.BUILD, 1);
        // The first hero comes with the hall.
        if (site.structure == Structure.HERO_HALL && realm.lords.get(site.owner).heroes.isEmpty()) realm.fortune.card(realm.lords.get(site.owner), Rarity.COMMON, site.centreX(), site.centreY());
        realm.lords.get(site.owner).tell(Notice.Tone.NEWS, site.structure.label(realm.lords.get(site.owner).age) + " complete.", site.centreX(), site.centreY());
        after(unit, site);
    }

    /** One piece of a wall. The player hears only about the last one. */
    private void finishWall(Unit unit, Site piece) {
        after(unit, piece);
        if (piece.structure.isBarrier()) realm.clear(piece);
        if (realm.census.sites(piece.owner).stream().anyMatch(s -> s.owner == piece.owner && !s.isReady && s.structure.isPiece())) return;
        Lord lord = realm.lords.get(piece.owner);
        lord.did(Duty.BUILD, 1);
        lord.tell(Notice.Tone.NEWS, piece.structure.label(lord.age) + " complete.", piece.centreX(), piece.centreY());
    }

    /** Builders share a wall: each one takes a piece that nobody builds. */
    private double share(Site site, Unit unit) {
        return site.structure.isPiece() && realm.census.units(site.owner).stream().anyMatch(u -> u != unit && u.task == Task.BUILD && u.target == site.id) ? SHARED_PIECE : 0;
    }

    /** A builder looks for the work that fits to the new building. */
    private void after(Unit unit, Site done) {
        end(unit);
        double x = done != null ? done.centreX() : unit.x;
        double y = done != null ? done.centreY() : unit.y;
        Site open = realm.census.sites(unit.owner).stream().filter(s -> s.owner == unit.owner && !s.isReady)
                .filter(s -> Math.hypot(s.centreX() - x, s.centreY() - y) < SEARCH_SITE)
                .min(Comparator.comparingDouble(s -> Math.hypot(s.centreX() - x, s.centreY() - y) + share(s, unit))).orElse(null);
        if (open != null) {
            startBuilding(unit, open);
            return;
        }
        // Who helped with the last piece of a wall can still stand on it.
        if (!realm.isOpen(unit.tileX(), unit.tileY(), unit.owner)) {
            realm.stepOut(unit);
            return;
        }
        if (done == null) return;
        if (done.structure == Structure.FARM) {
            if (farmer(done, unit) == null) startFarm(unit, done);
            return;
        }
        if (done.structure == Structure.TOWN_CENTER || done.structure == Structure.DOCK) return;
        Sight known = realm.lords.get(unit.owner).known;
        near(x - .5, y - .5, 8).stream().filter(n -> done.structure.takes().contains(n.growth.stuff) && known.has(n.x, n.y))
                .min(Comparator.comparingDouble(n -> Math.hypot(n.x + .5 - x, n.y + .5 - y)))
                .ifPresent(n -> {
                    if (!start(unit, n)) end(unit);
                });
    }
}
