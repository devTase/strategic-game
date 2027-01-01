package org.hsh.games.aoe.realm;

import java.util.List;

/**
 * The fight of a ship with a monster of the sea, in a place of its own. The ship shoots by itself. The correct button
 * during the sign of an attack stops it and opens the monster, and the first button during a sign decides.
 */
final class Broadsides {
    /** The ship and the monster look at each other for this time. Then the fight takes this long at most. */
    static final int START = 25;
    static final int LENGTH = 600;
    private static final int SHOT = 10;
    /** A ship that is as strong as the monster needs so many ticks for it with the guns alone. */
    private static final double NORMAL = 518;
    private static final double LUCK = .3;
    private static final double LEAST = .5;
    private static final double MOST = 1.5;
    /** The broadside does as much as the guns in so many ticks. */
    private static final double BROADSIDE = 30;
    static final int RELOAD = 80;
    private static final int FIRST = 30;
    /** From one attack to the next one, without the whistle of the eel. The pause between them is never shorter than this. */
    private static final int CYCLE = 66;
    private static final int SWAY = 20;
    private static final int PAUSE = 20;
    private static final int OPEN = 26;
    private static final double OPEN_FACTOR = 2;
    /** What a complete attack costs the ship, and what it costs if the crew stops it. */
    private static final double HIT = .15;
    private static final double STOPPED = .02;
    /** A shot that leaves the ship when a sign begins is no answer to it. */
    private static final int GRACE = 4;
    /** The crew rests after it moved for nothing. */
    private static final int REST = 20;
    private static final int LONGER_SIGN = 5;
    /** A whistle takes up to so many ticks longer, and nobody knows how many. */
    private static final int WHISTLE_SWAY = 5;
    private static final double SECOND_SKIN = 1.1;
    private static final int BLOW_TICKS = 14;

    private final Realm realm;
    private final Lord lord;
    private final Atlas atlas;
    private final Expedition ship;
    private final Skirmish fight;

    Broadsides(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        atlas = lord.atlas;
        ship = atlas.expedition;
        fight = ship.fight;
    }

    /** The best fighters on board. The rail has no room for more. */
    static int strength(Realm realm, List<Unit> people) {
        return realm.depths.strength(realm.depths.choose(people));
    }

    static Skirmish start(int number, Leviathan monster, int strength, int need) {
        double power = Math.clamp((double) strength / need, LEAST, MOST);
        Skirmish fight = new Skirmish(number, monster, power / NORMAL / monster.health);
        fight.nextAt = START + FIRST;
        fight.firesAt = START;
        return fight;
    }

    // --- The buttons

    Reply act(Helm helm) {
        if (fight.tick < START) return Reply.no("The guns are not in range.");
        boolean isShot = helm == Helm.FIRE && fight.tick >= fight.firesAt;
        boolean isAnswer = fight.beat >= 0 && !(isShot && isTooEarly());
        String obstacle = isAnswer ? obstacleToAnswer(helm) : obstacle(helm);
        if (obstacle != null) return Reply.no(obstacle);
        if (isShot) shoot();
        if (isAnswer) answer(helm == fight.now().answer());
        else if (helm != Helm.FIRE) move(helm);
        end();
        return Reply.OK;
    }

    /** A shot now was meant for the time before this sign, so it is no wrong answer. */
    private boolean isTooEarly() {
        return fight.now().answer() != Helm.FIRE && fight.tick - fight.beatFrom < GRACE;
    }

    /** During a whistle the crew can shoot, which is wrong, but not move. */
    private String obstacleToAnswer(Helm helm) {
        return isWhistle() && helm != Helm.FIRE ? "Wait until the whistle stops." : null;
    }

    /** Null if the ship can do this while nothing attacks, or the reason why not. */
    private String obstacle(Helm helm) {
        if (helm == Helm.FIRE) return fight.tick < fight.firesAt ? "The guns are not ready." : null;
        return fight.tick < fight.movesAt ? "The crew needs a moment." : null;
    }

    private void shoot() {
        fight.firesAt = fight.tick + RELOAD;
        hit(fight.rate * BROADSIDE, Skirmish.Blow.Type.BROADSIDE);
    }

    /** Nothing attacks now, so this stops nothing. */
    private void move(Helm helm) {
        fight.movesAt = fight.tick + REST;
        blow(Skirmish.Blow.Type.valueOf(helm.name()), 0);
    }

    // --- The fight

    /** Each tick. */
    void advance() {
        fight.tick++;
        fight.blows.removeIf(b -> fight.tick - b.tick() > BLOW_TICKS);
        if (fight.tick < START) return;
        boolean isWhistle = isWhistle();
        if (!isWhistle && fight.tick % SHOT == 0) hit(fight.rate * SHOT * chance(), Skirmish.Blow.Type.SHOT);
        if (fight.beat < 0 && fight.tick >= fight.nextAt) attack();
        else if (fight.beat >= 0 && fight.tick >= fight.beatEnds) answer(isWhistle);
        end();
    }

    /** The part of the attack in which the ship must not shoot. */
    private boolean isWhistle() {
        return fight.beat >= 0 && fight.now().answer() == null;
    }

    private double chance() {
        return 1 - LUCK + 2 * LUCK * atlas.luck.nextDouble();
    }

    private void hit(double amount, Skirmish.Blow.Type type) {
        double real = amount * (fight.tick < fight.openUntil ? OPEN_FACTOR : 1);
        fight.health -= real;
        blow(type, (int) Math.round(1000 * real));
    }

    private void blow(Skirmish.Blow.Type type, int amount) {
        fight.blows.add(new Skirmish.Blow(fight.tick, type, amount));
    }

    private void attack() {
        fight.attacks++;
        fight.nextAt = fight.tick + CYCLE + atlas.luck.nextInt(SWAY);
        fight.isHit = false;
        begin(0);
    }

    private void begin(int beat) {
        fight.beat = beat;
        fight.beatFrom = fight.tick;
        fight.beatEnds = fight.tick + fight.now().ticks();
        if (isWhistle()) fight.beatEnds += atlas.luck.nextInt(WHISTLE_SWAY);
        else if (atlas.isFriend(Tribe.HUMFOLK)) fight.beatEnds += LONGER_SIGN;
    }

    /** One part of the attack is over. A shot during the whistle ends the attack at once. */
    private void answer(boolean isStopped) {
        boolean isWhistle = isWhistle();
        if (isWhistle) endWhistle(isStopped);
        else if (isStopped) hurt(STOPPED / signs(), Skirmish.Blow.Type.STOP);
        else hurt(HIT / signs(), Skirmish.Blow.Type.HIT);
        fight.isHit |= !isStopped;
        boolean isBroken = isWhistle && !isStopped;
        if (!isBroken && fight.beat + 1 < fight.monster.beats.size()) begin(fight.beat + 1);
        else endAttack();
    }

    /** The whistle does not count in the time to the next attack. */
    private void endWhistle(boolean isStopped) {
        fight.nextAt += fight.tick - fight.beatFrom;
        if (!isStopped) hurt(HIT, Skirmish.Blow.Type.HIT);
    }

    /** The signs of one attack share its damage. */
    private long signs() {
        return fight.monster.beats.stream().filter(b -> b.answer() != null).count();
    }

    private void endAttack() {
        fight.beat = -1;
        fight.nextAt = Math.max(fight.nextAt, fight.tick + PAUSE);
        if (fight.isHit) return;
        fight.stopped++;
        fight.openUntil = fight.tick + OPEN;
    }

    private void hurt(double part, Skirmish.Blow.Type type) {
        double real = part / (atlas.isFriend(Tribe.PATCHWRIGHTS) ? SECOND_SKIN : 1);
        ship.hull -= real;
        blow(type, (int) Math.round(1000 * real));
    }

    private void end() {
        if (ship.hull < .001) fight.end = Skirmish.End.LOST;
        else if (fight.health <= 0) fight.end = Skirmish.End.WON;
        else if (fight.tick >= START + LENGTH) fight.end = Skirmish.End.DIVED;
        if (fight.end == null) return;
        fight.beat = -1;
        fight.health = Math.max(0, fight.health);
        new Expeditions(realm, lord).end(fight);
    }
}
