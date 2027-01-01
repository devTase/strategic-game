package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The fight of the player with the boss of his clan, in a place of its own. A good moment for the shields decides a
 * large part of the damage: a blow that they stop opens the boss, and one that lands stops all weapons.
 */
final class Ordeals {
    static final int HEROES = 4;
    private static final int PEOPLE = 12;
    private static final int START = 25;
    static final int LENGTH = 400;
    static final double FULL = 100;
    private static final double FURY = 1.3;
    /** The great blow of the group does the damage of so many ticks. */
    private static final double SMITE = 24;
    static final int GUARD = 9;
    /** So many ticks before a hit lands, everybody sees that it is certain. */
    static final int SIGN = 9;
    /** A shield that stopped nothing is heavy. */
    private static final int GUARD_REST = 28;
    private static final double GUARD_PART = .12;
    /** The first great blow of the boss, and the time between two of them. */
    private static final int FIRST = 40;
    private static final int PAUSE = 34;
    /** After a stopped blow the boss is open for this time, and all damage is so many times as much. */
    private static final int OPEN = 26;
    private static final double OPEN_FACTOR = 2;
    private static final double BLOCK_FURY = 20;
    private static final double LUCK = .25;
    private static final int HIT_TICKS = 14;
    /** A group that is as strong as a dungeon needs does this part of the damage of a normal attack while nobody helps it. */
    private static final double NORMAL = .7;
    private static final double LEAST = .5;
    private static final double MOST = 1.5;

    private final Realm realm;
    private final Lord lord;
    private final Fellowship fellowship;

    Ordeals(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        this.fellowship = lord.fellowship;
    }

    // --- The start

    Reply start(ClanOrder.Assail o) {
        if (fellowship.clan == null) return Reply.no("You are in no clan.");
        if (fellowship.ordeal != null) return Reply.no("Your people fight already.");
        if (fellowship.chase == null) return Reply.no("The next boss comes tomorrow.");
        if (fellowship.left(lord.id) <= 0) return Reply.no("You have no attacks left today.");
        String obstacle = o.squad() == 0 ? noHeroes(o.heroes()) : noSquad(o.squad());
        if (obstacle != null) return Reply.no(obstacle);
        fellowship.left.merge(lord.id, -1, Integer::sum);
        begin(o.squad() == 0 ? heroes(o.heroes()) : squad(o.squad()));
        return Reply.OK;
    }

    private void begin(List<Unit> people) {
        double[] strengths = people.stream().mapToDouble(realm.depths::strength).toArray();
        double sum = Math.max(1, Arrays.stream(strengths).sum());
        double[] parts = Arrays.stream(strengths).map(s -> s / sum).toArray();
        double power = Math.clamp(Math.sqrt(sum / Den.need(lord.age.ordinal())), LEAST, MOST);
        double rate = NORMAL * power * Chases.blow(lord.age) / LENGTH;
        int start = realm.ticks() + START;
        fellowship.ordeal = new Ordeal(++fellowship.ordeals, fellowship.chase.boss, people, parts, rate, start, start + LENGTH);
        fellowship.ordeal.liftAt = start + FIRST;
        // They do not all hit in the same tick.
        for (int i = 0; i < people.size(); i++) people.get(i).wait = 1 + people.get(i).kind.pause * i / people.size();
    }

    private String noHeroes(List<Champion> heroes) {
        if (heroes.isEmpty()) return "Choose at least one hero.";
        if (heroes.size() > HEROES || heroes.stream().distinct().count() < heroes.size()) return "Choose at most " + HEROES + " heroes.";
        for (Champion champion : heroes) {
            Hero hero = lord.hero(champion);
            if (hero == null) return "You do not have this hero.";
            if (hero.unit == Hero.AWAY) return champion.label + " is away.";
        }
        return null;
    }

    private String noSquad(int number) {
        Squad squad = lord.squad(number);
        if (squad == null) return "There is no such squad.";
        if (squad.journey != null) return "This squad is on a mission.";
        return squad(number).isEmpty() ? "Nobody is in this squad." : null;
    }

    private List<Unit> heroes(List<Champion> heroes) {
        List<Unit> people = new ArrayList<>();
        for (Champion champion : heroes) people.add(copy(Kind.HERO, lord.hero(champion), people.size() + 1));
        return people;
    }

    private List<Unit> squad(int number) {
        List<Unit> people = new ArrayList<>();
        for (Unit unit : realm.depths.choose(realm.quests.units(lord, number))) {
            if (people.size() < PEOPLE) people.add(copy(unit.kind, unit.hero, people.size() + 1));
        }
        return people;
    }

    private Unit copy(Kind kind, Hero hero, int number) {
        Unit unit = new Unit(-number, lord.id, kind, -1000, -1000);
        unit.hero = hero;
        unit.hp = unit.maxHp();
        return unit;
    }

    // --- What the player does

    Reply smite() {
        Ordeal o = fellowship.ordeal;
        if (!isOn(o)) return Reply.no("Nobody fights now.");
        if (o.fury < FULL) return Reply.no("Your people are not ready.");
        if (o.dazedUntil > realm.ticks()) return Reply.no("Your people are on the ground.");
        o.fury = 0;
        Unit leader = o.people.stream().filter(u -> u.hp > 0).findFirst().orElseThrow();
        hit(o, leader, o.rate * SMITE, true);
        end(o);
        return Reply.OK;
    }

    Reply brace() {
        Ordeal o = fellowship.ordeal;
        if (!isOn(o)) return Reply.no("Nobody fights now.");
        if (o.guardReadyAt > realm.ticks()) return Reply.no("The shields are heavy. Wait a moment.");
        o.guardUntil = realm.ticks() + GUARD;
        o.guardReadyAt = realm.ticks() + GUARD_REST;
        return Reply.OK;
    }

    private boolean isOn(Ordeal o) {
        return o != null && !o.isOver && o.startsAt <= realm.ticks();
    }

    Reply retreat() {
        if (fellowship.ordeal == null) return Reply.no("Nobody fights now.");
        if (!fellowship.ordeal.isOver) finish();
        fellowship.ordeal = null;
        return Reply.OK;
    }

    // --- The fight

    /** Each tick. */
    void advance() {
        Ordeal o = fellowship.ordeal;
        int tick = realm.ticks();
        o.hits.removeIf(h -> tick - h.tick() > HIT_TICKS);
        if (o.isOver || tick < o.startsAt) return;
        o.fury = Math.min(FULL, o.fury + FURY);
        if (o.landAt == 0 && tick >= o.liftAt) lift(o);
        else if (o.landAt != 0 && tick >= o.landAt) land(o);
        if (tick >= o.dazedUntil) strike(o);
        end(o);
    }

    /** Each one hits after his own pause. */
    private void strike(Ordeal o) {
        for (int i = 0; i < o.people.size(); i++) {
            Unit unit = o.people.get(i);
            if (unit.hp <= 0 || --unit.wait > 0) continue;
            unit.wait = unit.kind.pause;
            hit(o, unit, o.rate * o.parts[i] * unit.kind.pause * chance(), false);
        }
    }

    /** No two hits are the same: a factor near 1. */
    private double chance() {
        return 1 - LUCK + 2 * LUCK * fellowship.luck.nextDouble();
    }

    private void hit(Ordeal o, Unit unit, double amount, boolean isGreat) {
        double real = amount * (o.openUntil > realm.ticks() ? OPEN_FACTOR : 1);
        o.damage += real;
        o.hits.add(new Ordeal.Hit(realm.ticks(), unit.id, 0, Math.max(1, (int) Math.round(real)), isGreat, false));
    }

    private void lift(Ordeal o) {
        o.landAt = realm.ticks() + o.boss.lift + (o.boss.sway == 0 ? 0 : fellowship.luck.nextInt(o.boss.sway + 1));
        o.hitsLeft = o.boss.hits;
        o.stopped = 0;
        o.blows++;
    }

    /** One hit of the great blow. Shields that go up at the correct time stop it, and they are ready again at once. */
    private void land(Ordeal o) {
        int tick = realm.ticks();
        boolean isBlocked = o.guardUntil >= tick;
        hurt(o, isBlocked);
        if (isBlocked) {
            o.stopped++;
            o.guardReadyAt = tick;
            o.guardUntil = 0;
        } else o.dazedUntil = tick + o.boss.daze;
        if (--o.hitsLeft > 0) {
            o.landAt = tick + o.boss.beat;
            return;
        }
        o.landAt = 0;
        o.liftAt = tick + PAUSE;
        if (o.stopped < o.boss.hits) return;
        o.blocks++;
        o.openUntil = tick + OPEN;
        o.fury = Math.min(FULL, o.fury + BLOCK_FURY);
    }

    private void hurt(Ordeal o, boolean isBlocked) {
        for (Unit unit : o.people) {
            if (unit.hp <= 0) continue;
            double part = o.boss.pain * (isBlocked ? GUARD_PART : 1) * chance();
            int loss = Math.max(1, (int) Math.round(unit.maxHp() * part));
            unit.hp = Math.max(0, unit.hp - loss);
            o.hits.add(new Ordeal.Hit(realm.ticks(), 0, unit.id, loss, true, isBlocked));
        }
    }

    private void end(Ordeal o) {
        if (realm.ticks() >= o.endsAt || !o.isStanding() || o.damage >= fellowship.chase.health) finish();
    }

    /** The damage until now counts. */
    void finish() {
        Ordeal o = fellowship.ordeal;
        o.isOver = true;
        o.landAt = 0;
        o.dealt = Math.min((int) Math.round(o.damage), fellowship.chase.health);
        new Chases(realm, lord).land(lord.id, o.dealt);
    }
}
