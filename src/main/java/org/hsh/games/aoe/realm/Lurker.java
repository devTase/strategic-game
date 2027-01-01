package org.hsh.games.aoe.realm;

import java.io.Serial;
import java.io.Serializable;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;

/**
 * The man of the town center who explores the land. He has no weapon and nobody trains him. At home he is not a unit.
 * Outside he walks by himself, runs from enemies, and brings small things home. It is the state of one town, and all
 * that he does.
 */
final class Lurker implements Serializable {
    @Serial
    private static final long serialVersionUID = 1;

    /** His number on the map. It is his own, so the numbers of all others stay as they are without him. {@link Hero#AWAY} and the fighters of a duel have other ones. */
    static final int NUMBER = -1_000_000;

    /** What he does. */
    enum Mode {
        HOME, EXPLORE, SENT, BACK
    }

    /** After somebody caught him, he needs this many ticks. */
    static final int REST = 180 * Realm.TICKS_PER_SECOND;
    /** After a longer time without the player he is at home. */
    private static final int LONG_AWAY = 600 * Realm.TICKS_PER_SECOND;
    /** An enemy that is nearer than this makes him run, and one that is nearer than the second one catches him. */
    private static final double FEAR = 7;
    private static final double CATCH = 2;
    private static final double RUN = 11;
    /** He does not go back to the place of an enemy for so many ticks. */
    private static final int DANGER_TICKS = 90 * Realm.TICKS_PER_SECOND;
    /** He remembers so many places of enemies. His way does not go nearer to them than the second number. */
    private static final int SPOTS = 12;
    private static final int PASS = 6;
    /** He keeps a target that he knows for this many ticks, so he does not look for a new one all the time. */
    private static final int THINK_TICKS = 3 * Realm.TICKS_PER_SECOND;
    private static final double ARRIVED = 3;
    private static final double STEPPED = 1.5;
    /** Seconds without a step before he gives up a place. */
    private static final int STUCK = 3;
    /** Tiles on each side of a place that he gave up. */
    private static final int GIVEN_UP = 8;

    Mode mode = Mode.HOME;
    /** The rings of the land start here. */
    private int baseX;
    private int baseY;
    /** The place that he walks to, or -1. */
    int targetX = -1;
    int targetY = -1;
    /** The next step on a way around enemies, or -1. */
    private int step = -1;
    private int thoughtAt;
    private double lastX;
    private double lastY;
    private int stuck;
    /** The places of the last enemies, as x and y. */
    private final int[] spots = new int[2 * SPOTS];
    private int seen;
    private int dangerUntil;
    int restUntil;
    /** Seconds that he walked, for the chance to find something. */
    private int walked;
    private final int[] bag = new int[Stuff.values().length];
    /** Places that he cannot reach. It holds only for the present map. */
    private final BitSet givenUp = new BitSet();
    private int shiftX;
    private int shiftY;
    private int side;
    private boolean isIcy;
    private final Finds finds = new Finds();

    /** The man on the map, or null while he is at home. */
    static Unit unit(Realm realm, int owner) {
        return realm.census.units(owner).stream().filter(u -> u.owner == owner && u.kind == Kind.LURKER).findFirst().orElse(null);
    }

    Reply order(Realm realm, Lord lord, Order.Lurk order) {
        if (lord.id != Realm.PLAYER) return Reply.no("Only you have a lurker.");
        sync(realm);
        return switch (order) {
            case Order.CallLurker o -> o.isOut() ? explore(realm, lord) : callHome(realm, lord);
            case Order.SendLurker o -> send(realm, lord, o.x(), o.y());
        };
    }

    private Reply explore(Realm realm, Lord lord) {
        if (realm.ticks() < restUntil) return Reply.no("The lurker rests for " + (restUntil - realm.ticks()) / Realm.TICKS_PER_SECOND + " more seconds.");
        Site home = realm.centre(lord.id);
        if (home == null) return Reply.no("You need a town center.");
        Unit man = unit(realm, lord.id);
        if (man == null) man = comeOut(realm, lord, home);
        start((int) home.centreX(), (int) home.centreY(), Mode.EXPLORE);
        man.rest();
        think(realm, lord, man);
        return Reply.OK;
    }

    private Unit comeOut(Realm realm, Lord lord, Site home) {
        int tile = realm.freeTile(home.x - 1, home.y + home.structure.size);
        int row = tile / realm.size;
        return realm.enlist(new Unit(NUMBER, lord.id, Kind.LURKER, tile % realm.size + .5, row + .5));
    }

    private void start(int x, int y, Mode next) {
        mode = next;
        baseX = x;
        baseY = y;
        targetX = targetY = -1;
        step = -1;
        stuck = 0;
        dangerUntil = 0;
        seen = 0;
        givenUp.clear();
    }

    private Reply callHome(Realm realm, Lord lord) {
        Unit man = unit(realm, lord.id);
        if (man == null) return Reply.no("The lurker is at home.");
        goHome(realm, lord, man);
        return Reply.OK;
    }

    private Reply send(Realm realm, Lord lord, double x, double y) {
        Unit man = unit(realm, lord.id);
        if (man == null) return Reply.no("The lurker is at home.");
        if (!realm.isInside((int) x, (int) y)) return Reply.no("That is outside the map.");
        start((int) x, (int) y, Mode.SENT);
        targetX = baseX;
        targetY = baseY;
        walk(realm, man);
        return Reply.OK;
    }

    /** One time each second. */
    void advance(Realm realm, Lord lord) {
        sync(realm);
        Unit man = unit(realm, lord.id);
        if (man == null) {
            mode = Mode.HOME;
            return;
        }
        if (flee(realm, lord, man)) return;
        finds.look(realm, lord, man);
        switch (mode) {
            case EXPLORE -> wander(realm, lord, man);
            case SENT -> travel(realm, man);
            case BACK -> arrive(realm, lord, man);
            case HOME -> goHome(realm, lord, man);
        }
    }

    /** New land or ice make all places that he gave up new. */
    private void sync(Realm realm) {
        restUntil = Math.min(restUntil, realm.ticks() + REST);
        dangerUntil = Math.min(dangerUntil, realm.ticks() + DANGER_TICKS);
        thoughtAt = Math.min(thoughtAt, realm.ticks());
        if (side != realm.size || shiftX != realm.shiftX || shiftY != realm.shiftY || isIcy != realm.isFrozen) move(realm);
    }

    private void move(Realm realm) {
        int dx = realm.shiftX - shiftX;
        int dy = realm.shiftY - shiftY;
        baseX += dx;
        baseY += dy;
        for (int i = 0; i < spots.length; i++) spots[i] += i % 2 == 0 ? dx : dy;
        if (targetX >= 0) {
            targetX += dx;
            targetY += dy;
        }
        step = -1;
        side = realm.size;
        shiftX = realm.shiftX;
        shiftY = realm.shiftY;
        isIcy = realm.isFrozen;
        givenUp.clear();
        finds.forget();
    }

    // --- Walking

    private void wander(Realm realm, Lord lord, Unit man) {
        if (++walked % Finds.SECONDS == 0) finds.pick(realm, lord, bag);
        // First he gets away, and then he looks for a new place.
        if (isRunning(realm.ticks())) return;
        boolean isDone = targetX < 0 || isThere(realm, man) || lord.known.has(targetX, targetY) && realm.ticks() - thoughtAt >= THINK_TICKS;
        if (isDone) think(realm, lord, man);
        else if (!goOn(realm, man)) {
            givenUp.set(place(targetX, targetY));
            think(realm, lord, man);
        }
    }

    private boolean isThere(Realm realm, Unit man) {
        int row = step / realm.size;
        return step >= 0 && Math.hypot(man.x - step % realm.size - .5, man.y - row - .5) <= STEPPED;
    }

    /** Looks for the next place. Without one, he knows all that he can reach. */
    private void think(Realm realm, Lord lord, Unit man) {
        thoughtAt = realm.ticks();
        stuck = 0;
        Frontier frontier = new Frontier(realm, lord, this);
        int tile = frontier.next(man.tileY() * realm.size + man.tileX());
        if (tile < 0) {
            boolean isScared = realm.ticks() < dangerUntil;
            String why = isScared ? "Enemies are near all the land that is left." : "The lurker knows all the land that he can reach.";
            lord.tell(Notice.Tone.GOOD, why + (isScared ? " The lurker comes home." : " He comes home."), man.x, man.y);
            goHome(realm, lord, man);
            return;
        }
        targetX = tile % realm.size;
        targetY = tile / realm.size;
        step = realm.ticks() < dangerUntil ? frontier.step(tile) : -1;
        walk(realm, man);
    }

    private void walk(Realm realm, Unit man) {
        man.rest();
        man.task = Task.MOVE;
        if (step < 0) realm.routeNear(man, targetX, targetY);
        else realm.routeNear(man, step % realm.size, step / realm.size);
    }

    /** Starts the way again if it ended too soon. False if he does not come nearer. */
    private boolean goOn(Realm realm, Unit man) {
        boolean isMoving = Math.hypot(man.x - lastX, man.y - lastY) > .5;
        lastX = man.x;
        lastY = man.y;
        stuck = isMoving ? 0 : stuck + 1;
        if (stuck >= STUCK) return false;
        if (man.task == Task.IDLE) walk(realm, man);
        return true;
    }

    private void travel(Realm realm, Unit man) {
        if (Math.hypot(man.x - targetX - .5, man.y - targetY - .5) > ARRIVED && goOn(realm, man)) return;
        // He explores from here.
        start(man.tileX(), man.tileY(), Mode.EXPLORE);
    }

    private void goHome(Realm realm, Lord lord, Unit man) {
        Site home = realm.centre(lord.id);
        mode = Mode.BACK;
        stuck = 0;
        step = -1;
        if (home == null) {
            enter(realm, lord, man);
            return;
        }
        targetX = home.x + 1;
        targetY = home.y + home.structure.size;
        walk(realm, man);
    }

    private void arrive(Realm realm, Lord lord, Unit man) {
        Site home = realm.centre(lord.id);
        // Without a way he finds his own one, so he is never lost.
        if (home == null || Realm.gap(man, home.x, home.y, home.structure.size) <= ARRIVED || !goOn(realm, man)) enter(realm, lord, man);
    }

    /** He is at home, and the town gets what he has. */
    private void enter(Realm realm, Lord lord, Unit man) {
        Price loot = new Price(bag[0], bag[1], bag[2], bag[3]);
        if (loot.sum() > 0) {
            lord.refund(loot);
            lord.tell(Notice.Tone.GOOD, "The lurker brings home " + loot.words() + ".", man.x, man.y);
        }
        leave(realm, man);
    }

    private void leave(Realm realm, Unit man) {
        realm.units.remove(man.id);
        realm.census.remove(man);
        java.util.Arrays.fill(bag, 0);
        mode = Mode.HOME;
        targetX = targetY = -1;
    }

    // --- Enemies

    /** True if he runs or somebody caught him. */
    private boolean flee(Realm realm, Lord lord, Unit man) {
        List<Unit> near = realm.census.near(man.x, man.y, FEAR).stream().filter(u -> isThreat(realm, lord, man, u)).toList();
        Unit enemy = near.stream().min(Comparator.comparingDouble(u -> Math.hypot(u.x - man.x, u.y - man.y))).orElse(null);
        if (enemy == null) return false;
        if (Math.hypot(enemy.x - man.x, enemy.y - man.y) <= CATCH) {
            restUntil = realm.ticks() + REST;
            lord.tell(Notice.Tone.ALARM, "Enemies caught the lurker. He loses what he found and runs home. He needs 3 minutes.", man.x, man.y);
            leave(realm, man);
            return true;
        }
        remember(realm.ticks(), enemy);
        run(realm, man, away(man, near));
        return true;
    }

    /** The direction away from all of them together. A near one counts more, so two of them cannot hold him. */
    private static double away(Unit man, List<Unit> enemies) {
        double x = 0;
        double y = 0;
        for (Unit enemy : enemies) {
            double far = Math.pow(Math.hypot(man.x - enemy.x, man.y - enemy.y), 3);
            x += (man.x - enemy.x) / far;
            y += (man.y - enemy.y) / far;
        }
        return Math.atan2(y, x);
    }

    /** He gives up the place that led him there, so he does not try the same way again and again. */
    private void remember(int tick, Unit enemy) {
        if (tick >= dangerUntil) seen = 0;
        int spot = 2 * (seen++ % SPOTS);
        spots[spot] = enemy.tileX();
        spots[spot + 1] = enemy.tileY();
        dangerUntil = tick + DANGER_TICKS;
        if (mode != Mode.EXPLORE || targetX < 0) return;
        givenUp.set(place(targetX, targetY));
        targetX = targetY = -1;
    }

    /** In the ring of light nobody can hurt him, so he does not run. */
    private static boolean isThreat(Realm realm, Lord lord, Unit man, Unit unit) {
        if (realm.isWarded(unit.owner, man.tileX(), man.tileY())) return false;
        return realm.isEnemy(lord.id, unit.owner) && unit.kind.attack > 0 && unit.kind != Kind.DEER && !unit.kind.isStory() && !unit.kind.isShip();
    }

    /** Away from the enemy, or to the side if the way is closed. */
    private void run(Realm realm, Unit man, double away) {
        for (double turn : new double[]{0, .8, -.8, 1.6, -1.6}) {
            int x = (int) (man.x + Math.cos(away + turn) * RUN);
            int y = (int) (man.y + Math.sin(away + turn) * RUN);
            if (!realm.isOpen(x, y, man.owner)) continue;
            man.rest();
            man.task = Task.MOVE;
            realm.routeNear(man, x, y);
            return;
        }
    }

    /** True while he runs from an enemy. */
    boolean isRunning(int tick) {
        return tick < dangerUntil - DANGER_TICKS + THINK_TICKS;
    }

    // --- For the search

    int ring(int x, int y, int width) {
        return (int) (Math.hypot((double) x - baseX, (double) y - baseY) / width);
    }

    boolean mayGo(int x, int y, int tick) {
        return !givenUp.get(place(x, y)) && isAway(x, y, tick, Frontier.DANGER);
    }

    /** True if a way can go through this tile. */
    boolean mayPass(int x, int y, int tick) {
        return isAway(x, y, tick, PASS);
    }

    private boolean isAway(int x, int y, int tick, int far) {
        if (tick >= dangerUntil) return true;
        for (int i = 0; i < 2 * Math.min(seen, SPOTS); i += 2) {
            if (Math.hypot((double) x - spots[i], (double) y - spots[i + 1]) <= far) return false;
        }
        return true;
    }

    private int place(int x, int y) {
        return y / GIVEN_UP * (side / GIVEN_UP + 1) + x / GIVEN_UP;
    }

    /** The time without the player. */
    void rest(Realm realm, Lord lord, int passed) {
        restUntil -= passed;
        Unit man = unit(realm, lord.id);
        if (man != null && passed >= LONG_AWAY) enter(realm, lord, man);
    }
}
