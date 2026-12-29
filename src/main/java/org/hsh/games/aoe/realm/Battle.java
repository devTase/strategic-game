package org.hsh.games.aoe.realm;

import java.util.Comparator;

/** Fights between units, and between units and buildings. */
final class Battle {
    /** Distance between the middle of two units that fight hand to hand. */
    private static final double ARM = 1.45;
    private static final int WATCH_TICKS = 5;
    private static final int CHASE_TICKS = 8;
    /** Animals and bandits stop a chase at this distance from their place. */
    private static final double LEASH = 11;
    private static final double TOWER_RANGE = 8;
    private static final int TOWER_PAUSE = 20;
    private static final int ALARM_TICKS = 150;
    private static final int TENT_GOLD = 150;

    private final Realm realm;

    Battle(Realm realm) {
        this.realm = realm;
    }

    /** A unit without a task. A soldier looks for enemies, and an animal walks around. */
    void watch(Unit unit) {
        if ((realm.ticks() + unit.id) % WATCH_TICKS != 0) return;
        if (unit.kind.isSoldier()) {
            Unit enemy = nearestEnemy(unit.owner, unit.x, unit.y, unit.kind.sight);
            if (enemy != null) {
                attack(unit, enemy.id);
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
        return realm.units.values().stream()
                .filter(u -> u.owner != owner && u.kind != Kind.DEER && Math.hypot(u.x - x, u.y - y) <= range)
                .filter(u -> owner == Realm.WILD || realm.isVisible(owner, u.x, u.y))
                .min(Comparator.comparingDouble(u -> Math.hypot(u.x - x, u.y - y))).orElse(null);
    }

    void attack(Unit unit, int target) {
        unit.stand();
        unit.task = Task.FIGHT;
        unit.target = target;
    }

    void fight(Unit unit) {
        Unit enemy = realm.units.get(unit.target);
        Site site = realm.sites.get(unit.target);
        if (enemy == null && site == null || isTooFar(unit)) {
            stop(unit);
            return;
        }
        double gap = enemy != null ? Math.hypot(enemy.x - unit.x, enemy.y - unit.y) : Realm.gap(unit, site.x, site.y, site.structure.size);
        double reach = Math.max(unit.kind.reach, enemy != null ? ARM : 1);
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
        if (reach >= 3) realm.shots.add(new Realm.Shot(realm.ticks(), unit.x, unit.y, enemy != null ? enemy.x : site.centreX(), enemy != null ? enemy.y : site.centreY()));
        if (enemy != null) hit(enemy, Math.max(1, unit.kind.attack + unit.kind.bonusAgainst(enemy.kind) - enemy.kind.armour), unit);
        else hit(site, unit);
    }

    private boolean isOnFriend(Unit unit) {
        return realm.units.values().stream().anyMatch(u -> u != unit && u.owner == unit.owner && u.way == null && u.tileX() == unit.tileX() && u.tileY() == unit.tileY());
    }

    private boolean isTooFar(Unit unit) {
        return unit.owner == Realm.WILD && Math.hypot(unit.x - unit.homeX, unit.y - unit.homeY) > LEASH;
    }

    private void chase(Unit unit, Unit enemy, Site site) {
        if (unit.way == null || enemy != null && (realm.ticks() + unit.id) % CHASE_TICKS == 0) {
            int near = Math.max(1, (int) (unit.kind.reach * .6));
            boolean hasWay = enemy != null ? realm.route(unit, enemy.tileX(), enemy.tileY(), 1, near) : realm.route(unit, site.x, site.y, site.structure.size, near);
            if (!hasWay) {
                stop(unit);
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
        boolean isTooFar = isTooFar(unit);
        unit.rest();
        if (!isTooFar) return;
        unit.task = Task.MOVE;
        realm.routeNear(unit, (int) unit.homeX, (int) unit.homeY);
    }

    private void hit(Unit enemy, int damage, Unit by) {
        enemy.hp -= damage;
        if (enemy.owner >= 0) alarm(enemy.owner, enemy.kind == Kind.VILLAGER ? "A villager is under attack." : "Your soldiers fight.", enemy.x, enemy.y);
        if (enemy.hp <= 0) {
            realm.remove(enemy);
            if (enemy.kind == Kind.DEER) butcher(enemy);
            return;
        }
        if (enemy.kind == Kind.DEER) {
            flee(enemy, by);
            return;
        }
        // Who gets a hit hits back, but an order of the player to move is stronger.
        boolean isFree = enemy.task == Task.IDLE || enemy.task == Task.GATHER || enemy.task == Task.CARRY || enemy.task == Task.BUILD;
        if (by != null && isFree && enemy.kind.attack > 0) attack(enemy, by.id);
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
        // Arrows are bad against walls, but a tent is only cloth.
        site.hp -= by.kind.reach > 0 && site.structure != Structure.TENT ? 1 : by.kind.attack;
        if (site.owner >= 0) alarm(site.owner, site.structure.label + " under attack.", site.centreX(), site.centreY());
        if (site.hp > 0) return;
        realm.remove(site);
        if (site.structure != Structure.TENT) return;
        realm.lords.get(by.owner).stock[Stuff.GOLD.ordinal()] += TENT_GOLD;
        realm.lords.get(by.owner).tell(Notice.Tone.GOOD, "You take " + TENT_GOLD + " gold from the tent.", site.centreX(), site.centreY());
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
        Unit enemy = nearestEnemy(site.owner, site.centreX(), site.centreY(), TOWER_RANGE);
        if (enemy == null) {
            site.wait = WATCH_TICKS;
            return;
        }
        site.wait = TOWER_PAUSE;
        realm.shots.add(new Realm.Shot(realm.ticks(), site.centreX(), site.centreY(), enemy.x, enemy.y));
        hit(enemy, Math.max(1, site.structure.arrows() - enemy.kind.armour), null);
    }
}
