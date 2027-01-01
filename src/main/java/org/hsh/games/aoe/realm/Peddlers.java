package org.hsh.games.aoe.realm;

import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

/**
 * Trade carts of the player that look for deals. Small camps with goods appear around the markets and go away with time. A
 * cart takes the best one, brings its load home and goes out again, until it gets a different order.
 */
final class Peddlers {
    /** Deals on the map: some for a town with a market, and one more for each cart that looks for them. */
    static final int LEAST = 4;
    static final int MOST = 16;
    /** Ticks between two new deals, and between two with gems. */
    private static final int GAP = 80;
    private static final int RARE_GAP = 6000;
    /** The shortest time that a deal stays. The longest one is two times this. */
    private static final int STAY = 2400;
    /** Tiles between a market and its deals. */
    private static final double NEAR = 16;
    private static final double FAR = 75;
    /** A deal can be so many tiles outside the known land. */
    private static final int BEYOND = 8;
    private static final double DEAL_GAP = 9;
    /** No deal is nearer to a building, or to the town center of somebody else. */
    private static final int SITE_GAP = 5;
    private static final double TOWN_GAP = 30;
    /** What a dangerous deal gives more. An enemy or a town at war is in this distance. */
    static final double RISK = .2;
    private static final double RISK_RANGE = 18;
    private static final double RISK_TOWN = 55;
    /** Nobody makes a camp beside an enemy, and no cart goes to a camp when the town sees an enemy there. */
    private static final double FEAR = 8;
    private static final int TRIES = 40;
    /** Ticks between two looks of a cart for a deal, for the loading, and after a search without a way. */
    private static final int LOOK = 30;
    private static final int LOADING = 20;
    private static final int LOST = 100;
    private static final int CLOSED = 1200;
    /** The need for a good falls with the stock, and a longer way makes a deal worse. These make small numbers less important. */
    private static final double STOCK = 150;
    private static final double WAY = 40;
    private static final double GEMS_WISH = 2;

    private final Realm realm;
    private final Bargains board;

    Peddlers(Realm realm) {
        this.realm = realm;
        if (realm.bargains == null) realm.bargains = new Bargains();
        board = realm.bargains;
    }

    /** The load of a deal, from its way to the market. {@code bonus} comes from the level of the market. */
    static int amount(Stall stall, double distance, boolean isDangerous, double bonus) {
        return Math.max(1, (int) Math.round(Caravans.gold(distance) * stall.part * (isDangerous ? 1 + RISK : 1) * (1 + bonus)));
    }

    // --- The deals

    /** One time each second. */
    void advance() {
        Lord lord = realm.lords.getFirst();
        board.deals.forEach(this::release);
        board.deals.removeIf(d -> lord.isFallen || d.cart == 0 && (d.until <= realm.ticks() || !isFree(d.x, d.y)));
        if (lord.isFallen || realm.ticks() < board.nextAt) return;
        List<Site> markets = realm.census.sites(lord.id).stream().filter(s -> s.isReady && s.structure == Kind.CART.home).toList();
        long carts = realm.census.units(lord.id).stream().filter(u -> u.task == Task.ROVE).count();
        if (markets.isEmpty() || board.deals.size() >= Math.min(MOST, LEAST + carts)) return;
        board.nextAt = realm.ticks() + GAP;
        appear(lord, markets);
    }

    /** A cart that fell or that has a different order leaves its deal to the others. */
    private void release(Deal deal) {
        if (cart(realm, deal) == null) deal.cart = 0;
    }

    /** The cart that goes to this deal, or null. */
    static Unit cart(Realm realm, Deal deal) {
        Unit cart = realm.units.get(deal.cart);
        return cart != null && cart.task == Task.ROVE && cart.venture.deal == deal.id ? cart : null;
    }

    /** At most one search for a way, because it can be long. */
    private void appear(Lord lord, List<Site> markets) {
        Random luck = board.luck(31L * realm.ticks() + markets.getFirst().x * 1009L + markets.getFirst().y);
        Site market = markets.get(luck.nextInt(markets.size()));
        for (int i = 0; i < TRIES; i++) {
            double turn = luck.nextDouble() * 2 * Math.PI;
            double far = NEAR + luck.nextDouble() * (FAR - NEAR);
            int x = (int) (market.centreX() + Math.cos(turn) * far);
            int y = (int) (market.centreY() + Math.sin(turn) * far);
            if (!isPlace(lord, x, y)) continue;
            if (realm.hasWay(market, y * realm.size + x)) open(lord, luck, x, y);
            return;
        }
    }

    private void open(Lord lord, Random luck, int x, int y) {
        Stall stall = stall(luck);
        if (stall == Stall.PEDDLER) board.rareAt = realm.ticks() + RARE_GAP;
        // The cart brings it to the nearest market, so this is the way that counts.
        Site home = realm.caravans.home(lord.id, Kind.CART, x, y);
        double distance = Math.hypot(home.centreX() - x, home.centreY() - y);
        boolean isDangerous = isDangerous(lord, x, y);
        int amount = amount(stall, distance, isDangerous, realm.upgrades.best(lord.id, Structure.MARKET));
        board.deals.add(new Deal(++board.last, stall, x, y, amount, isDangerous, realm.ticks() + STAY + luck.nextInt(STAY)));
    }

    /** The one that is missing most, so each good is there for a town that needs it. */
    private Stall stall(Random luck) {
        if (board.rareAt == 0) board.rareAt = realm.ticks() + luck.nextInt(RARE_GAP);
        if (realm.ticks() >= board.rareAt) return Stall.PEDDLER;
        int first = luck.nextInt(Stall.PEDDLER.ordinal());
        return Stream.of(Stall.values()).filter(s -> s != Stall.PEDDLER)
                .min(Comparator.<Stall>comparingLong(s -> board.deals.stream().filter(d -> d.stall == s).count()).thenComparingInt(s -> (s.ordinal() + first) % Stall.PEDDLER.ordinal())).orElseThrow();
    }

    /** Dry and open ground, away from all buildings and enemies, in the known land or a little outside of it. */
    private boolean isPlace(Lord lord, int x, int y) {
        if (!realm.isInside(x - BEYOND, y - BEYOND) || !realm.isInside(x + BEYOND, y + BEYOND)) return false;
        if (!isFree(x, y) || realm.plots.isTaken(lord.id, x, y) || !isNearKnown(lord, x, y)) return false;
        for (int ty = y - SITE_GAP; ty <= y + SITE_GAP; ty++) for (int tx = x - SITE_GAP; tx <= x + SITE_GAP; tx++) if (realm.siteAt(tx, ty) != null) return false;
        if (board.deals.stream().anyMatch(d -> Math.hypot((double) d.x - x, (double) d.y - y) < DEAL_GAP)) return false;
        return toTown(lord, x, y, false) > TOWN_GAP && !hasEnemy(lord, x, y, FEAR);
    }

    /** Nothing is on this tile and beside it, and the village of the black tower is not there. */
    private boolean isFree(int x, int y) {
        for (int ty = y - 1; ty <= y + 1; ty++) {
            for (int tx = x - 1; tx <= x + 1; tx++) if (!isOpen(tx, ty)) return false;
        }
        return true;
    }

    private boolean isOpen(int x, int y) {
        return realm.terrain(x, y).canBuild && realm.nodeAt(x, y) == null && realm.siteAt(x, y) == null && !realm.thrones.isTaken(x, y);
    }

    private boolean isNearKnown(Lord lord, int x, int y) {
        for (int ty = y - BEYOND; ty <= y + BEYOND; ty += BEYOND) for (int tx = x - BEYOND; tx <= x + BEYOND; tx += BEYOND) if (lord.known.has(tx, ty)) return true;
        return false;
    }

    /** The distance to the nearest town center of another town, or only of those at war. */
    private double toTown(Lord lord, int x, int y, boolean isWar) {
        return realm.lords.stream().filter(l -> l != lord && !l.isFallen && (!isWar || realm.isEnemy(lord.id, l.id))).map(l -> realm.centre(l.id))
                .mapToDouble(s -> s == null ? Double.MAX_VALUE : Math.hypot(s.centreX() - x, s.centreY() - y)).min().orElse(Double.MAX_VALUE);
    }

    private boolean isDangerous(Lord lord, int x, int y) {
        return hasEnemy(lord, x, y, RISK_RANGE) || toTown(lord, x, y, true) < RISK_TOWN;
    }

    private boolean hasEnemy(Lord lord, int x, int y, double range) {
        return realm.census.near(x, y, range).stream().anyMatch(u -> u.kind.isSoldier() && realm.isEnemy(lord.id, u.owner));
    }

    // --- The carts

    /** A new cart goes out at once, because it has no other work. If its market has a flag, the cart goes there and waits. False for all other units. */
    boolean hire(Unit unit) {
        if (unit.owner != Realm.PLAYER || unit.kind != Kind.CART) return false;
        start(unit);
        return true;
    }

    Reply execute(Lord lord, Order.Peddle order) {
        return switch (order) {
            case Order.Seek o -> send(lord, o.units().stream().distinct().map(realm.units::get).filter(u -> u != null && u.owner == lord.id).toList(), o.deal());
        };
    }

    /** @param wish the number of the deal that the nearest of them takes first, or 0 */
    private Reply send(Lord lord, List<Unit> group, int wish) {
        List<Unit> carts = group.stream().filter(u -> u.kind == Kind.CART).toList();
        if (carts.isEmpty() || lord.id != Realm.PLAYER) return Reply.no("Only trade carts look for deals.");
        if (realm.caravans.home(lord.id, Kind.CART, 0, 0) == null) return Reply.no("You need this building: " + Kind.CART.home.label.toLowerCase() + ".");
        board.deals.forEach(this::release);
        Deal deal = board.deal(wish);
        if (wish != 0 && deal == null) return Reply.no("This deal is gone.");
        if (deal != null && deal.cart != 0 && carts.stream().noneMatch(u -> u.id == deal.cart)) return Reply.no("Another cart goes there already.");
        for (Unit unit : carts) if (unit.task != Task.ROVE) start(unit);
        if (deal != null && deal.cart == 0) carts.stream().min(Comparator.comparingInt((Unit u) -> u.amount > 0 ? 1 : 0).thenComparingDouble(u -> gap(u, deal))).ifPresent(u -> take(u, deal));
        return Reply.OK;
    }

    private void start(Unit unit) {
        unit.rest();
        unit.task = Task.ROVE;
        Venture.of(unit).forget();
        unit.venture.isStuck = false;
    }

    private void take(Unit unit, Deal deal) {
        Deal before = board.deal(unit.venture.deal);
        if (before != null) before.cart = 0;
        unit.stand();
        unit.venture.forget();
        unit.venture.deal = deal.id;
        deal.cart = unit.id;
    }

    /** One tick of a cart that looks for deals. */
    void advance(Unit unit) {
        if (unit.wait > 0) return;
        if (unit.amount > 0) {
            bring(unit);
            return;
        }
        Deal deal = board.deal(unit.venture.deal);
        if (deal == null) seek(unit);
        else if (Realm.gap(unit, deal.x, deal.y, 1) > 1) go(unit, deal);
        else trade(unit, deal);
    }

    private void go(Unit unit, Deal deal) {
        if (unit.way != null || realm.route(unit, deal.x, deal.y, 1, 1)) {
            unit.venture.isStuck = false;
            realm.walk(unit);
            return;
        }
        deal.closedUntil = realm.ticks() + CLOSED;
        deal.cart = 0;
        unit.venture.forget();
        lose(unit);
    }

    /** It waits before the next search for a way. */
    private void lose(Unit unit) {
        unit.stand();
        unit.wait = LOST;
        unit.venture.isStuck = true;
    }

    private void trade(Unit unit, Deal deal) {
        if (!unit.venture.isTrading) {
            unit.venture.isTrading = true;
            unit.stand();
            unit.wait = LOADING;
            return;
        }
        unit.venture.forget();
        unit.venture.gems = deal.stall.gems;
        unit.load = deal.stall.stuff;
        unit.amount = deal.amount;
        board.deals.remove(deal);
    }

    /** Goes to the nearest market and puts the load there. */
    private void bring(Unit unit) {
        Site home = market(unit);
        if (home == null) return;
        if (Realm.gap(unit, home.x, home.y, home.structure.size) <= 1) {
            realm.caravans.unload(unit);
            unit.stand();
        } else if (unit.way != null || realm.route(unit, home.x, home.y, home.structure.size, 1)) {
            unit.venture.isStuck = false;
            realm.walk(unit);
        } else lose(unit);
    }

    /** The market where the cart goes now. Without one its work ends. */
    private Site market(Unit unit) {
        Site home = realm.sites.get(unit.target);
        if (home != null && home.isReady && home.owner == unit.owner && home.structure == unit.kind.home) return home;
        home = realm.caravans.home(unit.owner, unit.kind, unit.x, unit.y);
        unit.stand();
        if (home == null) realm.caravans.stop(unit, "A trader has no home.");
        else unit.target = home.id;
        return home;
    }

    /** Looks for a deal from time to time, and waits at home if there is none. */
    private void seek(Unit unit) {
        if (unit.way != null) realm.walk(unit);
        if ((realm.ticks() + unit.id) % LOOK != 0) return;
        Deal deal = best(unit);
        if (deal != null) {
            take(unit, deal);
            return;
        }
        Site home = market(unit);
        if (home != null && unit.way == null && Realm.gap(unit, home.x, home.y, home.structure.size) > 2 && !realm.route(unit, home.x, home.y, home.structure.size, 1)) lose(unit);
    }

    /** The one that brings most of what the town needs, on a short way. Null if there is none. */
    private Deal best(Unit unit) {
        Lord lord = realm.lords.get(unit.owner);
        Site home = realm.caravans.home(unit.owner, unit.kind, unit.x, unit.y);
        if (home == null) return null;
        return board.deals.stream().filter(d -> d.cart == 0 && d.closedUntil <= realm.ticks() && !(realm.isVisible(lord.id, d.x, d.y) && hasEnemy(lord, d.x, d.y, FEAR)))
                .max(Comparator.comparingDouble(d -> need(lord, d.stall) / (gap(unit, d) + Math.hypot(home.centreX() - d.x, home.centreY() - d.y) + WAY))).orElse(null);
    }

    /** What other carts bring counts too, so not all of them bring the same. */
    private double need(Lord lord, Stall stall) {
        int coming = realm.census.units(lord.id).stream().filter(u -> u.task == Task.ROVE && u.load == stall.stuff).mapToInt(u -> u.amount).sum()
                + board.deals.stream().filter(d -> d.cart != 0 && d.stall.stuff == stall.stuff).mapToInt(d -> d.amount).sum();
        return (stall.gems > 0 ? GEMS_WISH : 1) / (STOCK + lord.stock[stall.stuff.ordinal()] + coming);
    }

    private static double gap(Unit unit, Deal deal) {
        return Math.hypot(unit.x - deal.x - .5, unit.y - deal.y - .5);
    }
}
