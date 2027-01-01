package org.hsh.games.aoe.realm;

import java.util.List;

/**
 * The story of the player: one mission after the other, and a boss at the end of each chapter. Only the player has it. It
 * has its own chance and its own numbers for its enemies, so the rivals are the same with it and without it.
 */
final class Plots {
    /** For each mission. The boss gives more. */
    static final int GEMS = 5;
    private static final int SECOND = Realm.TICKS_PER_SECOND;
    /** So often the story looks if its places are still good. */
    private static final int CHECK_TICKS = 30 * SECOND;
    /** A place that is not on the map now is looked for again after this time. */
    private static final int AGAIN_TICKS = 5 * SECOND;
    /** A boss who goes away is on the map for this time. */
    static final int EXIT_TICKS = 6 * SECOND;
    /** The player cannot build so near to a place of the story. */
    private static final double TAKEN = 3;

    private final Realm realm;
    private final Lord lord;
    private final Plot plot;
    final Foes foes;

    Plots(Realm realm) {
        this.realm = realm;
        lord = realm.lords.getFirst();
        plot = lord.plot;
        foes = new Foes(realm);
    }

    /** One tick. */
    void advance() {
        if (lord.isFallen) return;
        if (plot.walk != null) plot.walk.go(realm.size);
        if (realm.ticks() % SECOND != 0) return;
        plot.spots.removeIf(s -> s.prop.isExit() && realm.ticks() - s.since > EXIT_TICKS);
        Site home = realm.centre(Realm.PLAYER);
        if (plot.isOver() || home == null) return;
        if (!plot.hasBegun) {
            plot.hasBegun = true;
            plot.say(plot.now(), Moment.START);
        }
        foes.check();
        Grounds grounds = new Grounds(realm, plot, home);
        Trials trials = new Trials(realm, foes, grounds);
        if (realm.ticks() % CHECK_TICKS == 0) tidy(trials, grounds);
        if (plot.isFinale()) fight(trials);
        else act(trials, plot.mission());
    }

    private void act(Trials trials, Act act) {
        if (act.aim().isStory()) {
            if (!plot.isSet && !set(trials, act)) return;
            trials.advance(act);
        }
        if (act.done(realm, lord) >= act.amount()) complete(act);
    }

    /** Puts the things of the mission on the map. */
    private boolean set(Trials trials, Act act) {
        if (isWaiting()) return false;
        boolean isSet = trials.open(act);
        if (isSet) say(Moment.THIRD);
        else plot.leave();
        remember(isSet);
        return isSet;
    }

    /** The last search found no place, and it is not time for the next one. */
    private boolean isWaiting() {
        return plot.quiet > 0 && realm.ticks() % AGAIN_TICKS != 0;
    }

    private void remember(boolean isSet) {
        plot.isSet = isSet;
        plot.quiet = isSet ? 0 : 1;
    }

    private void complete(Act act) {
        lord.gems += GEMS;
        lord.tell(Notice.Tone.GOOD, act.label() + ": complete. +" + GEMS + " gems.", -1, -1);
        if (act.aim().isStory()) say(Moment.DONE);
        plot.act++;
        plot.startAgain();
        plot.isSet = false;
        plot.walk = null;
        // The next place is the only one that waits. The hearth waits for the last chapter.
        for (Spot spot : plot.spots) if (spot.prop != Prop.HEARTH) spot.isDone = true;
        if (plot.isFinale() || plot.mission().aim().isStory()) return;
        // A town that did this long ago does not hear about it.
        if (plot.mission().done(realm, lord) < plot.mission().amount()) say(plot.act == 1 ? Moment.SECOND : Moment.FOURTH);
    }

    /** One time for each moment, also if the place changes. */
    private void say(Moment moment) {
        if (plot.talks.stream().noneMatch(t -> t.chapter() == plot.now() && t.moment() == moment)) plot.say(plot.now(), moment);
    }

    private void fight(Trials trials) {
        Boss boss = plot.now().boss;
        if (plot.isSet && foes.count(boss.kind) == 0) plot.leave();
        if (plot.isSet) {
            trials.refill(boss, plot.target());
            return;
        }
        if (isWaiting()) return;
        foes.clear();
        remember(trials.openLair(boss));
        if (plot.isSet) say(Moment.BOSS);
    }

    /** A place that is lost comes again somewhere else, if nobody of the player is there now. */
    private void tidy(Trials trials, Grounds grounds) {
        List<Spot> lost = plot.spots.stream().filter(s -> !trials.hasPeople(s, Trials.AWAY) && !grounds.isGood(s)).toList();
        plot.spots.removeAll(lost);
        if (!plot.isSet || lost.stream().allMatch(s -> s.isDone)) return;
        foes.clear();
        plot.leave();
    }

    /** The player cannot build here. The towns of the others can, and then the place moves. */
    boolean isTaken(int owner, int x, int y) {
        return owner == Realm.PLAYER && plot.spots.stream().anyMatch(s -> !s.isDone && s.gap(x + .5, y + .5) < TAKEN);
    }

    /** The boss of the chapter fell or gave up. */
    void win(Unit unit) {
        plot.foes.remove((Integer) unit.id);
        if (plot.isOver() || !plot.isFinale() || plot.now().boss.kind != unit.kind) return;
        Chapter chapter = plot.now();
        foes.clear();
        say(Moment.FALL);
        leave(unit);
        lord.gems += chapter.boss.gems;
        lord.tell(Notice.Tone.GOOD, "Chapter complete: " + chapter.title + ". +" + chapter.boss.gems + " gems.", unit.x, unit.y);
        reward(chapter.bounty, unit);
        plot.leave();
        plot.chapter++;
        plot.act = plot.done = 0;
        plot.hasBegun = false;
    }

    /** Some bosses do not fall. They run away, or they sit down at the fire. */
    private void leave(Unit unit) {
        plot.spots.removeIf(s -> s.prop != Prop.HEARTH);
        switch (unit.kind) {
            case RUSK -> show(Prop.RUSK, unit.x, unit.y);
            case TALLOW -> show(Prop.TALLOW, unit.x, unit.y);
            case TALLOW_LAST -> {
                if (plot.spots.isEmpty()) show(Prop.HEARTH, unit.x, unit.y);
                Spot fire = plot.spots.getFirst();
                fire.isDone = true;
                show(Prop.BROTHER, fire.x, fire.y);
            }
            default -> {
            }
        }
    }

    private void show(Prop prop, double x, double y) {
        Spot spot = new Spot(prop, x, y, realm.ticks());
        spot.isDone = true;
        plot.spots.add(spot);
    }

    /** The chance is the one of the player, so the chests of the others stay the same. */
    private void reward(Chapter.Bounty bounty, Unit unit) {
        Fortune fortune = new Fortune(realm, lord.luck(realm.ticks()));
        // The show of the chapter has the new friend already, so there is no second one.
        if (bounty.hero() != null) {
            fortune.star(lord, bounty.hero());
            lord.prizes.removeLast();
        }
        if (bounty.beast() != null) {
            realm.stable.join(lord, bounty.beast());
            lord.prizes.removeLast();
        }
        for (int i = 0; i < bounty.chests(); i++) fortune.open(lord, false, unit.x, unit.y);
        for (int i = 0; i < bounty.royals(); i++) fortune.open(lord, true, unit.x, unit.y);
        if (bounty.gear() != null) new Smithy(realm, lord).gift(bounty.gear());
    }

    /** The player heard this, or did not want to. */
    Reply listen(int talk) {
        if (talk < 1 || talk > plot.talks.size()) return Reply.no("Nobody said this.");
        plot.heard = Math.max(plot.heard, talk);
        return Reply.OK;
    }
}
