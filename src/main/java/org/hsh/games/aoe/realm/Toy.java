package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** One small thing of an event on the map. It closes no tile, and nobody attacks it. {@link Toys} has its rules. */
final class Toy implements Serializable {
    private static final long serialVersionUID = 1;

    /** It has its own numbers, so it does not change the ones of units, buildings and nodes. */
    final int id;
    final Jubilee event;
    int x;
    int y;
    /** A golden turnip, or a signpost with a nest. */
    final boolean isLucky;
    /** How far the player is with it. */
    int step;
    /** The quarter to which a signpost points: to larger x, larger y, smaller x or smaller y. */
    int turn;
    /** The tick when its game began: the swing of the stone, the first shield of the knight, or the look of the stag. */
    int at;
    /** The shield of the knight stopped a hit. */
    boolean isStopped;
    /** The cup with the ring and the changes after it, or the places of the shield. */
    final List<Integer> moves = new ArrayList<>();
    /** The places of the tracks before this one: x, y, x, y. */
    final List<Integer> trail = new ArrayList<>();

    Toy(int id, Jubilee event, int x, int y, boolean isLucky, int at) {
        this.id = id;
        this.event = event;
        this.x = x;
        this.y = y;
        this.isLucky = isLucky;
        this.at = at;
    }

    void shift(int dx, int dy) {
        x += dx;
        y += dy;
        for (int i = 0; i < trail.size(); i++) trail.set(i, trail.get(i) + (i % 2 == 0 ? dx : dy));
    }

    /**
     * The end of a game, so the page can show it.
     *
     * @param isFine the player gets the points for a good game
     * @param spot   where the stone fell, from -100 to 100, or the cup with the ring
     */
    record Played(int number, int toy, Jubilee event, int x, int y, boolean isFine, int spot, int points, int loot) implements Serializable {
        private static final long serialVersionUID = 1;

        Played shift(int dx, int dy) {
            return new Played(number, toy, event, x + dx, y + dy, isFine, spot, points, loot);
        }
    }
}
