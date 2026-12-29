package org.hsh.games.aoe.realm;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** Fights between units, and between units and buildings. */
final class Battle {
    /** Distance between the middle of two units that fight hand to hand. */
    private static final double ARM = 1.45;
    private static final int WATCH_TICKS = 5;
    private static final int CHASE_TICKS = 8;
    /** Animals and bandits stop a chase at this distance from their place. */
    private static final double LEASH = 11;
    /** The same for soldiers of a player who fight without an order. */
    private static final double GUARD_LEASH = 13;
    /** Soldiers who destroyed a building go on with the next one in this distance. */
    private static final double NEXT_SITE = 9;
    private static final int TOWER_PAUSE = 20;
    private static final int ALARM_TICKS = 150;
    private static final int TENT_GOLD = 150;
    private static final int HERO_GEMS = 5;
    /** A hero learns from everything that its town defeats in this distance. */
    private static final double LESSON_RANGE = 12;

    private final Realm realm;
    private List<Unit> people = List.of();
    private int peopleAt = -1;

    Battle(Realm realm) {
        this.realm = realm;
    }

    /** A unit without a task. A soldier looks for enemies, and an animal walks around. */
    void watch(Unit unit) {
        if ((realm.ticks() + unit.id) % WATCH_TICKS != 0) return;
        if (unit.kind.isAlert()) {
            Unit enemy = nearestEnemy(unit.owner, unit.x, unit.y, unit.kind.sight);
            if (enemy != null) {
                defend(unit, enemy.id);
                return;
            }
        }
        if (unit.owner != Realm.WILD) return;
        boolean isFar = Math.hypot(unit.x - unit.homeX, unit.y - unit.homeY) > 5;
        if (!isFar && realm.random.nextInt(24) != 0) return;
        unit.task = Task.MOVE;
        int x = (int) unit.homeX + (isFar ? 0 : realm.random.nextInt(7) - 3);
        int y = (int) unit.homeY + (isFar ? 0 : realm.random.nextInt(7) - 3);
        if (realm.isOpen(x, y)) realm.routeNear(unit, x, y);
        else unit.rest();
    }

    /** Nobody attacks a deer without an order. */
    private Unit nearestEnemy(int owner, double x, double y, double range) {
        return (owner == Realm.WILD ? people() : realm.units.values()).stream()
                .filter(u -> u.owner != owner && u.kind != Kind.DEER && Math.hypot(u.x - x, u.y - y) <= range)
                .filter(u -> owner == Realm.WILD || realm.isVisible(owner, u.x, u.y))
                .min(Comparator.comparingDouble(u -> Math.hypot(u.x - x, u.y - y))).orElse(null);
    }

    /** The people of all towns. A large map has many more animals and bandits, and these never fight each other. */
    private Collection<Unit> people() {
        if (peopleAt != realm.ticks()) {
            people = realm.units.values().stream().filter(u -> u.owner != Realm.WILD).toList();
            peopleAt = realm.ticks();
        }
        return people.stream().filter(u -> realm.units.containsKey(u.id)).toList();
    }

    /** A unit on the march looks for enemies. True if it found one. */
    boolean meets(Unit unit) {
        if ((realm.ticks() + unit.id) % WATCH_TICKS != 0 || !unit.kind.isAlert()) return false;
        Unit enemy = nearestEnemy(unit.owner, unit.x, unit.y, unit.kind.sight);
        if (enemy != null) attack(unit, enemy.id);
        return enemy != null;
    }

    /** Fights without an order of the player. A soldier remembers its place, so nobody can lead it away. */
    private void defend(Unit unit, int target) {
        if (unit.owner != Realm.WILD && unit.task == Task.IDLE) {
            unit.homeX = unit.x;
            unit.homeY = unit.y;
            unit.isGuard = true;
        }
        attack(unit, target);
    }

    void attack(Unit unit, int target) {
        unit.stand();
        unit.task = Task.FIGHT;
        unit.target = target;
        unit.wall = 0;
        unit.quarry = 0;
    }

    /** A unit on the march stands at a wall. True if it must fall first. */
    boolean breaks(Unit unit) {
        if (!unit.isMarching || !realm.sites.containsKey(unit.wall)) return false;
        attack(unit, unit.wall);
        return true;
    }

    void fight(Unit unit) {
        Unit enemy = realm.units.get(unit.target);
        Site site = realm.sites.get(unit.target);
        if (enemy == null && site == null && unit.quarry != 0) {
            // The wall is gone, so the way to the real target is open.
            attack(unit, unit.quarry);
            return;
        }
        if (enemy == null && site == null || isTooFar(unit)) {
            stop(unit);
            return;
        }
        double gap = enemy != null ? Math.hypot(enemy.x - unit.x, enemy.y - unit.y) : Realm.gap(unit, site.x, site.y, site.structure.size);
        double reach = Math.max(unit.reach(), enemy != null ? ARM : 1);
        // Villagers throw a spear at a deer, because it does not wait for them.
        if (enemy != null && enemy.kind == Kind.DEER) reach = Math.max(reach, 3);
        // Near enough, but on the place of a friend: go on, so a group makes a line and not a pile.
        if (gap > reach || unit.way != null && isOnFriend(unit)) {
            chase(unit, enemy, site);
            return;
        }
        unit.stand();
        if (unit.wait > 0) return;
        unit.wait = unit.kind.pause;
        Boss boss = Boss.of(unit.kind);
        double blast = boss == null ? 0 : boss.blast;
        if (reach >= 3 || blast > 0) realm.shots.add(new Realm.Shot(realm.ticks(), unit.x, unit.y, enemy != null ? enemy.x : site.centreX(), enemy != null ? enemy.y : site.centreY(), unit.kind));
        if (enemy == null) {
            hit(site, unit);
            return;
        }
        List<Unit> others = blast == 0 ? List.of() : realm.units.values().stream()
                .filter(u -> u != enemy && u.owner != unit.owner && Math.hypot(u.x - enemy.x, u.y - enemy.y) <= blast).toList();
        hit(enemy, realm.might.damage(unit, enemy), unit);
        for (Unit other : others) hit(other, realm.might.damage(unit, other), unit);
    }

    private boolean isOnFriend(Unit unit) {
        return realm.units.values().stream().anyMatch(u -> u != unit && u.owner == unit.owner && u.way == null && u.tileX() == unit.tileX() && u.tileY() == unit.tileY());
    }

    private boolean isTooFar(Unit unit) {
        return (unit.owner == Realm.WILD || unit.isGuard) && Math.hypot(unit.x - unit.homeX, unit.y - unit.homeY) > (unit.isGuard ? GUARD_LEASH : LEASH);
    }

    private void chase(Unit unit, Unit enemy, Site site) {
        if (unit.way == null || enemy != null && (realm.ticks() + unit.id) % CHASE_TICKS == 0) {
            int near = Math.max(1, (int) (unit.reach() * .6));
            boolean hasWay = enemy != null ? realm.route(unit, enemy.tileX(), enemy.tileY(), 1, near) : realm.route(unit, site.x, site.y, site.structure.size, near);
            if (!hasWay) {
                stop(unit);
                return;
            }
            if (unit.wall != 0 && unit.wall != unit.target) {
                int quarry = unit.quarry != 0 ? unit.quarry : unit.target;
                attack(unit, unit.wall);
                unit.quarry = quarry;
                return;
            }
            // Beside the enemy already, but not near enough: go to its tile.
            if (unit.way.length == 0 && enemy != null) realm.routeNear(unit, enemy.tileX(), enemy.tileY());
        }
        realm.walk(unit);
    }

    /** After a fight a villager works again, and a soldier looks for the next enemy. */
    private void stop(Unit unit) {
        if (unit.job != 0) {
            unit.stand();
            unit.task = Task.GATHER;
            unit.target = unit.job;
            return;
        }
        if (unit.isMarching) {
            unit.stand();
            unit.task = Task.MOVE;
            realm.routeNear(unit, (int) unit.marchX, (int) unit.marchY);
            return;
        }
        boolean goesBack = isTooFar(unit);
        if (unit.isGuard && !goesBack) {
            Unit next = nearestEnemy(unit.owner, unit.x, unit.y, unit.kind.sight);
            if (next != null) {
                attack(unit, next.id);
                return;
            }
            goesBack = true;
        }
        unit.rest();
        if (!goesBack) return;
        unit.task = Task.MOVE;
        realm.routeNear(unit, (int) unit.homeX, (int) unit.homeY);
    }

    private void hit(Unit enemy, int damage, Unit by) {
        hit(enemy, damage, by, by.owner, by.id);
    }

    /** @param by null for the arrow of a building. {@code from} is the number of the unit or the building */
    private void hit(Unit enemy, int damage, Unit by, int owner, int from) {
        enemy.hp -= damage;
        if (enemy.owner >= 0) alarm(enemy.owner, enemy.kind == Kind.VILLAGER ? "A villager is under attack." : "Your soldiers fight.", enemy.x, enemy.y);
        if (enemy.hp <= 0) {
            int gold = owner >= 0 ? enemy.kind.bounty() : 0;
            realm.remove(enemy, owner, gold);
            if (owner >= 0 && enemy.kind != Kind.DEER) {
                realm.lords.get(owner).did(Duty.FIGHT, 1);
                realm.lords.get(owner).stock[Stuff.GOLD.ordinal()] += gold;
            }
            if (owner >= 0 && Boss.of(enemy.kind) != null) defeat(Boss.of(enemy.kind), owner, enemy);
            teach(by, enemy.kind.lesson(), enemy.x, enemy.y);
            if (enemy.hero != null) loseHero(enemy, by);
            if (enemy.kind == Kind.DEER) butcher(enemy);
            return;
        }
        if (enemy.kind == Kind.DEER) {
            flee(enemy, by);
            return;
        }
        // Who gets a hit hits back, but an order of the player to move is stronger.
        boolean isFree = enemy.task == Task.IDLE || enemy.task == Task.GATHER || enemy.task == Task.CARRY || enemy.task == Task.BUILD;
        // An enemy from the wild also goes to a tower that shoots at it, but a person is more important.
        boolean isAtWall = enemy.owner == Realm.WILD && enemy.task == Task.FIGHT && realm.sites.containsKey(enemy.target);
        boolean hitsBack = by != null ? isFree || isAtWall : isFree && enemy.owner == Realm.WILD;
        if (hitsBack && enemy.kind.attack > 0) defend(enemy, from);
    }

    private void defeat(Boss boss, int owner, Unit unit) {
        Lord winner = realm.lords.get(owner);
        winner.refund(boss.loot);
        winner.gems += boss.gems;
        realm.fortune.show(winner, "You defeat " + boss.kind.label, boss.loot, boss.gems);
        realm.fortune.open(winner, boss.isRoyal, unit.x, unit.y);
        for (Lord lord : realm.lords) if (lord != winner) lord.tell(Notice.Tone.NEWS, winner.name() + " defeats " + boss.kind.label + ".", -1, -1);
    }

    private void flee(Unit deer, Unit from) {
        if (from == null) return;
        double length = Math.max(.1, Math.hypot(deer.x - from.x, deer.y - from.y));
        int x = (int) (deer.x + (deer.x - from.x) / length * 3);
        int y = (int) (deer.y + (deer.y - from.y) / length * 3);
        if (!realm.isOpen(x, y)) return;
        deer.task = Task.MOVE;
        realm.routeNear(deer, x, y);
    }

    /** The deer becomes meat, and its hunters start to gather it. */
    private void butcher(Unit deer) {
        Node meat = realm.growNear(Growth.MEAT, deer.x, deer.y);
        if (meat == null) return;
        for (Unit unit : realm.units.values()) {
            if (unit.kind != Kind.VILLAGER || unit.task != Task.FIGHT || unit.target != deer.id) continue;
            unit.stand();
            unit.task = Task.GATHER;
            unit.target = unit.job = meat.id;
            unit.jobGrowth = Growth.MEAT;
            unit.jobX = meat.x;
            unit.jobY = meat.y;
        }
    }

    private void hit(Site site, Unit by) {
        site.hp -= realm.might.damage(by, site);
        if (site.owner >= 0) alarm(site.owner, site.structure.label(realm.lords.get(site.owner).age) + " under attack.", site.centreX(), site.centreY());
        if (site.hp > 0) return;
        realm.remove(site);
        nextSite(site);
        teach(by, site.structure == Structure.TENT ? 40 : site.structure.price.sum() / 5, site.centreX(), site.centreY());
        if (site.structure != Structure.TENT || by.owner == Realm.WILD) return;
        realm.lords.get(by.owner).tents++;
        realm.lords.get(by.owner).stock[Stuff.GOLD.ordinal()] += TENT_GOLD;
        realm.lords.get(by.owner).tell(Notice.Tone.GOOD, "You take " + TENT_GOLD + " gold from the tent.", site.centreX(), site.centreY());
    }

    /** Each hero near a victory of its town learns from it. */
    private void teach(Unit by, int lesson, double x, double y) {
        if (by == null || by.owner == Realm.WILD || lesson == 0) return;
        Lord lord = realm.lords.get(by.owner);
        for (Hero hero : lord.heroes) {
            Unit unit = realm.units.get(hero.unit);
            if (unit == null || Math.hypot(unit.x - x, unit.y - y) > LESSON_RANGE) continue;
            int before = hero.hp();
            if (!hero.learn(lesson)) continue;
            unit.hp += hero.hp() - before;
            lord.tell(Notice.Tone.GOOD, hero.champion.label + " is now level " + hero.level + ".", unit.x, unit.y);
        }
    }

    private void loseHero(Unit unit, Unit by) {
        String name = unit.hero.champion.label;
        realm.lords.get(unit.owner).tell(Notice.Tone.ALARM, name + " has fallen and rests in the hall.", unit.x, unit.y);
        if (by == null || by.owner == Realm.WILD) return;
        realm.lords.get(by.owner).gems += HERO_GEMS;
        realm.lords.get(by.owner).tell(Notice.Tone.GOOD, "You defeat " + name + " and take " + HERO_GEMS + " gems.", unit.x, unit.y);
    }

    /** The soldiers at a building that fell attack the next one of the same owner. */
    private void nextSite(Site fallen) {
        if (fallen.structure.isBarrier()) return;
        Site next = realm.sites.values().stream().filter(s -> s.owner == fallen.owner && !s.structure.isBarrier())
                .filter(s -> Math.hypot(s.centreX() - fallen.centreX(), s.centreY() - fallen.centreY()) < NEXT_SITE)
                .min(Comparator.comparingDouble(s -> Math.hypot(s.centreX() - fallen.centreX(), s.centreY() - fallen.centreY()))).orElse(null);
        if (next == null) return;
        for (Unit unit : realm.units.values()) if (unit.task == Task.FIGHT && unit.target == fallen.id) attack(unit, next.id);
    }

    private void alarm(int player, String text, double x, double y) {
        Lord lord = realm.lords.get(player);
        if (realm.ticks() - lord.lastAlarm < ALARM_TICKS) return;
        lord.lastAlarm = realm.ticks();
        lord.tell(Notice.Tone.ALARM, text, x, y);
    }

    /** A tower or a town center shoots at the nearest enemy. */
    void guard(Site site) {
        if (site.wait > 0) {
            site.wait--;
            return;
        }
        Unit enemy = nearestEnemy(site.owner, site.centreX(), site.centreY(), site.structure.range());
        if (enemy == null) {
            site.wait = WATCH_TICKS;
            return;
        }
        site.wait = TOWER_PAUSE / Math.max(1, site.guards.size());
        realm.shots.add(new Realm.Shot(realm.ticks(), site.centreX(), site.centreY(), enemy.x, enemy.y, null));
        hit(enemy, realm.might.damage(site, enemy), null, site.owner, site.id);
    }
}
