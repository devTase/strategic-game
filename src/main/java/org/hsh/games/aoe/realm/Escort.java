package org.hsh.games.aoe.realm;

import java.util.List;

/** The way of Oona to the First Hearth. She walks only beside soldiers of the player, and thieves wait for her. */
final class Escort {
    /** The soldiers are so near, and no thief is in the second distance. */
    private static final double BESIDE = 8;
    private static final double SAFE = 9;
    /** The part of the way at which each group attacks. */
    private static final double[] ATTACKS = {.15, .45, .75};
    /** The thieves come from this number of tiles in front of her. */
    private static final int AHEAD = 9;
    private static final double REACH = 2.6;
    private static final int HURT = 4;
    private static final int REST = 10;
    /** The way is so long, and never nearer to the town. */
    private static final double SHORTEST = 26;
    private static final double LONGEST = 40;
    private static final double GAP = 24;
    private static final int TRIES = 8;
    /** She is at the hearth for so many seconds and sees no thief. Then the last ones run away, so nobody must look for them. */
    private static final int LATE = 20;
    /** Seconds between two orders to the thieves. */
    private static final int PUSH = 4;

    private final Realm realm;
    private final Plot plot;
    private final Foes foes;
    private final Grounds grounds;

    Escort(Realm realm, Foes foes, Grounds grounds) {
        this.realm = realm;
        this.foes = foes;
        this.grounds = grounds;
        plot = realm.lords.getFirst().plot;
    }

    /** Finds the hearth and a place from which Oona can walk there. */
    boolean open() {
        plot.spots.removeIf(s -> s.prop == Prop.HEARTH || s.prop == Prop.MEETING);
        double[] hearth = grounds.find(Prop.HEARTH, plot.spots);
        if (hearth == null) return false;
        int[] best = null;
        double[] start = null;
        for (int i = 0; i < TRIES && (best == null || !isFar(best)); i++) {
            double[] place = grounds.find(Prop.MEETING.room, hearth[0], hearth[1], SHORTEST, LONGEST, plot.spots);
            int[] way = place == null ? null : grounds.way(place[0], place[1], hearth[0], hearth[1] + 2);
            if (way == null) continue;
            best = way;
            start = place;
        }
        if (best == null) return false;
        show(Prop.MEETING, start);
        show(Prop.HEARTH, hearth);
        plot.walk = new Walk(best, start[0], start[1]);
        plot.done = 0;
        return true;
    }

    private boolean isFar(int[] way) {
        for (int tile : way) {
            int x = tile % realm.size;
            int y = tile / realm.size;
            if (grounds.fromHome(x, y) < GAP) return false;
        }
        return true;
    }

    private void show(Prop prop, double[] place) {
        plot.spots.add(new Spot(prop, place[0], place[1], realm.ticks()));
        realm.lookout.explore(realm.lords.getFirst(), (int) place[0], (int) place[1], prop.room + 2);
    }

    /** One time each second. Between two of them {@link Walk#go} moves her. */
    void advance() {
        Walk walk = plot.walk;
        if (walk == null) return;
        List<Unit> near = realm.census.near(walk.x, walk.y, SAFE + 1);
        boolean hasHelp = near.stream().anyMatch(u -> u.owner == Realm.PLAYER && u.kind.isSoldier() && !u.kind.isShip() && gap(walk, u) <= BESIDE);
        long thieves = near.stream().filter(u -> u.kind.isStory() && gap(walk, u) <= SAFE).count();
        long hits = near.stream().filter(u -> u.kind.isStory() && gap(walk, u) <= REACH).count();
        boolean isSafe = hasHelp && thieves == 0;
        long rest = isSafe ? REST : 0;
        walk.heal(hits > 0 ? -HURT * hits : rest);
        walk.isLed = isSafe && !walk.isHurt;
        if (walk.attacks < ATTACKS.length && walk.part() >= ATTACKS[walk.attacks]) attack(walk);
        if (realm.ticks() / Realm.TICKS_PER_SECOND % PUSH == 0) foes.push(walk.x, walk.y);
        plot.done = Math.min(99, (int) (100 * walk.part()));
        if (walk.isThere()) arrive(thieves == 0);
    }

    /** She is at the hearth. The mission ends when no thief is left, and the last ones run away. */
    private void arrive(boolean isQuiet) {
        plot.clock = isQuiet ? plot.clock + 1 : 0;
        if (plot.clock >= LATE) foes.clear();
        if (!foes.all().isEmpty()) return;
        plot.done = 100;
        plot.walk = null;
        plot.spots.removeIf(s -> s.prop == Prop.MEETING);
    }

    private void attack(Walk walk) {
        walk.attacks++;
        int tile = walk.way[Math.min(walk.way.length - 1, walk.step + AHEAD)];
        foes.attack(plot.mission().enemies(), tile % realm.size, (double) tile / realm.size, walk.x, walk.y);
        realm.lords.getFirst().tell(Notice.Tone.ALARM, "Wax thieves attack Oona.", walk.x, walk.y);
    }

    private static double gap(Walk walk, Unit unit) {
        return Math.hypot(unit.x - walk.x, unit.y - walk.y);
    }
}
