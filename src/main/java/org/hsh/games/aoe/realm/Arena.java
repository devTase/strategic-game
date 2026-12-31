package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The duels between the towns. Nobody dies there, and the points of the towns make a ranking. */
final class Arena {
    /** The fighters of one side in a duel of squads. */
    static final int MOST = 8;
    /** Two towns wait this long before their next duel. */
    static final int REST = 3600;
    /** The two sides look at each other before the first hit. */
    private static final int START = 25;
    /** After this time the side with more health wins. */
    private static final int LENGTH = 900;
    static final double FULL = 100;
    /** Fury for each tick. */
    private static final double FURY = 1.25;
    private static final double FIRST_FURY = 30;
    /** The time between the raised weapon and the great blow, so the other side can lift its shield. */
    static final int LIFT = 13;
    /** Everybody hits softer than in a war, so the hero has time for more than one great blow. */
    private static final double SOFT = .65;
    private static final double GREAT = 3.2;
    /** In a duel of squads the great blow hits more people, but not so hard. */
    private static final double GREAT_TEAM = 2.1;
    private static final int GREAT_PEOPLE = 3;
    static final int GUARD = 9;
    static final int GUARD_REST = 45;
    /** What a shield lets through, and the fury for a great blow that it stops. */
    private static final double GUARD_NORMAL = .6;
    private static final double GUARD_GREAT = .15;
    private static final double GUARD_FURY = 35;
    private static final int HIT_TICKS = 14;
    /** Points for a win against a town with the same points. */
    private static final int WIN = 20;
    private static final int LEAST = 8;
    private static final int MOST_POINTS = 40;
    private static final int GOLD = 60;
    private static final double AGE = .25;
    private static final double TEAM = 1.5;
    private static final double STREAK = .1;
    private static final int LONG_STREAK = 5;
    /** Each of so many wins in a row brings a chest. */
    private static final int CHEST = 3;
    private static final int LESSON = 50;
    /** A fair fight makes two towns like each other a little more. */
    private static final double TRUST = 2;

    private final Realm realm;

    Arena(Realm realm) {
        this.realm = realm;
    }

    // --- The fighters

    /** A copy with full health. */
    private Unit copy(Lord lord, Kind kind, Hero hero, int number) {
        Unit unit = new Unit(-number, lord.id, kind, -1000, -1000);
        unit.hero = hero;
        unit.hp = unit.maxHp();
        return unit;
    }

    /** The hero that fights for a computer town, or null. */
    static Hero champion(Lord lord) {
        return lord.heroes.stream().max(Comparator.comparingInt(h -> h.hp() + 10 * h.attack())).orElse(null);
    }

    List<Unit> alone(Lord lord, Hero hero, int first) {
        return new ArrayList<>(List.of(copy(lord, Kind.HERO, hero, first)));
    }

    /** The heroes and the best soldiers of a group. */
    List<Unit> team(Lord lord, List<Unit> group, int first) {
        List<Unit> people = new ArrayList<>();
        for (Unit unit : realm.depths.choose(group)) if (people.size() < MOST) people.add(copy(lord, unit.kind, unit.hero, first + people.size()));
        return people;
    }

    /** The hero of a computer town and its best soldiers. Null if it has no hero. */
    List<Unit> team(Lord lord, int count, int first) {
        Hero hero = champion(lord);
        if (hero == null) return null;
        List<Unit> people = alone(lord, hero, first);
        List<Unit> soldiers = realm.census.units(lord.id).stream().filter(u -> u.owner == lord.id && u.hero == null).toList();
        for (Unit unit : realm.depths.choose(soldiers)) if (people.size() < count) people.add(copy(lord, unit.kind, null, first + people.size()));
        return people;
    }

    int power(List<Unit> people) {
        return realm.depths.strength(people);
    }

    // --- The duel

    void start(Lord lord, Lord other, List<Unit> own, List<Unit> theirs, boolean isTeam) {
        int start = realm.ticks() + START;
        Duel.Side one = new Duel.Side(lord.id, own, first(lord));
        Duel.Side two = new Duel.Side(other.id, theirs, first(other));
        lord.duel = new Duel(++lord.duels, isTeam, one, two, start, start + LENGTH);
        for (Duel.Side side : List.of(one, two)) for (int i = 0; i < side.people.size(); i++) side.people.get(i).wait = 1 + (side.people.get(i).kind.pause * i / side.people.size() + lord.luck(realm.ticks()).nextInt(6));
        lord.ringAt[other.id] = other.ringAt[lord.id] = realm.ticks() + REST;
    }

    private double first(Lord lord) {
        return level(lord.id) == null ? FIRST_FURY : lord.luck(realm.ticks()).nextInt((int) (2 * FIRST_FURY));
    }

    /** Null for a person. */
    private Level level(int lord) {
        return realm.rivals.stream().filter(r -> r.id() == lord).map(Rival::level).findFirst().orElse(null);
    }

    void advance(Lord lord) {
        Duel duel = lord.duel;
        int tick = realm.ticks();
        duel.hits.removeIf(h -> tick - h.tick() > HIT_TICKS);
        if (duel.isOver() || tick < duel.startsAt) return;
        for (Duel.Side side : List.of(duel.one, duel.two)) {
            if (side.blowAt == 0) side.fury = Math.min(FULL, side.fury + FURY);
            Level level = level(side.lord);
            if (level != null) decide(lord, duel, side, level);
        }
        for (Duel.Side side : List.of(duel.one, duel.two)) {
            Duel.Side other = duel.against(side);
            if (side.blowAt != 0 && tick >= side.blowAt && !side.people.isEmpty()) blow(duel, side, other);
            for (Unit unit : List.copyOf(side.people)) {
                if (--unit.wait > 0 || other.people.isEmpty()) continue;
                unit.wait = unit.kind.pause;
                if (unit.kind == Kind.MONK) mend(duel, side, unit);
                else hit(duel, unit, target(side, other, unit), other, 1, false);
            }
        }
        boolean isEnd = duel.one.people.isEmpty() || duel.two.people.isEmpty() || tick >= duel.endsAt;
        if (isEnd) finish(lord, part(duel.one) > part(duel.two));
    }

    private static double part(Duel.Side side) {
        return (double) side.health() / side.most;
    }

    /** A computer uses its great blow at once. It sees the weapon of the other side, and sometimes it is fast enough. */
    private void decide(Lord lord, Duel duel, Duel.Side side, Level level) {
        Duel.Side other = duel.against(side);
        int tick = realm.ticks();
        if (side.fury >= FULL) lift(side);
        if (other.blowAt > side.seen) {
            side.seen = other.blowAt;
            if (lord.luck(tick).nextInt(100) < level.nerve) side.guardAt = other.blowAt - 2 - lord.luck(tick).nextInt(4);
        }
        if (side.guardAt == tick && side.guardReadyAt <= tick) guard(side);
    }

    /** The hero lifts the weapon. The blow lands a moment later. */
    void lift(Duel.Side side) {
        side.fury = 0;
        side.blowAt = realm.ticks() + LIFT;
    }

    void guard(Duel.Side side) {
        side.guardUntil = realm.ticks() + GUARD;
        side.guardReadyAt = realm.ticks() + GUARD_REST;
    }

    private void blow(Duel duel, Duel.Side side, Duel.Side other) {
        side.blowAt = 0;
        Unit leader = side.leader();
        if (other.guardUntil >= realm.ticks()) other.fury = Math.min(FULL, other.fury + GUARD_FURY);
        List<Unit> all = duel.isTeam ? front(other) : other.people;
        for (Unit unit : List.copyOf(all.subList(0, Math.min(all.size(), GREAT_PEOPLE)))) hit(duel, leader, unit, other, duel.isTeam ? GREAT_TEAM : GREAT, true);
        leader.wait = leader.kind.pause;
    }

    /** Who fights hand to hand stands in front of the archers. */
    private static List<Unit> front(Duel.Side side) {
        List<Unit> front = side.people.stream().filter(u -> u.reach() == 0 && u.kind != Kind.MONK).toList();
        return front.isEmpty() ? side.people : front;
    }

    private static Unit target(Duel.Side side, Duel.Side other, Unit unit) {
        if (unit.reach() > 0) return other.people.stream().min(Comparator.comparingInt(u -> u.hp)).orElseThrow();
        List<Unit> front = front(other);
        return front.get(side.people.indexOf(unit) % front.size());
    }

    private void hit(Duel duel, Unit by, Unit unit, Duel.Side other, double factor, boolean isGreat) {
        boolean isBlocked = other.guardUntil >= realm.ticks();
        double part = !isBlocked ? 1 : isGreat ? GUARD_GREAT : GUARD_NORMAL;
        int damage = Math.max(1, (int) Math.round(realm.might.blow(by, unit.kind) * SOFT * factor * part / (1 + .05 * realm.might.armour(unit))));
        unit.hp -= damage;
        duel.hits.add(new Duel.Hit(realm.ticks(), by.id, unit.id, damage, isGreat, isBlocked));
        if (unit.hp > 0) return;
        unit.hp = 0;
        other.people.remove(unit);
    }

    private void mend(Duel duel, Duel.Side side, Unit monk) {
        Unit weak = side.people.stream().min(Comparator.comparingDouble(u -> (double) u.hp / u.maxHp())).orElseThrow();
        int heal = Math.min(weak.maxHp() - weak.hp, 6 + 2 * realm.lords.get(side.lord).age.ordinal());
        if (heal <= 0) return;
        weak.hp += heal;
        duel.hits.add(new Duel.Hit(realm.ticks(), monk.id, weak.id, -heal, false, false));
    }

    // --- The end

    private void finish(Lord lord, boolean isWon) {
        Duel duel = lord.duel;
        Lord other = realm.lords.get(duel.two.lord);
        duel.winner = isWon ? lord.id : other.id;
        Lord winner = isWon ? lord : other;
        Lord loser = isWon ? other : lord;
        int won = Math.clamp(WIN + (loser.points - winner.points) / 10, LEAST, MOST_POINTS);
        int lost = Math.min(loser.points, won / 2);
        winner.points += won;
        loser.points -= lost;
        duel.points = isWon ? won : -lost;
        realm.bond(lord.id, other.id).trust(other.id, TRUST);
        realm.bond(lord.id, other.id).trust(lord.id, TRUST);
        lord.streak = isWon ? lord.streak + 1 : 0;
        double age = 1 + AGE * lord.age.ordinal();
        learn(lord, duel, (int) (LESSON * age * (isWon ? 1 : .4)));
        if (isWon) {
            lord.victories++;
            lord.did(Duty.DUEL, 1);
            duel.gold = (int) Math.round(GOLD * age * (duel.isTeam ? TEAM : 1) * (1 + STREAK * Math.min(LONG_STREAK, lord.streak - 1)) / 10) * 10;
            duel.gems = 2 + Rank.of(lord.points).ordinal() / 2;
            if (lord.streak % CHEST == 0) duel.chests++;
            promote(lord, duel);
        }
        lord.stock[Stuff.GOLD.ordinal()] += duel.gold;
        lord.gems += duel.gems;
        // Nobody opens the door for a computer.
        if (level(lord.id) != null) leave(lord);
    }

    private void promote(Lord lord, Duel duel) {
        Rank rank = Rank.of(lord.points);
        if (rank.ordinal() <= lord.rank) return;
        for (Rank one : Rank.values()) {
            if (one.ordinal() <= lord.rank || one.ordinal() > rank.ordinal()) continue;
            duel.gems += one.gems;
            if (one.isRoyal) duel.royals++;
            else duel.chests++;
        }
        lord.rank = rank.ordinal();
        duel.isNewRank = true;
    }

    private void learn(Lord lord, Duel duel, int lesson) {
        for (Hero hero : duel.heroes) {
            int before = hero.hp();
            if (!hero.learn(lord, lesson)) continue;
            Unit unit = realm.units.get(hero.unit);
            if (unit != null) unit.hp += hero.hp() - before;
            lord.tell(Notice.Tone.GOOD, hero.champion.label + " is now level " + hero.level + ".", -1, -1);
        }
    }

    /** The town goes home with its chests. Who leaves a fight loses it. */
    void leave(Lord lord) {
        if (!lord.duel.isOver()) finish(lord, false);
        Duel duel = lord.duel;
        lord.duel = null;
        for (int i = 0; i < duel.chests; i++) realm.fortune.open(lord, false, -1, -1);
        for (int i = 0; i < duel.royals; i++) realm.fortune.open(lord, true, -1, -1);
    }
}
