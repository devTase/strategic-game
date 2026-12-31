package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

/** The entrances of the dungeons, and what happens to a group inside. */
final class Depths {
    /** The ways are narrow, so not more people than this can go in. */
    static final int MOST = 12;
    /** One entrance for this many tiles of the length of a side. */
    private static final int TILES = 40;
    private static final int CHECK_TICKS = 600;
    private static final int TRIES = 60;
    /** No entrance is nearer to a building of a town than this. */
    private static final double TOWN = 15;
    /** The first one is not farther from the player than this. */
    private static final double NEAR = 34;
    /** No two entrances are nearer to each other. */
    private static final double GAP = 22;
    /** The group waits for all its people in this distance from the entrance. */
    private static final double DOOR = 3.5;
    /** The way into a room. */
    private static final int WALK = 12;
    /** Gold of one normal room in the first age. */
    private static final double GOLD = 45;
    private static final double STUFF = 35;
    /** More treasure for each age and for each room. */
    private static final double AGE = .3;
    private static final double ROOM = .15;
    /** The gems of a guarded treasure and of the boss. */
    private static final int HOARD_GEMS = 2;
    private static final int BOSS_GEMS = 10;
    /** The chance in percent that a boss guards an egg. */
    private static final int EGG_CHANCE = 70;
    /** One of so many guarded treasures has a chest too. */
    private static final int CHEST = 3;
    private static final double SPRING = .45;
    private static final double TRAP = .2;
    private static final int CRY_TICKS = 50;
    private static final int MOST_CRIES = 3;
    private static final double CRY_HEAL = .15;
    /** After a fight everybody rests for a moment, and a healer helps. */
    private static final double REST = .08;
    private static final double HEALER = .15;
    /** A boss hits so many people at one time. */
    private static final int BLOW = 3;
    /** One of so many soldiers falls when the group runs from a fight. */
    private static final int LOSS = 4;
    private static final int HIT_TICKS = 12;

    private final Realm realm;

    Depths(Realm realm) {
        this.realm = realm;
    }

    // --- The entrances

    /** All entrances of a new map. */
    void open() {
        Site home = realm.census.sites(Realm.PLAYER).stream().filter(s -> s.owner == Realm.PLAYER && s.structure == Structure.TOWN_CENTER).findFirst().orElse(null);
        if (home != null) open(Den.OLD_MINE, home);
        while (count() < (realm.isWorld() ? 2 * World.AROUND : realm.size) / TILES && open(next(), null)) ;
    }

    private long count() {
        return entrances().count();
    }

    private Stream<Node> entrances() {
        return Arrays.stream(Den.values()).flatMap(d -> realm.census.nodes(d.entrance).stream());
    }

    /** A type that is not on the map yet, if there is one for the age of the player. */
    private Den next() {
        int age = realm.lords.getFirst().age.ordinal();
        List<Den> all = Arrays.stream(Den.values()).filter(d -> d.age.ordinal() <= age + 3).toList();
        List<Den> free = all.stream().filter(d -> realm.census.nodes(d.entrance).isEmpty()).toList();
        List<Den> choice = free.isEmpty() ? all : free;
        return choice.get(realm.deepLuck.nextInt(choice.size()));
    }

    /** False if there is no place for it. */
    private boolean open(Den den, Site near) {
        Site home = realm.centre(Realm.PLAYER);
        if (home == null) home = realm.sites.values().stream().filter(s -> s.owner >= 0 && s.structure == Structure.TOWN_CENTER).findFirst().orElse(null);
        if (home == null) return false;
        for (int i = 0; i < TRIES; i++) {
            int[] spot = spot(near);
            int x = spot[0];
            int y = spot[1];
            if (!isFree(x, y) || !realm.hasWay(home, (y + 1) * realm.size + x)) continue;
            realm.grow(den.entrance, x, y);
            return true;
        }
        return false;
    }

    private int[] spot(Site near) {
        Random luck = realm.deepLuck;
        int[] spot = World.spot(realm, luck);
        if (near == null) return spot;
        double turn = luck.nextDouble() * 2 * Math.PI;
        double far = TOWN + 3 + luck.nextDouble() * (NEAR - TOWN - 3);
        return new int[]{(int) (near.centreX() + Math.cos(turn) * far), (int) (near.centreY() + Math.sin(turn) * far)};
    }

    private boolean isFree(int x, int y) {
        for (int ty = y - 1; ty <= y + 1; ty++) {
            for (int tx = x - 1; tx <= x + 1; tx++) {
                if (!realm.isOpen(tx, ty) || !realm.terrain(tx, ty).canBuild || realm.nodeAt(tx, ty) != null || realm.siteAt(tx, ty) != null) return false;
            }
        }
        if (realm.isVisible(Realm.PLAYER, x, y)) return false;
        if (realm.units.values().stream().anyMatch(u -> u.owner >= 0 && Math.hypot(u.x - x, u.y - y) < 4)) return false;
        if (entrances().anyMatch(n -> Math.hypot((double) n.x - x, (double) n.y - y) < GAP)) return false;
        return realm.sites.values().stream().noneMatch(s -> Math.hypot(s.centreX() - x, s.centreY() - y) < TOWN);
    }

    // --- The way in

    /** How strong a unit is in a fight: twice as many of them have twice this number. */
    double strength(Unit unit) {
        if (unit.kind == Kind.MONK) return 12;
        return Math.sqrt(unit.hp * realm.might.blow(unit, null) * 10.0 / unit.kind.pause) * (1 + .05 * realm.might.armour(unit));
    }

    int strength(List<Unit> people) {
        return (int) Math.round(people.stream().mapToDouble(this::strength).sum());
    }

    /** The heroes and the strongest soldiers of a group. */
    List<Unit> choose(List<Unit> group) {
        return group.stream().filter(u -> u.kind.canJoin() && !u.kind.isMachine())
                .sorted(Comparator.comparing((Unit u) -> u.hero == null).thenComparing(u -> -strength(u)).thenComparing(u -> u.id)).limit(MOST).toList();
    }

    /** A unit on its way to an entrance. The group goes in when everybody is there. */
    void enter(Unit unit, Node node) {
        Lord lord = realm.lords.get(unit.owner);
        if (lord.delve != null) {
            unit.rest();
            return;
        }
        if (Realm.gap(unit, node.x, node.y, 1) > 1.5) {
            if (unit.way == null && !realm.route(unit, node.x, node.y, 1, 1)) unit.rest();
            else realm.walk(unit);
            return;
        }
        unit.stand();
        List<Unit> group = realm.census.units(unit.owner).stream().filter(u -> u.owner == unit.owner && u.task == Task.ENTER && u.target == node.id).toList();
        if (group.stream().anyMatch(u -> Realm.gap(u, node.x, node.y, 1) > DOOR)) return;
        if (group.stream().allMatch(u -> u.hero == null)) {
            group.forEach(Unit::rest);
            return;
        }
        start(lord, node, group);
    }

    void start(Lord lord, Node node, List<Unit> group) {
        Den den = Den.of(node.growth);
        List<Unit> people = new ArrayList<>(choose(group));
        for (Unit unit : group) unit.rest();
        for (Unit unit : people) {
            realm.units.remove(unit.id);
            unit.wait = 0;
            if (unit.hero != null) unit.hero.unit = Hero.AWAY;
        }
        lord.delve = new Delve(++lord.delves, den, den.level(lord.age), people, node.x, node.y);
        lord.delve.cries = Math.min(MOST_CRIES, 1 + (int) people.stream().filter(u -> u.hero != null).count());
        // Nobody finds the same way in again.
        realm.remove(node);
        doors(lord.delve);
        lord.tell(Notice.Tone.NEWS, "Your people are in the " + den.label + ".", node.x + .5, node.y + .5);
    }

    private void doors(Delve delve) {
        delve.doors.clear();
        if (delve.room == delve.den.rooms) return;
        if (delve.room == delve.den.rooms - 1) {
            delve.doors.add(Chamber.BOSS);
            return;
        }
        int count = 2 + realm.deepLuck.nextInt(2);
        while (delve.doors.size() < count) {
            Chamber chamber = draw();
            if (!delve.doors.contains(chamber)) delve.doors.add(chamber);
        }
    }

    private Chamber draw() {
        int roll = realm.deepLuck.nextInt(100);
        for (Chamber chamber : Chamber.values()) if ((roll -= chamber.chance) < 0) return chamber;
        return Chamber.FOES;
    }

    // --- Inside

    /** The group goes through a door of the list. */
    void go(Lord lord, int door) {
        Delve delve = lord.delve;
        Chamber chamber = delve.doors.get(door);
        delve.isSecret = chamber == Chamber.SECRET;
        if (delve.isSecret) {
            int roll = realm.deepLuck.nextInt(10);
            chamber = roll < 4 ? Chamber.TREASURE : roll < 7 ? Chamber.FOES : roll < 9 ? Chamber.TRAP : Chamber.SPRING;
        }
        delve.room++;
        delve.chamber = chamber;
        delve.doors.clear();
        delve.hits.clear();
        delve.readyAt = delve.time(realm) + WALK;
        lord.did(Duty.DUNGEON, 1);
        if (chamber.hasFoes()) {
            fill(delve);
            return;
        }
        if (chamber == Chamber.TRAP) spring(delve);
        if (chamber == Chamber.SPRING) {
            heal(delve, SPRING);
            delve.cries = Math.min(MOST_CRIES, delve.cries + 1);
        }
        pay(lord, delve);
        doors(delve);
    }

    /** The monsters of a room have together a part of the strength that this dungeon needs. */
    private void fill(Delve delve) {
        boolean isBoss = delve.chamber == Chamber.BOSS;
        double strength = Den.need(delve.level) * delve.chamber.foes * (1 + .06 * (delve.room - 1));
        List<Kind> kinds = new ArrayList<>();
        if (isBoss) {
            kinds.add(delve.den.boss);
            for (int i = 0; i < 2; i++) kinds.add(delve.den.foes.get(i));
        } else {
            Kind kind = delve.den.foes.get(realm.deepLuck.nextInt(delve.den.foes.size()));
            Kind other = delve.den.foes.get(realm.deepLuck.nextInt(delve.den.foes.size()));
            // Large monsters come in small groups.
            int count = (int) Math.clamp(Math.round(strength / value(kind)), 2, delve.chamber == Chamber.HOARD ? 5 : 7);
            for (int i = 0; i < count; i++) kinds.add(i % 3 == 2 ? other : kind);
        }
        double all = kinds.stream().mapToDouble(Depths::value).sum();
        for (Kind kind : kinds) {
            // The guards of a boss are only a small part of the fight.
            double part = !isBoss ? value(kind) / all : kind == delve.den.boss ? .7 : .15;
            double factor = strength * part / value(kind);
            delve.foes.add(new Foe(delve.nextFoe(), kind, (int) Math.round(kind.hp * factor), kind.attack * factor, isBoss && kind == delve.den.boss, WALK + realm.deepLuck.nextInt(kind.pause)));
        }
    }

    private static double value(Kind kind) {
        return Math.sqrt(kind.hp * kind.attack * 10.0 / kind.pause);
    }

    /** One tick on the map, which is more than one in the dungeon if the player wants it. */
    void advance(Lord lord) {
        for (int i = Math.max(1, lord.pace); i > 0 && lord.delve != null; i--) {
            if (i > 1) lord.delve.ahead++;
            fight(lord);
        }
    }

    /** One tick of a fight. */
    private void fight(Lord lord) {
        Delve delve = lord.delve;
        int tick = delve.time(realm);
        delve.hits.removeIf(h -> tick - h.tick() > HIT_TICKS * Math.max(1, lord.pace));
        if (!delve.isFight() || tick < delve.readyAt) return;
        strike(lord, delve, tick < delve.cryUntil ? 2 : 1);
        strikeBack(delve);
        if (delve.people.isEmpty()) finish(lord, true);
        else if (!delve.isFight()) win(lord, delve);
    }

    private void strike(Lord lord, Delve delve, int speed) {
        for (Unit unit : List.copyOf(delve.people)) {
            unit.wait -= speed;
            if (unit.wait > 0 || delve.foes.isEmpty()) continue;
            unit.wait += unit.kind.pause;
            if (unit.kind == Kind.MONK) mend(delve, unit);
            else hit(lord, delve, unit);
        }
    }

    private void strikeBack(Delve delve) {
        for (Foe foe : List.copyOf(delve.foes)) {
            if (foe.hp <= 0 || --foe.wait > 0 || delve.people.isEmpty()) continue;
            foe.wait = foe.kind.pause;
            for (Unit unit : targets(delve, foe)) hurt(delve, foe, unit);
        }
    }

    private void win(Lord lord, Delve delve) {
        heal(delve, delve.has(Talent.HEALER) ? REST + HEALER : REST);
        delve.isWon = delve.chamber == Chamber.BOSS;
        pay(lord, delve);
        doors(delve);
    }

    /** An archer looks for the weakest monster, all others take the one in front of them. */
    private void hit(Lord lord, Delve delve, Unit unit) {
        Foe foe = unit.reach() > 0 ? delve.foes.stream().min(Comparator.comparingInt(f -> f.hp)).orElseThrow() : delve.foes.get(delve.people.indexOf(unit) % delve.foes.size());
        int damage = Math.max(1, (int) Math.round(realm.might.blow(lord, unit, foe.kind)));
        foe.hp -= damage;
        delve.hits.add(new Delve.Hit(delve.time(realm), unit.id, foe.id, damage));
        if (foe.hp > 0) return;
        delve.foes.remove(foe);
        lord.did(Duty.FIGHT, 1);
        for (Unit hero : delve.people) {
            if (hero.hero == null) continue;
            int hp = hero.hero.hp();
            if (hero.hero.learn(lord, foe.kind.lesson())) hero.hp += hero.hero.hp() - hp;
        }
    }

    private void mend(Delve delve, Unit monk) {
        Unit weak = delve.people.stream().min(Comparator.comparingDouble(u -> (double) u.hp / u.maxHp())).orElseThrow();
        int heal = Math.min(weak.maxHp() - weak.hp, 6 + 2 * delve.level);
        if (heal <= 0) return;
        weak.hp += heal;
        delve.hits.add(new Delve.Hit(delve.time(realm), monk.id, weak.id, -heal));
    }

    /** Who fights hand to hand stands in front of the archers. */
    private List<Unit> targets(Delve delve, Foe foe) {
        List<Unit> front = delve.people.stream().filter(u -> u.reach() == 0 && u.kind != Kind.MONK).toList();
        List<Unit> all = front.isEmpty() || foe.kind.reach > 0 && !foe.isBoss ? delve.people : front;
        int first = realm.deepLuck.nextInt(all.size());
        List<Unit> targets = new ArrayList<>();
        for (int i = 0; i < Math.min(all.size(), foe.isBoss ? BLOW : 1); i++) targets.add(all.get((first + i) % all.size()));
        return targets;
    }

    private void hurt(Delve delve, Foe foe, Unit unit) {
        double strength = foe.isBoss ? foe.attack / 2 : foe.attack;
        int damage = Math.max(1, (int) Math.round(strength / (1 + .05 * realm.might.armour(unit))));
        delve.hits.add(new Delve.Hit(delve.time(realm), foe.id, unit.id, damage));
        unit.hp -= damage;
        if (unit.hp > 0) return;
        fall(delve, unit);
    }

    private void fall(Delve delve, Unit unit) {
        unit.hp = 0;
        delve.people.remove(unit);
        if (unit.hero == null) delve.fallen++;
        else realm.tire(unit);
    }

    /** A trap hurts, but nobody dies. A hero with quick feet sees most of it. */
    private void spring(Delve delve) {
        for (Unit unit : delve.people) {
            double part = TRAP * (.6 + .8 * realm.deepLuck.nextDouble()) * (delve.has(Talent.SWIFT) ? .4 : 1);
            int damage = Math.min(unit.hp - 1, (int) Math.round(unit.maxHp() * part));
            unit.hp -= damage;
            delve.hits.add(new Delve.Hit(delve.readyAt, 0, unit.id, damage));
        }
    }

    private void heal(Delve delve, double part) {
        for (Unit unit : delve.people) {
            int heal = Math.min(unit.maxHp() - unit.hp, (int) Math.round(unit.maxHp() * part));
            if (heal <= 0) continue;
            unit.hp += heal;
            delve.hits.add(new Delve.Hit(Math.max(delve.readyAt, delve.time(realm)), 0, unit.id, -heal));
        }
    }

    /** The treasure of the room goes to the bags of the group. */
    private void pay(Lord lord, Delve delve) {
        double factor = delve.chamber.loot * (1 + AGE * delve.level) * (1 + ROOM * (delve.room - 1)) * (delve.has(Talent.GOLDHAND) ? 1.5 : 1) * (1 + lord.gain(Research.LOCKPICKS));
        delve.gold += GOLD * factor;
        delve.stuff += STUFF * factor;
        if (delve.chamber == Chamber.HOARD || delve.chamber == Chamber.TREASURE) {
            delve.gems += HOARD_GEMS + delve.level / 3;
            if (realm.deepLuck.nextInt(CHEST) == 0) delve.chests++;
        }
        if (delve.chamber == Chamber.BOSS) delve.gems += BOSS_GEMS + 2 * delve.level;
    }

    void cry(Delve delve) {
        delve.cries--;
        delve.cryUntil = delve.time(realm) + CRY_TICKS;
        heal(delve, CRY_HEAL);
    }

    // --- The way out

    /** The group climbs out. From a fight it brings only half of its treasure, and some do not come back. */
    void leave(Lord lord) {
        Delve delve = lord.delve;
        if (delve.isFight()) {
            for (Unit unit : List.copyOf(delve.people)) if (unit.hero == null && realm.deepLuck.nextInt(LOSS) == 0) fall(delve, unit);
            delve.gold /= 2;
            delve.stuff /= 2;
            delve.gems /= 2;
            delve.chests /= 2;
        }
        finish(lord, false);
    }

    private void finish(Lord lord, boolean isLost) {
        Delve delve = lord.delve;
        lord.delve = null;
        double x = delve.x + .5;
        double y = delve.y + .5;
        if (isLost) {
            realm.fortune.show(lord, delve.den.label, Price.FREE, 0, true, delve.fallen);
            lord.tell(Notice.Tone.ALARM, "Nobody comes back from the " + delve.den.label + ".", x, y);
            return;
        }
        realm.welcome(lord.id, realm.freeTile(delve.x, delve.y), delve.people);
        int[] parts = new int[Stuff.values().length];
        parts[Stuff.GOLD.ordinal()] += tens(delve.gold);
        parts[delve.den.stuff.ordinal()] += tens(delve.stuff);
        Price loot = new Price(parts[0], parts[1], parts[2], parts[3]);
        if (loot.sum() + delve.gems == 0) return;
        lord.refund(loot);
        lord.gems += delve.gems;
        realm.fortune.show(lord, delve.den.label, loot, delve.gems, false, delve.fallen);
        lord.tell(Notice.Tone.GOOD, "Your people come out of the " + delve.den.label + " with their treasure.", x, y);
        for (int i = 0; i < delve.chests; i++) realm.fortune.open(lord, false, x, y);
        if (!delve.isWon) return;
        Runes.dungeon(realm, lord, x, y);
        Spoils.dungeon(realm, lord);
        relic(lord, delve.den.relic, x, y);
        realm.treasure.piece(lord, x, y);
        realm.stable.perhaps(lord, EGG_CHANCE, true, x, y);
        realm.fortune.open(lord, true, x, y);
    }

    private void relic(Lord lord, Relic relic, double x, double y) {
        int level = lord.relics[relic.ordinal()];
        if (level == Relic.LEVELS) {
            lord.gems += Relic.GEMS;
            realm.fortune.show(lord, relic.label, Price.FREE, Relic.GEMS, false, 0);
            return;
        }
        lord.relics[relic.ordinal()]++;
        realm.fortune.relic(lord, relic);
        lord.tell(Notice.Tone.GOOD, "You find a relic: " + relic.label + ".", x, y);
    }

    private static int tens(double value) {
        return (int) Math.round(value / 10) * 10;
    }

    // --- Time

    /** New entrances take the place of the old ones. */
    void check() {
        if (realm.ticks() % CHECK_TICKS == 0 && count() < realm.size / TILES) open(next(), null);
    }
}
