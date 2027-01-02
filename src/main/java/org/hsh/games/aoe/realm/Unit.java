package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.Arrays;

/** One person or animal. The place is in tiles, and the centre of a tile is at .5. */
public final class Unit implements Serializable {
    private static final long serialVersionUID = 1;

    public final int id;
    /** Number of the player, or {@link Realm#WILD}. */
    public final int owner;
    public final Kind kind;
    double x;
    double y;
    int hp;
    Task task = Task.IDLE;
    /** The node, building or unit of the task. */
    int target;
    /** The tiles of the way that is left, from {@code step} on. Null if the unit stands. */
    int[] way;
    int step;
    Stuff load;
    int amount;
    /** Ticks until the next hit or the next piece. */
    int wait;
    /** The node or farm of the work, also while the villager carries something or fights. 0 for none. */
    int job;
    Growth jobGrowth;
    int jobX;
    int jobY;
    /** Wild units go back to this place. */
    double homeX;
    double homeY;

    /** Goes to a place and fights everybody on the way. */
    boolean isMarching;
    double marchX;
    double marchY;
    /** Fights because an enemy came near, and goes back to its place after that. */
    boolean isGuard;
    /** Null for everybody who is not a hero. */
    Hero hero;
    /** 1 to {@link Squad#COUNT}, or 0 for nobody. */
    int squad;
    /** The speed of the slowest one while a squad walks together, or 0. */
    double pace;
    /** A wall of an enemy at the end of this way, or 0. */
    int wall;
    /** The target behind the wall that the unit attacks now, or 0. */
    int quarry;
    /** An enemy that appeared during the game. */
    boolean isRoaming;
    /** The market or the dock of a friend that this trader visits, or 0. */
    int partner;
    /** It found no way to an enemy. Until this tick it fights only who comes near. */
    int lostUntil;
    /** The unit that this soldier escorts, or 0. */
    int charge;
    /** The damage that each town did to this boss, or null. */
    int[] harm;
    /** A titan goes away at this tick. 0 for all others. */
    int leavesAt;
    /** Null for everybody who is not an animal from an egg. */
    Pet pet;
    /** The wave of the red moon that it came with, or 0. */
    int horde;
    /** A power holds it at its place until this tick, and until the second one it does nothing at all. */
    int heldUntil;
    int frozenUntil;
    /** The health of a titan or of the horde, which grows with the age of the town that it visits. 0 for all others. */
    int most;
    /** Who is inside this ship. Null if nobody ever was. */
    Crew crew;
    /** Came out of the castle, so it needs no house: see {@link Keep}. */
    boolean isCalled;
    /** What this trader does and brought. Null for all others, and for a trader before its first trip. */
    Venture venture;
    /** Its place in the order of all people, for {@link Census}. */
    transient long turn;

    Unit(int id, int owner, Kind kind, double x, double y) {
        this.id = id;
        this.owner = owner;
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.homeX = x;
        this.homeY = y;
        this.hp = kind.hp;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public int hp() {
        return hp;
    }

    public int maxHp() {
        return hero != null ? hero.hp() : pet != null ? pet.hp() : most > 0 ? most : kind.hp;
    }

    double reach() {
        return hero != null ? hero.champion.reach : kind.reach;
    }

    public Task task() {
        return task;
    }

    public int target() {
        return target;
    }

    public Stuff load() {
        return load;
    }

    public int amount() {
        return amount;
    }

    public boolean isWalking() {
        return way != null;
    }

    void harm(int lord, int damage) {
        if (harm == null) harm = new int[Realm.WORLD_RIVALS + 1];
        harm[lord] += damage;
    }

    /** The part of the damage that this town did, from 0 to 1. */
    double part(int lord) {
        int all = harm == null ? 0 : Arrays.stream(harm).sum();
        return all == 0 ? 0 : (double) harm[lord] / all;
    }

    int tileX() {
        return (int) x;
    }

    int tileY() {
        return (int) y;
    }

    /** The map got more land, so each place on it has new numbers. */
    void shift(int dx, int dy, int before, int now) {
        x += dx;
        y += dy;
        homeX += dx;
        homeY += dy;
        marchX += dx;
        marchY += dy;
        jobX += dx;
        jobY += dy;
        for (int i = 0; way != null && i < way.length; i++) way[i] = Horizon.moved(way[i], dx, dy, before, now);
        if (crew != null) crew.shift(dx, dy, before, now);
    }

    /** A hero and a soldier from the castle need no room in the houses. */
    boolean needsRoom() {
        return hero == null && !isCalled;
    }

    void stand() {
        way = null;
        step = 0;
    }

    void rest() {
        stand();
        task = Task.IDLE;
        target = 0;
        wall = 0;
        quarry = 0;
        isMarching = false;
        isGuard = false;
        pace = 0;
        charge = 0;
    }
}
