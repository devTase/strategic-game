package org.hsh.games.aoe.realm;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Fights between units, and between units and buildings. */
final class Battle {
    /** Distance between the middle of two units that fight hand to hand. */
    private static final double ARM = 1.45;
    private static final int WATCH_TICKS = 5;
    private static final int CHASE_TICKS = 8;
    private static final int LOST_TICKS = 60;
    /** Animals and bandits stop a chase at this distance from their place. */
    private static final double LEASH = 11;
    /** The same for soldiers of a player who fight without an order. */
    private static final double GUARD_LEASH = 13;
    /** Soldiers who destroyed a building go on with the next one in this distance. */
    private static final double NEXT_SITE = 9;
    private static final int ALARM_TICKS = 150;
    private static final int TENT_GOLD = 150;
    private static final int HERO_GEMS = 5;
    /** A hero learns from everything that its town defeats in this distance. */
    private static final double LESSON_RANGE = 12;
    private static final double ESCORT_GAP = 3;
    private static final int ESCORT_TICKS = 12;
    /** Trust that a town loses for each unit and for each building that the other one destroys. */
    private static final double UNIT_ANGER = .8;
    private static final double SITE_ANGER = 2;
    /** Trust between two friends who defeat a boss together. */
    private static final double TOGETHER = 12;
    /** The damage to a boss that a town needs for a part of the loot, and for the royal chest of a titan. */
    static final double LEAST_PART = .05;
    private static final double ROYAL_PART = .2;
    /** The chance in percent that a boss has an egg or a piece of a map. Titans always have both. */
    private static final int EGG_CHANCE = 50;
    private static final int PIECE_CHANCE = 60;
    /** The spikes hurt who stands on them each half second, and break a little each time. */
    private static final int SPIKES_TICKS = 5;
    private static final int SPIKES_DAMAGE = 5;
    private static final int SPIKES_WEAR = 3;

    private final Realm realm;

    Battle(Realm realm) {
        this.realm = realm;
    }

    /** A unit without a task. A soldier looks for enemies, and an animal walks around. */
    void watch(Unit unit) {
        if ((realm.ticks() + unit.id) % WATCH_TICKS != 0) return;
        if (unit.kind.isAlert()) {
            Unit enemy = nearestEnemy(unit);
            if (enemy != null) {
                defend(unit, enemy.id);
                return;
            }
        }
        if (unit.owner != Realm.WILD || unit.horde > 0) return;
        boolean isFar = Math.hypot(unit.x - unit.homeX, unit.y - unit.homeY) > (unit.kind.isStory() ? 1 : 5);
        if (!isFar && (unit.kind.isStory() || realm.random.nextInt(24) != 0)) return;
        unit.task = Task.MOVE;
        int x = (int) unit.homeX + (isFar ? 0 : realm.random.nextInt(7) - 3);
        int y = (int) unit.homeY + (isFar ? 0 : realm.random.nextInt(7) - 3);
        if (unit.kind.isShip() ? realm.isWater(x, y) : realm.isOpen(x, y, unit.owner)) realm.routeNear(unit, x, y);
        else unit.rest();
    }

    /** Who stands on land shoots at a ship that is near enough, but does not run along the coast. The same is true for ships. */
    private Unit nearestEnemy(Unit unit) {
        return nearestEnemy(unit.owner, unit.x, unit.y, unit.kind.sight, u -> !Foes.areApart(unit.owner, unit.kind, u) && !isLost(unit, u) && (u.kind.isShip() == unit.kind.isShip() || Math.hypot(u.x - unit.x, u.y - unit.y) <= Math.max(ARM, unit.reach())));
    }

    /** True if the unit found no way to an enemy some moments ago, and this one is not beside it. */
    boolean isLost(Unit unit, Unit enemy) {
        return unit.lostUntil > realm.ticks() && Math.hypot(enemy.x - unit.x, enemy.y - unit.y) > Math.max(2, unit.reach());
    }

    /** Nobody attacks a deer without an order. */
    private Unit nearestEnemy(int owner, double x, double y, double range, Predicate<Unit> canHit) {
        return realm.census.near(x, y, range).stream()
                .filter(u -> u.kind != Kind.DEER && u.kind != Kind.LURKER && realm.isEnemy(owner, u.owner) && canHit.test(u))
                .filter(u -> !realm.isWarded(owner, u.x, u.y) && (owner == Realm.WILD || realm.isVisible(owner, u.x, u.y)))
                .min(Comparator.comparingDouble(u -> Math.hypot(u.x - x, u.y - y))).orElse(null);
    }

    /** A unit on the march looks for enemies. True if it found one. */
    boolean meets(Unit unit) {
        if ((realm.ticks() + unit.id) % WATCH_TICKS != 0 || !unit.kind.isAlert()) return false;
        Unit enemy = nearestEnemy(unit);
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
        if (enemy == null && site == null || isTooFar(unit) || !realm.isEnemy(unit.owner, enemy != null ? enemy.owner : site.owner) || isWarded(unit.owner, enemy, site)) {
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
        double blast = boss != null ? boss.blast : unit.kind == Kind.DRAKE ? Stable.FIRE : 0;
        if (reach >= 3 || blast > 0) realm.shots.add(new Realm.Shot(realm.ticks(), unit.x, unit.y, enemy != null ? enemy.x : site.centreX(), enemy != null ? enemy.y : site.centreY(), unit.kind));
        if (enemy == null) {
            hit(site, unit);
            return;
        }
        List<Unit> others = blast == 0 ? List.of() : realm.census.near(enemy.x, enemy.y, blast).stream().filter(u -> u != enemy && realm.isEnemy(unit.owner, u.owner)).toList();
        hit(enemy, realm.might.damage(unit, enemy), unit);
        for (Unit other : others) hit(other, realm.might.damage(unit, other), unit);
    }

    /** Nobody can hurt this target now. */
    private boolean isWarded(int owner, Unit enemy, Site site) {
        return enemy != null ? realm.isWarded(owner, enemy.x, enemy.y) : site.structure.isEternal() || realm.isWarded(owner, site.centreX(), site.centreY());
    }

    private boolean isOnFriend(Unit unit) {
        return realm.census.units(unit.owner).stream().anyMatch(u -> u != unit && u.owner == unit.owner && u.kind.isStory() == unit.kind.isStory() && u.way == null && u.tileX() == unit.tileX() && u.tileY() == unit.tileY());
    }

    private boolean isTooFar(Unit unit) {
        return (unit.owner == Realm.WILD && unit.horde == 0 || unit.isGuard) && Math.hypot(unit.x - unit.homeX, unit.y - unit.homeY) > (unit.isGuard ? GUARD_LEASH : LEASH);
    }

    private void chase(Unit unit, Unit enemy, Site site) {
        if (unit.way == null || enemy != null && (realm.ticks() + unit.id) % CHASE_TICKS == 0) {
            int near = Realm.near(unit);
            boolean hasWay = !realm.canReach(unit, enemy, site) ? false : enemy != null ? realm.route(unit, enemy.tileX(), enemy.tileY(), 1, near) : realm.route(unit, site.x, site.y, site.structure.size, near);
            if (!hasWay) {
                unit.lostUntil = realm.ticks() + LOST_TICKS;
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

    /** Stays near somebody and fights every enemy that comes. */
    void escort(Unit unit) {
        Unit charge = realm.units.get(unit.charge);
        if (charge == null) {
            unit.rest();
            return;
        }
        if ((realm.ticks() + unit.id) % WATCH_TICKS == 0 && unit.kind.isAlert()) {
            Unit enemy = nearestEnemy(unit);
            if (enemy != null) {
                unit.homeX = charge.x;
                unit.homeY = charge.y;
                unit.isGuard = true;
                attack(unit, enemy.id);
                return;
            }
        }
        double gap = Math.hypot(charge.x - unit.x, charge.y - unit.y);
        if (gap > ESCORT_GAP && (unit.way == null || (realm.ticks() + unit.id) % ESCORT_TICKS == 0)) realm.routeNear(unit, charge.tileX(), charge.tileY());
        if (gap <= ESCORT_GAP / 2) unit.stand();
        if (unit.way != null) realm.walk(unit);
    }

    /** After a fight a villager works again, and a soldier looks for the next enemy. */
    private void stop(Unit unit) {
        if (unit.charge != 0) {
            unit.stand();
            unit.isGuard = false;
            unit.task = Task.ESCORT;
            unit.target = unit.charge;
            return;
        }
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
            Unit next = nearestEnemy(unit);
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
        realm.stable.knacks.bite(by, enemy);
        hit(enemy, damage, by, by.owner, by.id);
    }

    /** @param by null for the arrow of a building. {@code from} is the number of the unit or the building */
    void hit(Unit enemy, int force, Unit by, int owner, int from) {
        if (enemy.kind == Kind.LURKER || Foes.areApart(owner, by == null ? null : by.kind, enemy) || realm.isWarded(owner, enemy.x, enemy.y)) return;
        int damage = realm.stable.knacks.guard(enemy, enemy.kind.isSoldier() && realm.powers.has(Power.WALL, enemy) ? Math.max(1, (int) (force * Powers.WALL_PART)) : force);
        if (owner >= 0 && Boss.of(enemy.kind) != null) enemy.harm(owner, Math.min(damage, enemy.hp));
        enemy.hp -= damage;
        if (enemy.kind.isStory()) realm.plots.foes.suffer(enemy);
        if (enemy.owner >= 0) alarm(enemy.owner, words(enemy.kind), enemy.x, enemy.y);
        if (enemy.hp <= 0 && !realm.stable.knacks.rises(enemy)) {
            int gold = owner >= 0 ? (int) Math.round(enemy.kind.bounty() * (1 + realm.lords.get(owner).gain(Research.WAR_CHEST))) + (enemy.kind.isTrader() && enemy.load == Stuff.GOLD ? enemy.amount : 0) : 0;
            if (enemy.kind.isTrader()) realm.caravans.lose(enemy, owner);
            realm.envoys.hurt(enemy.owner, owner, UNIT_ANGER);
            realm.remove(enemy, owner, gold);
            if (owner >= 0 && enemy.kind != Kind.DEER) {
                realm.lords.get(owner).did(Duty.FIGHT, 1);
                realm.lords.get(owner).stock[Stuff.GOLD.ordinal()] += gold;
            }
            if (owner >= 0 && Boss.of(enemy.kind) != null) defeat(Boss.of(enemy.kind), enemy);
            teach(by, enemy.kind.lesson(), enemy.x, enemy.y);
            lose(enemy, by);
            Spoils.fall(realm, owner, enemy);
            Fairs.hunt(realm, owner, enemy);
            if (enemy.kind == Kind.DEER) butcher(enemy);
            return;
        }
        if (enemy.kind == Kind.DEER) {
            flee(enemy, by);
            return;
        }
        // The horde goes on to its target, whatever the towers do.
        if (by == null && enemy.horde > 0) return;
        // Who gets a hit hits back, but an order of the player to move is stronger.
        boolean isFree = enemy.task == Task.IDLE || enemy.task == Task.GATHER || enemy.task == Task.CARRY || enemy.task == Task.BUILD;
        // An enemy from the wild also goes to a tower that shoots at it, but a person is more important.
        boolean isAtWall = enemy.owner == Realm.WILD && enemy.task == Task.FIGHT && realm.sites.containsKey(enemy.target);
        boolean hitsBack = by != null ? isFree || isAtWall : isFree && enemy.owner == Realm.WILD;
        if (hitsBack && enemy.kind.attack > 0 && (by == null || !realm.isWarded(enemy.owner, by.x, by.y))) defend(enemy, from);
    }

    private static String words(Kind kind) {
        return switch (kind) {
            case VILLAGER -> "A villager is under attack.";
            case CART -> "A trade cart is under attack.";
            case FISHING_BOAT -> "A fishing boat is under attack.";
            case MERCHANT_SHIP -> "A merchant ship is under attack.";
            default -> "Your soldiers fight.";
        };
    }

    /** Each town gets the part of the loot that is its part of the damage. */
    private void defeat(Boss boss, Unit unit) {
        if (unit.kind.isStory()) {
            realm.plots.win(unit);
            return;
        }
        List<Lord> winners = realm.lords.stream().filter(l -> !l.isFallen && unit.part(l.id) >= LEAST_PART).toList();
        Lord best = realm.lords.stream().max(Comparator.comparingDouble(l -> unit.part(l.id))).orElseThrow();
        for (Lord lord : realm.lords) {
            List<String> others = winners.stream().filter(l -> l != lord).map(Lord::name).toList();
            if (!winners.contains(lord)) {
                lord.tell(Notice.Tone.NEWS, String.join(" and ", others) + (others.size() == 1 ? " defeats " : " defeat ") + boss.kind.label + ".", -1, -1);
                continue;
            }
            double part = unit.part(lord.id);
            Price loot = boss.loot.part(part);
            int gems = (int) Math.ceil(boss.gems * part);
            lord.refund(loot);
            lord.gems += gems;
            if (boss.isTitan()) Runes.titan(realm, lord, unit);
            if (lord == best) realm.stable.perhaps(lord, boss.isTitan() ? 100 : EGG_CHANCE, boss.isRoyal, unit.x, unit.y);
            realm.treasure.perhaps(lord, boss.isTitan() ? 100 : PIECE_CHANCE, unit.x, unit.y);
            realm.fortune.show(lord, (others.isEmpty() ? "You" : "You and " + String.join(" and ", others)) + " defeat " + boss.kind.label, loot, gems);
            if (boss.isTitan() || lord == best) realm.fortune.open(lord, boss.isTitan() ? part >= ROYAL_PART : boss.isRoyal, unit.x, unit.y);
            for (Lord other : winners) if (other != lord && !realm.isEnemy(lord.id, other.id)) realm.bond(lord.id, other.id).trust(lord.id, TOGETHER);
        }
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
        hit(site, by, realm.might.damage(by, site));
    }

    void hit(Site site, Unit by, int damage) {
        if (isWarded(by.owner, null, site)) return;
        if (site.owner > Realm.PLAYER) realm.wards.breakBy(by.owner);
        site.hp -= damage;
        if (site.owner >= 0) alarm(site.owner, site.structure.label(realm.lords.get(site.owner).age) + " under attack.", site.centreX(), site.centreY());
        if (site.hp > 0) return;
        realm.remove(site);
        realm.envoys.hurt(site.owner, by.owner, SITE_ANGER);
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
            if (!hero.learn(lord, realm.stable.knacks.lesson(lord, hero, lesson))) continue;
            unit.hp += hero.hp() - before;
            lord.tell(Notice.Tone.GOOD, hero.champion.label + " is now level " + hero.level + ".", unit.x, unit.y);
        }
        for (Pet pet : lord.pets) {
            Unit unit = realm.units.get(pet.unit);
            if (unit != null && Math.hypot(unit.x - x, unit.y - y) <= LESSON_RANGE) realm.stable.knacks.won(lord, pet, lesson);
        }
    }

    private void lose(Unit unit, Unit by) {
        if (unit.hero != null) loseHero(unit, by);
        else Infirmary.receive(realm, unit);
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
        if (fallen.structure.isBarrier() || fallen.structure == Structure.SPIKES) return;
        Site next = realm.census.sites(fallen.owner).stream().filter(s -> s.owner == fallen.owner && !s.structure.isBarrier() && s.structure != Structure.SPIKES)
                .filter(s -> Math.hypot(s.centreX() - fallen.centreX(), s.centreY() - fallen.centreY()) < NEXT_SITE)
                .min(Comparator.comparingDouble(s -> Math.hypot(s.centreX() - fallen.centreX(), s.centreY() - fallen.centreY()))).orElse(null);
        if (next == null) return;
        for (Unit unit : realm.units.values()) if (unit.task == Task.FIGHT && unit.target == fallen.id && realm.canReach(unit, null, next)) attack(unit, next.id);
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
        Unit enemy = nearestEnemy(site.owner, site.centreX(), site.centreY(), site.structure.range(), u -> !Foes.areApart(site.owner, null, u));
        if (enemy == null) {
            site.wait = WATCH_TICKS;
            return;
        }
        site.wait = site.structure.pause() / Math.max(1, site.guards.size());
        realm.shots.add(new Realm.Shot(realm.ticks(), site.centreX(), site.centreY(), enemy.x, enemy.y, null, site.structure));
        double blast = site.structure.blast();
        List<Unit> others = blast == 0 ? List.of() : realm.census.near(enemy.x, enemy.y, blast).stream()
                .filter(u -> u != enemy && u.kind != Kind.DEER && realm.isEnemy(site.owner, u.owner)).toList();
        hit(enemy, realm.might.damage(site, enemy), null, site.owner, site.id);
        for (Unit other : others) hit(other, realm.might.damage(site, other), null, site.owner, site.id);
    }

    /** Null if nobody hurts this unit from below its feet. */
    Site spikes(Unit unit) {
        if (unit.kind.isShip()) return null;
        Site site = realm.siteAt(unit.tileX(), unit.tileY());
        return site != null && site.structure == Structure.SPIKES && site.isReady && realm.isEnemy(site.owner, unit.owner) ? site : null;
    }

    /** Who stands on the spikes of an enemy. */
    void sting() {
        if (realm.ticks() % SPIKES_TICKS != 0) return;
        for (Unit unit : List.copyOf(realm.units.values())) {
            Site site = spikes(unit);
            if (site == null || unit.kind == Kind.DEER) continue;
            hit(unit, SPIKES_DAMAGE + realm.lords.get(site.owner).age.ordinal(), null, site.owner, site.id);
            site.hp -= SPIKES_WEAR;
            if (site.hp <= 0) realm.remove(site);
        }
    }
}
