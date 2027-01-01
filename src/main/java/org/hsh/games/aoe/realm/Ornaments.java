package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;

/**
 * The ornaments of the player on the map. They close no tile, and no unit and no rival knows them. Something else that
 * takes the place of an ornament sends it to the store.
 */
record Ornaments(Realm realm, Lord lord) {
    /** Ornaments on the map. The ones in the store do not count. */
    static final int MOST = 400;
    /** Tiles from the middle of a town center. */
    static final int REACH = 40;
    /** Tiles of the longest way of one order. */
    static final int LONGEST = Orders.MAX_WALL;
    private static final String IN_THE_WAY = "Something is in the way.";
    private static final String TOO_MANY = "Your town has " + MOST + " ornaments. Take some away first.";

    /** The part of the map before that comes to the new one. */
    interface MovingLand {
        boolean isComing(int x, int y);
    }

    /** Gives an ornament to the store, from anywhere in the game. True if it is new, and false if the town has it already. */
    static boolean give(Realm realm, Lord lord, Ornament what) {
        Bounty bounty = new Bounty(realm, lord);
        boolean isNew = bounty.add(what);
        bounty.show();
        return isNew;
    }

    Reply execute(DecorOrder order) {
        if (lord.id != Realm.PLAYER) return Reply.no("Only the player can do this.");
        Reply reply = switch (order) {
            case DecorOrder.Place o when !o.what().isLine() -> place(o);
            case DecorOrder.Place o -> lay(new DecorOrder.Lay(o.what(), o.x(), o.y(), o.x(), o.y()));
            case DecorOrder.Lay o -> lay(o);
            case DecorOrder.Sweep o -> sweep(o);
            case DecorOrder.Shift o -> shift(o);
            case DecorOrder.PutAway o -> putAway(decor().piece(o.piece()));
            case DecorOrder.Wear o -> new Tailor(realm, lord).wear(o.hero(), o.attire());
            case DecorOrder.BuyAttire o -> new Tailor(realm, lord).buy(o.attire());
        };
        if (reply.ok()) new Bounty(realm, lord).addEarned().show();
        return reply;
    }

    private Decor decor() {
        return lord.decor;
    }

    // --- The orders

    private Reply place(DecorOrder.Place o) {
        String obstacle = obstacle(o.what(), o.x(), o.y(), null);
        if (obstacle == null) obstacle = missing(o.what(), 1);
        if (obstacle != null) return Reply.no(obstacle);
        pay(o.what(), 1);
        put(o.what(), o.x(), o.y());
        decor().changed(realm);
        return Reply.OK;
    }

    private Reply lay(DecorOrder.Lay o) {
        if (!o.what().isLine()) return Reply.no("You cannot draw a line of this.");
        if (!realm.isInside(o.fromX(), o.fromY()) || !realm.isInside(o.toX(), o.toY())) return Reply.no("That is outside the map.");
        List<int[]> line = Orders.line(o.fromX(), o.fromY(), o.toX(), o.toY());
        if (line.size() > LONGEST) return Reply.no("This line is too long. Draw it in two parts.");
        List<int[]> free = line.stream().filter(t -> obstacle(o.what(), t[0], t[1], null) == null).toList();
        if (free.isEmpty()) return Reply.no(obstacle(o.what(), o.toX(), o.toY(), null));
        int more = (int) free.stream().filter(t -> decor().at(t[0], t[1]) == null).count();
        String missing = decor().pieces.size() + more > MOST ? TOO_MANY : missing(o.what(), free.size());
        if (missing != null) return Reply.no(missing);
        pay(o.what(), free.size());
        // A way takes the place of a different way.
        for (int[] tile : free) store(decor().at(tile[0], tile[1]));
        for (int[] tile : free) put(o.what(), tile[0], tile[1]);
        decor().changed(realm);
        return Reply.OK;
    }

    private Reply sweep(DecorOrder.Sweep o) {
        if (!realm.isInside(o.fromX(), o.fromY()) || !realm.isInside(o.toX(), o.toY())) return Reply.no("That is outside the map.");
        List<Piece> gone = Orders.line(o.fromX(), o.fromY(), o.toX(), o.toY()).stream().map(t -> decor().at(t[0], t[1])).filter(p -> p != null && p.what().isLine()).toList();
        if (gone.isEmpty()) return Reply.no("There is no way here.");
        gone.forEach(this::store);
        decor().changed(realm);
        return Reply.OK;
    }

    private Reply shift(DecorOrder.Shift o) {
        Piece piece = decor().piece(o.piece());
        if (piece == null) return Reply.no("This ornament is not here any more.");
        String obstacle = obstacle(piece.what(), o.x(), o.y(), piece);
        if (obstacle != null) return Reply.no(obstacle);
        store(piece.what().isWay() ? decor().at(o.x(), o.y()) : null);
        decor().pieces.replaceAll(p -> p.id() == piece.id() ? p.at(o.x(), o.y()) : p);
        decor().changed(realm);
        return Reply.OK;
    }

    private Reply putAway(Piece piece) {
        if (piece == null) return Reply.no("This ornament is not here any more.");
        store(piece);
        decor().changed(realm);
        return Reply.OK;
    }

    // --- The price

    /** Null if the town can place so many, or what is missing. */
    private String missing(Ornament what, int count) {
        int bought = count - Math.min(count, decor().stored(what));
        if (count == 1 && decor().pieces.size() >= MOST) return TOO_MANY;
        if (bought == 0) return null;
        if (what.origin != null) return decor().earned.contains(what) ? "Your town has only one of these." : what.origin.words(lord) + ".";
        if (lord.gems < what.gems * bought) return "You need " + (what.gems * bought - lord.gems) + " more gems.";
        Price price = what.price.times(bought);
        return lord.canPay(price) ? null : lord.missing(price);
    }

    /** The store comes first. */
    private void pay(Ornament what, int count) {
        int stored = Math.min(count, decor().stored(what));
        if (stored > 0) decor().keep(what, -stored);
        lord.gems -= what.gems * (count - stored);
        lord.pay(what.price.times(count - stored));
    }

    private void put(Ornament what, int x, int y) {
        decor().pieces.add(new Piece(decor().nextId(), what, x, y));
    }

    private void store(Piece piece) {
        if (piece != null && decor().pieces.remove(piece)) decor().keep(piece.what(), 1);
    }

    // --- The places

    /** Null if this ornament can stand here, or the reason why not. {@code moved} is the one that leaves its place for it, or null. */
    private String obstacle(Ornament what, int x, int y, Piece moved) {
        for (int ty = y; ty < y + what.size; ty++) {
            for (int tx = x; tx < x + what.size; tx++) {
                String obstacle = obstacle(tx, ty);
                if (obstacle != null) return obstacle;
                Piece other = decor().at(tx, ty);
                boolean isFree = other == null || other.equals(moved) || what.isWay() && other.what().isWay() && other.what() != what;
                if (!isFree) return IN_THE_WAY;
            }
        }
        return isNear(x + what.size / 2.0, y + what.size / 2.0) ? null : "This is too far from your town.";
    }

    private String obstacle(int x, int y) {
        if (!realm.isInside(x, y)) return "That is outside the map.";
        if (!lord.known.has(x, y)) return "Explore this place first.";
        if (!realm.terrain(x, y).canBuild) return "The ground is too wet here.";
        return isTaken(x, y) ? IN_THE_WAY : null;
    }

    private boolean isTaken(int x, int y) {
        return realm.nodeAt(x, y) != null || realm.siteAt(x, y) != null || realm.tales.isTaken(x, y) || realm.thrones.isTaken(x, y)
                || realm.plots.isTaken(lord.id, x, y) || realm.bargains.deals.stream().anyMatch(d -> d.x == x && d.y == y);
    }

    private boolean isNear(double x, double y) {
        return realm.census.sites(lord.id).stream().anyMatch(s -> s.structure == Structure.TOWN_CENTER && s.isReady && Math.hypot(s.centreX() - x, s.centreY() - y) <= REACH);
    }

    /** True if nothing else stands on the tiles of this ornament. */
    private boolean canStay(Piece piece) {
        for (int y = piece.y(); y < piece.y() + piece.what().size; y++) {
            for (int x = piece.x(); x < piece.x() + piece.what().size; x++) {
                if (!realm.isInside(x, y) || !realm.terrain(x, y).canBuild || isTaken(x, y)) return false;
            }
        }
        return true;
    }

    // --- What the rest of the game does to them

    /** One time each second: what the deeds of the town bring, and the ornaments that lost their place. */
    void check() {
        storeLost();
        new Bounty(realm, lord).addEarned().show();
        showProgress();
    }

    private void storeLost() {
        List<Piece> lost = decor().pieces.stream().filter(p -> !canStay(p)).toList();
        if (lost.isEmpty()) return;
        lost.forEach(this::store);
        Piece first = lost.getFirst();
        String what = lost.size() == 1 ? first.what().label : lost.size() + " ornaments";
        lord.tell(Notice.Tone.NEWS, what + ": back in the store.", first.x(), first.y());
        decor().changed(realm);
    }

    /** The page shows how near the town is to each deed, so it needs the ornaments again after each step. */
    private void showProgress() {
        int progress = Arrays.hashCode(Arrays.stream(Tally.values()).mapToInt(t -> t.of(lord)).toArray());
        if (progress == decor().progress) return;
        decor().progress = progress;
        decor().changed(realm);
    }

    /** A building takes its place. */
    void yieldTo(Site site) {
        List<Piece> lost = decor().pieces.stream().filter(p -> p.touches(site)).toList();
        if (lost.isEmpty()) return;
        lost.forEach(this::store);
        decor().changed(realm);
    }

    /** The town came from a different map. What was too far away, or has no place here, waits in the store. */
    void arrive(int dx, int dy, MovingLand land) {
        for (Piece piece : List.copyOf(decor().pieces)) if (!isComing(piece, land)) store(piece);
        decor().shift(dx, dy);
        for (Piece piece : List.copyOf(decor().pieces)) if (!canStay(piece)) store(piece);
        decor().changed(realm);
    }

    private static boolean isComing(Piece piece, MovingLand land) {
        int last = piece.what().size - 1;
        return land.isComing(piece.x(), piece.y()) && land.isComing(piece.x() + last, piece.y() + last);
    }
}
