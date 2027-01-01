package org.hsh.games.aoe.realm;

import java.util.Comparator;
import java.util.List;

/** Trade carts and merchant ships. They go to the market of a friend, take goods there, and bring gold home. */
final class Caravans {
    /** The part of the gold that the friend gets too. */
    private static final double SHARE = .25;
    /** The trust that each visit brings. */
    private static final double VISIT_TRUST = .6;
    /** One of so many seconds on a dangerous road brings bandits. */
    private static final int AMBUSH = 700;
    private static final int AMBUSH_GAP = 7;

    private final Realm realm;

    Caravans(Realm realm) {
        this.realm = realm;
    }

    /** Gold for one trip. A long way brings more for each tile, because it has more danger. */
    static int gold(double distance) {
        return (int) Math.round(distance * (.6 + distance / 500));
    }

    static boolean isPlace(Kind trader, Structure structure) {
        return trader == Kind.MERCHANT_SHIP ? structure == Structure.DOCK : structure == Structure.MARKET || structure == Structure.TOWN_CENTER;
    }

    /** The own place that is nearest to a point, or null. A cart starts at a market and not at a town center. */
    Site home(int owner, Kind trader, double x, double y) {
        return realm.census.sites(owner).stream().filter(s -> s.owner == owner && s.isReady && s.structure == trader.home)
                .min(Comparator.comparingDouble(s -> Math.hypot(s.centreX() - x, s.centreY() - y))).orElse(null);
    }

    Reply send(Lord lord, List<Unit> group, Site site) {
        List<Unit> traders = group.stream().filter(u -> u.kind.isTrader()).toList();
        if (traders.isEmpty()) return Reply.no("Only carts and merchant ships trade.");
        List<Unit> fit = traders.stream().filter(u -> isPlace(u.kind, site.structure)).toList();
        if (fit.isEmpty()) return Reply.no(traders.getFirst().kind == Kind.CART ? "A cart goes to a market or a town center." : "A merchant ship goes to a dock.");
        if (!site.isReady) return Reply.no("This building is not complete.");
        if (site.owner == lord.id) {
            List<Unit> loaded = fit.stream().filter(u -> u.amount > 0 && u.kind.home == site.structure).toList();
            if (loaded.isEmpty()) return Reply.no("Choose the market or the dock of another town.");
            loaded.forEach(u -> go(u, site, u.partner));
            return Reply.OK;
        }
        String name = realm.lords.get(site.owner).name();
        if (realm.isEnemy(lord.id, site.owner)) return Reply.no("Make a truce with " + name + " first.");
        if (fit.stream().anyMatch(u -> home(lord.id, u.kind, u.x, u.y) == null)) return Reply.no("You need this building: " + fit.getFirst().kind.home.label.toLowerCase() + ".");
        for (Unit unit : fit) go(unit, unit.amount > 0 ? home(lord.id, unit.kind, unit.x, unit.y) : site, site.id);
        return Reply.OK;
    }

    private void go(Unit unit, Site site, int partner) {
        unit.rest();
        unit.task = Task.TRADE;
        unit.target = site.id;
        unit.partner = partner;
    }

    void advance(Unit unit) {
        Site goal = realm.sites.get(unit.target);
        boolean isLoaded = unit.amount > 0;
        boolean isGood = goal != null && (isLoaded ? goal.owner == unit.owner : goal.owner != unit.owner && !realm.isEnemy(unit.owner, goal.owner));
        if (!isGood) {
            turn(unit);
            return;
        }
        if (Realm.gap(unit, goal.x, goal.y, goal.structure.size) > 1) {
            if (unit.way == null && !realm.route(unit, goal.x, goal.y, goal.structure.size, 1)) stop(unit, "A trader finds no way.");
            else realm.walk(unit);
            return;
        }
        if (isLoaded) unload(unit);
        else load(unit, goal);
        if (unit.task == Task.TRADE) turn(unit);
    }

    /** Goes to the other end of its way. */
    private void turn(Unit unit) {
        if (unit.amount > 0) {
            Site home = home(unit.owner, unit.kind, unit.x, unit.y);
            if (home == null) stop(unit, "A trader has no home.");
            else go(unit, home, unit.partner);
            return;
        }
        Site partner = realm.sites.get(unit.partner);
        if (partner != null && !realm.isEnemy(unit.owner, partner.owner)) go(unit, partner, partner.id);
        else if (unit.partner == 0) unit.rest();
        else stop(unit, "A trade route is closed.");
    }

    void stop(Unit unit, String text) {
        unit.rest();
        realm.lords.get(unit.owner).tell(Notice.Tone.NEWS, text, unit.x, unit.y);
    }

    private void load(Unit unit, Site market) {
        Site home = home(unit.owner, unit.kind, market.centreX(), market.centreY());
        if (home == null) {
            stop(unit, "A trader has no home.");
            return;
        }
        unit.load = Stuff.GOLD;
        double more = 1 + realm.upgrades.best(unit.owner, Structure.MARKET) + realm.lords.get(unit.owner).gain(Research.TRADE_ROUTES) + (unit.kind == Kind.CART ? realm.lords.get(unit.owner).atlas.good(Isle.CORAL) : 0);
        unit.amount = Math.max(1, (int) Math.round(more * gold(Math.hypot(home.centreX() - market.centreX(), home.centreY() - market.centreY()))));
        realm.lords.get(market.owner).stock[Stuff.GOLD.ordinal()] += unit.amount * SHARE;
        realm.bond(unit.owner, market.owner).trust(market.owner, VISIT_TRUST);
    }

    /** Also for what a cart brings from a deal. */
    void unload(Unit unit) {
        Lord lord = realm.lords.get(unit.owner);
        lord.stock[unit.load.ordinal()] += unit.amount;
        lord.brought[unit.load.ordinal()] += unit.amount;
        if (unit.load == Stuff.GOLD) lord.traded += unit.amount;
        lord.fair.did(Merit.LOAD, 1);
        if (unit.owner == Realm.PLAYER) {
            lord.gems += Venture.of(unit).gems;
            unit.venture.count(unit.load, unit.amount);
        }
        unit.amount = 0;
        unit.load = null;
    }

    /** One time each second. Bandits wait for a cart with gold that is far from every town. */
    void ambush() {
        for (Unit unit : List.copyOf(realm.units.values())) {
            if (unit.kind != Kind.CART || unit.amount == 0 || isSafe(unit) || realm.wildLuck.nextInt(AMBUSH) != 0) continue;
            double turn = realm.wildLuck.nextDouble() * 2 * Math.PI;
            int tile = realm.freeTile(Math.clamp((int) (unit.x + Math.cos(turn) * AMBUSH_GAP), 1, realm.size - 2), Math.clamp((int) (unit.y + Math.sin(turn) * AMBUSH_GAP), 1, realm.size - 2));
            int count = 2 + realm.wildLuck.nextInt(2);
            for (int i = 0; i < count; i++) {
                Unit bandit = realm.add(Realm.WILD, i == 2 ? Kind.BANDIT_ARCHER : Kind.BANDIT, tile % realm.size + .3 + .2 * i, tile / realm.size + .5);
                bandit.isRoaming = true;
            }
            realm.lords.get(unit.owner).tell(Notice.Tone.ALARM, "Bandits wait for your cart.", unit.x, unit.y);
        }
    }

    private boolean isSafe(Unit unit) {
        return realm.sites.values().stream().anyMatch(s -> s.owner >= 0 && s.structure == Structure.TOWN_CENTER && Math.hypot(s.centreX() - unit.x, s.centreY() - unit.y) < 2 * Wilds.HEART);
    }

    /** A trader fell. Its load goes to the town that defeated it, and bandits keep it for themselves. {@link Battle} gives the gold. */
    void lose(Unit unit, int by) {
        Lord lord = realm.lords.get(unit.owner);
        boolean isLoaded = unit.amount > 0;
        String load = isLoaded ? unit.amount + " " + unit.load.label.toLowerCase() : "";
        String gems = isLoaded && unit.venture != null && unit.venture.gems > 0 ? " and " + unit.venture.gems + " gems" : "";
        lord.tell(Notice.Tone.ALARM, (by >= 0 ? realm.lords.get(by).name() + " robs" : "You lose") + (unit.kind == Kind.CART ? (by >= 0 ? " your cart" : " a cart") : (by >= 0 ? " your ship" : " a merchant ship")) + (isLoaded ? " with " + load + gems : "") + ".", unit.x, unit.y);
        if (by < 0 || !isLoaded) return;
        if (unit.load != Stuff.GOLD) realm.lords.get(by).stock[unit.load.ordinal()] += unit.amount;
        realm.lords.get(by).tell(Notice.Tone.GOOD, "You rob a trader of " + lord.name() + ": " + load + ".", unit.x, unit.y);
    }
}
