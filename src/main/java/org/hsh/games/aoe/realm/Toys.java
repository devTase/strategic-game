package org.hsh.games.aoe.realm;

import java.util.List;
import java.util.Random;

/**
 * The toys of the events: where they stand, and what a touch of the player does. The engine decides each game, and the
 * page shows from the same numbers what will happen. Nobody loses something: each game gives its points.
 */
final class Toys {
    /** Points for each toy, and for a good game. */
    static final int POINTS = 15;
    static final int BONUS = 5;
    /** The resource from a toy in the first age. */
    static final int LOOT = 30;
    static final int MOST = 3;
    /** Ticks between two new toys, if one is missing. */
    static final int GAP = 1500;
    /** One toy of so many is golden or has a nest. */
    private static final int LUCKY = 5;
    /** The ends of games that the page can still show. */
    private static final int SHOWN = 6;

    /** Tiles from the town center. A signpost stands farther away, because it must show the way. */
    static final int NEAR = 10;
    static final int FAR = 30;
    static final int POST_NEAR = 20;
    static final int POST_FAR = 45;
    /** Tiles between two toys, and from a toy to a trade camp. */
    private static final int ROOM = 6;
    private static final int CAMP = 3;
    private static final int TRIES = 80;
    /** The first tries look for a place without a tree in front of it. */
    private static final int WIDE_TRIES = 50;

    /** The pulls for a turnip and the hits for a knight. */
    static final int PULLS = 3;
    static final int HITS = 3;
    /** The sides of a signpost. */
    private static final int QUARTERS = 4;
    /** Ticks of one swing of the stone to both sides, and how near to the middle it must fall, as a part of the swing. */
    static final int SWING = 50;
    static final double MIDDLE = .3;
    /** The tracks before the stag, the tiles between two of them, and the ticks in which the stag looks at the player. */
    static final int TRACKS = 3;
    static final int STEP_NEAR = 5;
    static final int STEP_FAR = 12;
    private static final int STAG_NEAR = 2;
    private static final int STAG_FAR = 5;
    static final int LOOK = 50;
    /** The changes of the cups. */
    static final int CUPS = 3;
    static final int CHANGES = 6;
    /** The knight holds his shield for so many ticks. Then the same places come again. */
    static final int HOLD = 16;
    private static final int SHIELDS = 12;
    private static final int SIDES = 3;
    /** The shield does not stop a hit in its first ticks, so a hit that the player saw as open counts. */
    static final int LATE = 3;

    private final Realm realm;
    private final Lord lord;
    private final Fair fair;
    private final Random luck;

    Toys(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        fair = lord.fair;
        luck = fair.luck(realm.ticks());
    }

    // --- Where they stand

    /** One time each second. */
    void check() {
        for (Toy toy : List.copyOf(fair.toys)) {
            if (isStag(toy) && realm.ticks() - toy.at >= LOOK) leave(toy);
            else if (!isFree(toy.x, toy.y, 1)) move(toy);
        }
        if (fair.toys.size() >= MOST) {
            fair.isFresh = false;
            fair.nextAt = realm.ticks() + GAP;
        }
        while (fair.isFresh && fair.toys.size() < MOST && appear()) fair.nextAt = realm.ticks() + GAP;
        if (fair.toys.size() < MOST && realm.ticks() >= fair.nextAt && appear()) fair.nextAt = realm.ticks() + GAP;
    }

    /** False if there is no place for it now. */
    private boolean appear() {
        int[] place = place(null);
        if (place == null) return false;
        Toy toy = new Toy(++fair.lastToy, fair.event, place[0], place[1], luck.nextInt(LUCKY) == 0, realm.ticks());
        if (toy.event == Jubilee.MILESTONE) toy.turn = (home(toy.x, toy.y) + 1 + luck.nextInt(QUARTERS - 1)) % QUARTERS;
        if (toy.event == Jubilee.LANCE) for (int i = 0; i < SHIELDS; i++) toy.moves.add(other(i == 0 ? -1 : toy.moves.get(i - 1)));
        fair.toys.add(toy);
        return true;
    }

    /** A side that is not this one. */
    private int other(int side) {
        return side < 0 ? luck.nextInt(SIDES) : (side + 1 + luck.nextInt(SIDES - 1)) % SIDES;
    }

    /** A building or an ornament came on its place. The player does not lose the steps of the game. */
    private void move(Toy toy) {
        int[] place = place(toy);
        if (place == null) return;
        toy.x = place[0];
        toy.y = place[1];
        if (toy.event == Jubilee.MILESTONE && toy.turn == home(toy.x, toy.y)) toy.turn = (toy.turn + 1) % QUARTERS;
    }

    /** A new place around the town center for a toy, or for one that is not there yet (null). */
    private int[] place(Toy toy) {
        Site home = realm.centre(lord.id);
        if (home == null) return null;
        boolean isPost = fair.event == Jubilee.MILESTONE;
        return placeAround(home.centreX(), home.centreY(), isPost ? POST_NEAR : NEAR, isPost ? POST_FAR : FAR, toy);
    }

    /** A new place between two distances from a point, or null if all tries find nothing. */
    private int[] placeAround(double x, double y, int near, int far, Toy toy) {
        for (int i = 0; i < TRIES; i++) {
            double turn = luck.nextDouble() * 2 * Math.PI;
            double way = near + luck.nextDouble() * (far - near);
            int tx = (int) (x + Math.cos(turn) * way);
            int ty = (int) (y + Math.sin(turn) * way);
            double gap = Math.hypot(tx + .5 - x, ty + .5 - y);
            if (gap >= near && gap <= far && isPlace(tx, ty, i < WIDE_TRIES ? 2 : 1, toy)) return new int[]{tx, ty};
        }
        return null;
    }

    private boolean isPlace(int x, int y, int room, Toy toy) {
        return isFree(x, y, room) && lord.known.has(x, y) && !realm.plots.isTaken(lord.id, x, y) && !realm.tales.isTaken(x, y)
                && fair.toys.stream().noneMatch(t -> t != toy && Math.hypot((double) t.x - x, (double) t.y - y) < ROOM)
                && realm.bargains.deals.stream().noneMatch(d -> Math.hypot((double) d.x - x, (double) d.y - y) < CAMP);
    }

    /** Dry and open ground without an ornament, also beside it, and not in the village of the black tower. */
    private boolean isFree(int x, int y, int room) {
        if (!realm.isInside(x - room, y - room) || !realm.isInside(x + room, y + room)) return false;
        for (int ty = y - room; ty <= y + room; ty++) for (int tx = x - room; tx <= x + room; tx++) if (!isOpen(tx, ty)) return false;
        return true;
    }

    private boolean isOpen(int x, int y) {
        return realm.terrain(x, y).canBuild && realm.nodeAt(x, y) == null && realm.siteAt(x, y) == null && !realm.thrones.isTaken(x, y) && lord.decor.at(x, y) == null;
    }

    // --- The games

    Reply touch(int id, int part) {
        Toy toy = fair.toys.stream().filter(t -> t.id == id).findFirst().orElse(null);
        if (toy == null) return Reply.no("This is not here any more.");
        return switch (toy.event) {
            case TABLE -> pull(toy);
            case MILESTONE -> turn(toy);
            case HAMMER -> drop(toy);
            case HORNS -> follow(toy);
            case LANTERNS -> choose(toy, part);
            case LANCE -> hit(toy, part);
        };
    }

    private Reply pull(Toy turnip) {
        return ++turnip.step < PULLS ? Reply.OK : finish(turnip, turnip.isLucky, 0);
    }

    private Reply turn(Toy post) {
        post.turn = (post.turn + 1) % QUARTERS;
        post.step++;
        return post.turn == home(post.x, post.y) ? finish(post, post.isLucky, 0) : Reply.OK;
    }

    /** The quarter from this place to the town center. */
    int home(int x, int y) {
        Site home = realm.centre(lord.id);
        if (home == null) return 0;
        double dx = home.centreX() - x - .5;
        double dy = home.centreY() - y - .5;
        if (Math.abs(dx) >= Math.abs(dy)) return dx > 0 ? 0 : 2;
        return dy > 0 ? 1 : 3;
    }

    private Reply drop(Toy stone) {
        double place = swing(realm.ticks() - stone.at);
        return finish(stone, Math.abs(place) <= MIDDLE, (int) Math.round(place * 100));
    }

    /** Where the stone is, from -1 to 1. */
    static double swing(int ticks) {
        return Math.sin(2 * Math.PI * ticks / SWING);
    }

    static boolean isStag(Toy toy) {
        return toy.event == Jubilee.HORNS && toy.step == TRACKS;
    }

    private Reply follow(Toy tracks) {
        if (isStag(tracks)) return realm.ticks() - tracks.at < LOOK ? finish(tracks, true, 0) : Reply.no("The stag is gone.");
        tracks.trail.add(tracks.x);
        tracks.trail.add(tracks.y);
        tracks.step++;
        boolean isStag = isStag(tracks);
        int[] next = placeAround(tracks.x + .5, tracks.y + .5, isStag ? STAG_NEAR : STEP_NEAR, isStag ? STAG_FAR : STEP_FAR, tracks);
        tracks.at = realm.ticks();
        // Without a place the next one is here too.
        if (next == null) return Reply.OK;
        tracks.x = next[0];
        tracks.y = next[1];
        return Reply.OK;
    }

    /** The player did not greet the stag in time. */
    private void leave(Toy stag) {
        finish(stag, false, 0);
    }

    private Reply choose(Toy table, int cup) {
        if (table.step == 0) {
            table.step = 1;
            table.moves.add(luck.nextInt(CUPS));
            for (int i = 0; i < CHANGES; i++) table.moves.add(i == 0 ? luck.nextInt(CUPS) : other(table.moves.get(i)));
            return Reply.OK;
        }
        if (cup < 0 || cup >= CUPS) return Reply.no("There are only three cups.");
        int ring = ring(table.moves);
        return finish(table, cup == ring, ring);
    }

    /** The cup with the ring after all changes. Change 0 is for the first two cups, 1 for the last two, and 2 for the outer ones. */
    static int ring(List<Integer> moves) {
        int ring = moves.getFirst();
        for (int change : moves.subList(1, moves.size())) {
            int one = change == 1 ? 1 : 0;
            int two = change == 0 ? 1 : 2;
            ring = ring == one ? two : ring == two ? one : ring;
        }
        return ring;
    }

    /** @param side 0 is the left side, 1 the right one and 2 the head */
    private Reply hit(Toy knight, int side) {
        if (side < 0 || side >= SIDES) return Reply.no("The knight has no such side.");
        int ticks = realm.ticks() - knight.at;
        if (side == shield(knight.moves, ticks) && side == shield(knight.moves, Math.max(0, ticks - LATE))) {
            knight.isStopped = true;
            return Reply.OK;
        }
        return ++knight.step < HITS ? Reply.OK : finish(knight, !knight.isStopped, side);
    }

    static int shield(List<Integer> moves, int ticks) {
        return moves.get(ticks / HOLD % moves.size());
    }

    private Reply finish(Toy toy, boolean isFine, int spot) {
        int points = POINTS + (isFine ? BONUS : 0);
        int loot = Merchant.scaled(lord, LOOT);
        fair.toys.remove(toy);
        fair.points += points;
        lord.refund(Price.only(toy.event.stuff, loot));
        fair.played.add(new Toy.Played(++fair.lastPlayed, toy.id, toy.event, toy.x, toy.y, isFine, spot, points, loot));
        while (fair.played.size() > SHOWN) fair.played.removeFirst();
        return Reply.OK;
    }
}
