package org.hsh.games.aoe.realm;

import java.util.List;
import java.util.function.Predicate;

/** The missions that only the story brings: their places, and what the player must do there. {@link Escort} has the way with Oona. */
final class Trials {
    /** Somebody of the player is at a thing. */
    static final double TOUCH = 2.6;
    /** The cat hears people from here. */
    private static final double HEARD = 4.5;
    /** The soldiers of the player hold a place from here. */
    static final double HELD = 8;
    /** The enemies of a place come back when nobody was in this distance for so many seconds. */
    static final double AWAY = 14;
    static final int BACK_SECONDS = 45;
    /** Seconds beside a beacon. */
    static final int BEACON_SECONDS = 10;
    /** A place that nobody holds for so many seconds starts again. */
    private static final int LOST_SECONDS = 10;
    /** Seconds after the time of a place, and then the last enemies run away. */
    private static final int LATE = 20;
    /** The first wave comes after some seconds, and then one after the other, one for each minute of the mission. */
    private static final int FIRST_WAVE = 5;
    static final int WAVE_SECONDS = 55;
    private static final double WAVE_GAP = 9;
    /** Tiles between two drops of wax, and between two places of the cat. */
    private static final double TRAIL_LEAST = 10;
    private static final double TRAIL_MOST = 17;
    private static final double HOUSES = 4;
    /** Hesper hits so hard, and so often. */
    private static final int KNIGHT = 14;
    private static final int KNIGHT_SECONDS = 2;

    private final Realm realm;
    private final Plot plot;
    private final Foes foes;
    private final Grounds grounds;

    Trials(Realm realm, Foes foes, Grounds grounds) {
        this.realm = realm;
        this.foes = foes;
        this.grounds = grounds;
        plot = realm.lords.getFirst().plot;
    }

    /** Puts the things of a mission on the map. False if there is no place now. */
    boolean open(Act act) {
        return switch (act.aim()) {
            case FREE -> camp(put(Prop.WAX_CART), act);
            case STAND -> {
                boolean isSet = true;
                for (int i = plot.done; i < act.amount() && isSet; i++) isSet = put(Prop.BEACON) != null;
                yield isSet;
            }
            case HOLD -> plot.now() == Chapter.FIRST_HEARTH ? hearth() : put(Prop.TOLL_HOUSE) != null;
            case TRAIL -> put(Prop.WAX_DROP) != null;
            case FIND -> put(Prop.CAT) != null;
            case BREAK -> town(put(Prop.WAX_TOWN), act);
            default -> new Escort(realm, foes, grounds).open();
        };
    }

    /** The place of the boss of the chapter. */
    boolean openLair(Boss boss) {
        Spot lair = put(Prop.LAIR);
        if (lair == null) return false;
        foes.put(boss.kind, lair.x, lair.y);
        guard(boss, lair);
        return true;
    }

    private void guard(Boss boss, Spot lair) {
        if (boss.guard != null) foes.put(boss.guard, boss.guards, lair.x, lair.y, 2);
    }

    private Spot put(Prop prop) {
        double[] place = grounds.find(prop, plot.spots);
        return place == null ? null : put(prop, place);
    }

    private Spot put(Prop prop, double[] place) {
        Spot spot = new Spot(prop, place[0], place[1], realm.ticks());
        plot.spots.add(spot);
        realm.lookout.explore(realm.lords.getFirst(), (int) spot.x, (int) spot.y, prop.room + 2);
        return spot;
    }

    /** The hearth is where Oona showed it, or at a new place if that one is lost. */
    private boolean hearth() {
        return plot.spots.stream().anyMatch(s -> s.prop == Prop.HEARTH) || put(Prop.HEARTH) != null;
    }

    private boolean camp(Spot spot, Act act) {
        if (spot != null) foes.put(Kind.WAX_THIEF, act.enemies(), spot.x, spot.y, 2);
        return spot != null;
    }

    private boolean town(Spot spot, Act act) {
        if (spot == null) return false;
        foes.put(Kind.WAX_HOUSE, act.amount() - plot.done, spot.x, spot.y, HOUSES);
        return camp(spot, act);
    }

    // --- Each second

    void advance(Act act) {
        if (act.aim() == Aim.ESCORT) {
            new Escort(realm, foes, grounds).advance();
            return;
        }
        Spot spot = plot.target();
        if (spot == null) return;
        switch (act.aim()) {
            case FREE -> free(spot, act);
            case STAND -> plot.spots.stream().filter(s -> s.prop == Prop.BEACON && !s.isDone).forEach(this::light);
            case HOLD -> hold(spot, act);
            case TRAIL -> trail(spot, act);
            case FIND -> seek(spot, act);
            default -> raze(spot, act);
        }
    }

    private boolean isNear(Spot spot, double range, Predicate<Unit> who) {
        return realm.census.near(spot.x, spot.y, range).stream().anyMatch(u -> u.owner == Realm.PLAYER && u.kind != Kind.LURKER && !u.kind.isShip() && who.test(u));
    }

    boolean hasPeople(Spot spot, double range) {
        return isNear(spot, range, u -> true);
    }

    private void complete(Spot spot) {
        spot.isDone = true;
        spot.since = realm.ticks();
        plot.done++;
    }

    private void free(Spot cart, Act act) {
        if (foes.count(Kind.WAX_THIEF) > 0) refill(cart, Kind.WAX_THIEF, act.enemies());
        else if (hasPeople(cart, TOUCH)) complete(cart);
    }

    /** Guards who fell come back when the group of the player is gone. */
    private void refill(Spot spot, Kind kind, int count) {
        long left = foes.count(kind);
        plot.quiet = left == count || hasPeople(spot, AWAY) ? 0 : plot.quiet + 1;
        if (plot.quiet < BACK_SECONDS) return;
        for (Unit unit : foes.all()) if (unit.kind == kind) foes.remove(unit);
        foes.put(kind, count, spot.x, spot.y, 2);
        plot.quiet = 0;
    }

    void refill(Boss boss, Spot lair) {
        if (boss.guard != null) refill(lair, boss.guard, boss.guards);
    }

    private void light(Spot beacon) {
        beacon.work = hasPeople(beacon, TOUCH) ? beacon.work + 1 : Math.max(0, beacon.work - 1);
        if (beacon.work >= BEACON_SECONDS) complete(beacon);
    }

    /** The time runs while a soldier is there. The last enemies must fall too. */
    private void hold(Spot spot, Act act) {
        boolean isHeld = isNear(spot, HELD, u -> u.kind.isSoldier());
        if (plot.clock == 0 && !isHeld) return;
        plot.quiet = isHeld ? 0 : plot.quiet + 1;
        if (plot.quiet >= LOST_SECONDS) {
            foes.clear();
            plot.startAgain();
            return;
        }
        if (isHeld) plot.clock++;
        besiege(spot, act);
        plot.done = Math.min(plot.clock, act.amount() - 1);
        if (plot.clock >= act.amount() + LATE) foes.clear();
        if (plot.clock < act.amount() || !foes.all().isEmpty()) return;
        complete(spot);
        plot.done = act.amount();
    }

    private void besiege(Spot spot, Act act) {
        int waves = act.amount() / 60;
        if (plot.wave < waves && plot.clock >= FIRST_WAVE + plot.wave * WAVE_SECONDS) wave(spot, act.enemies());
        if (plot.clock % Foes.PUSH_SECONDS == 0) foes.push(spot.x, spot.y);
        if (spot.prop == Prop.TOLL_HOUSE && plot.clock % KNIGHT_SECONDS == 0) help(spot);
    }

    /** One group from one side. Their place is the spot, so nobody can lead them away. */
    private void wave(Spot spot, int count) {
        double turn = plot.wave++ * 2.3 + 1;
        foes.attack(count, spot.x + Math.cos(turn) * WAVE_GAP, spot.y + Math.sin(turn) * WAVE_GAP, spot.x, spot.y);
        realm.lords.getFirst().tell(Notice.Tone.ALARM, "Wave " + plot.wave + " comes.", spot.x, spot.y);
    }

    /** Dame Hesper stands at the door of her toll house. */
    private void help(Spot house) {
        foes.all().stream().filter(u -> house.gap(u.x, u.y) < TOUCH + 1).findFirst().ifPresent(u -> {
            house.work = realm.ticks();
            realm.battle().hit(u, KNIGHT, null, Realm.PLAYER, 0);
        });
    }

    /** The houses of the false town are foes, so the ones that are gone are done. */
    private void raze(Spot town, Act act) {
        plot.done = act.amount() - (int) foes.count(Kind.WAX_HOUSE);
        refill(town, Kind.WAX_THIEF, act.enemies());
    }

    private void trail(Spot drop, Act act) {
        if (!hasPeople(drop, TOUCH)) return;
        double[] next = plot.done + 1 < act.amount() ? next(drop) : null;
        complete(drop);
        if (next != null) put(Prop.WAX_DROP, next);
        else if (plot.done < act.amount()) plot.isSet = false;
    }

    private void seek(Spot cat, Act act) {
        if (plot.done == act.amount() - 1) {
            if (hasPeople(cat, TOUCH)) complete(cat);
            return;
        }
        double[] next = hasPeople(cat, HEARD) ? next(cat) : null;
        if (next == null) return;
        cat.run(next[0], next[1], realm.ticks());
        realm.lookout.explore(realm.lords.getFirst(), (int) cat.x, (int) cat.y, 3);
        plot.done++;
    }

    private double[] next(Spot from) {
        return grounds.find(1, from.x, from.y, TRAIL_LEAST, TRAIL_MOST, List.of(from));
    }
}
