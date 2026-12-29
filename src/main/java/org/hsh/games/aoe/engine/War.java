package org.hsh.games.aoe.engine;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Raids on players and attacks on districts. */
final class War {
    private War() {
    }

    static boolean isRival(World world, Faction f, int targetId) {
        return targetId >= 0 && targetId < world.factions.size() && targetId != f.id();
    }

    static boolean isShielded(World world, Faction target) {
        return target.shieldUntil > world.tick();
    }

    static Result raidPlayer(World world, Faction f, Command.RaidPlayer c) {
        String problem = raidProblem(world, f, c.targetId());
        if (problem != null) return Result.no(problem);
        Faction target = world.faction(c.targetId());
        Result refused = checkArmy(f, c.army());
        if (refused != null) return refused;
        send(world, f, target.id(), -1, c.army(), 0);
        warn(world, f, target);
        return Result.ok("Your army moves against " + target.name() + ".");
    }

    private static String raidProblem(World world, Faction f, int targetId) {
        if (!isRival(world, f, targetId)) return "Choose a rival.";
        Faction target = world.faction(targetId);
        if (world.havePeace(f.id(), target.id())) return "You have peace with " + target.name() + ".";
        return isShielded(world, target) ? target.name() + " is under protection for " + (target.shieldUntil - world.tick()) + " ticks." : null;
    }

    private static void warn(World world, Faction f, Faction target) {
        // An attacker gives up its own protection.
        f.shieldUntil = Math.min(f.shieldUntil, world.tick());
        world.tell(target.id(), LogEntry.Kind.WAR, "Radar: an army of " + f.name() + " comes for you!");
    }

    private static String districtProblem(World world, Faction f, int id) {
        if (id < 0 || id >= world.districts.size()) return "Unknown district.";
        District district = world.districts.get(id);
        if (district.owner == f.id()) return "You control " + district.name() + " already.";
        if (district.owner == District.NEUTRAL) return null;
        if (world.havePeace(f.id(), district.owner)) return "You have peace with " + world.faction(district.owner).name() + ".";
        return world.tick() < world.mode.peace ? "The city is at peace until tick " + world.mode.peace + "." : null;
    }

    private static void warn(World world, Faction f, District district) {
        if (district.owner != District.NEUTRAL) {
            world.tell(district.owner, LogEntry.Kind.WAR, "Radar: an army of " + f.name() + " moves to " + district.name() + "!");
        }
    }

    static Result seizeDistrict(World world, Faction f, Command.SeizeDistrict c) {
        String problem = districtProblem(world, f, c.districtId());
        if (problem != null) return Result.no(problem);
        District district = world.districts.get(c.districtId());
        Result refused = checkArmy(f, c.army());
        if (refused != null) return refused;
        send(world, f, -1, district.id(), c.army(), 0);
        warn(world, f, district);
        return Result.ok("Your army moves to " + district.name() + ".");
    }

    static Result fortify(World world, Faction f, Command.Fortify c) {
        if (c.districtId() < 0 || c.districtId() >= world.districts.size()) return Result.no("Unknown district.");
        District district = world.districts.get(c.districtId());
        if (district.owner != f.id()) return Result.no("You do not control " + district.name() + ".");
        if (district.fort >= Rules.MAX_FORT) return Result.no(district.name() + " has all its walls.");
        Cost cost = Rules.fortCost(f, district);
        if (!f.canPay(cost)) return Result.no("Missing " + f.missing(cost) + ".");
        f.pay(cost);
        district.fort++;
        return Result.ok("Walls of " + district.name() + ": " + district.fort + "/" + Rules.MAX_FORT + ".");
    }

    /** All armies that come for a player lose a part of their units. */
    static void emp(World world, Faction f) {
        for (Raid raid : world.raids) {
            if (raid.returning || !isAgainst(world, raid, f.id())) continue;
            raid.survivors = afterLosses(raid.survivors, 0.30, world.random);
            world.tell(raid.attacker(), LogEntry.Kind.BAD, "An EMP of " + f.name() + " hits your army.");
        }
        if (world.corporation.attacks(f.id())) world.corporation.weaken(0.70);
    }

    static boolean isAgainst(World world, Raid raid, int factionId) {
        // A second army can be on its way to a district that its owner has now.
        if (raid.attacker() == factionId) return false;
        return raid.targetFaction() == factionId
                || raid.targetDistrict() >= 0 && world.districts.get(raid.targetDistrict()).owner == factionId;
    }

    static Result placeBounty(World world, Faction f, Command.PlaceBounty c) {
        if (!isRival(world, f, c.targetId())) return Result.no("Choose a rival.");
        Faction target = world.faction(c.targetId());
        if (world.areAllies(f.id(), target.id())) return Result.no("Not against a member of your cell.");
        Cost price = Cost.of(ResourceType.ENERGY, Rules.bountyStep(f));
        if (!f.canPay(price)) return Result.no("Missing " + f.missing(price) + ".");
        f.pay(price);
        target.bounty += price.get(ResourceType.ENERGY);
        world.say(LogEntry.Kind.WAR, "Bounty on " + target.name() + ": " + target.bounty + " ENE for the next winning raid.");
        return Result.ok("The bounty on " + target.name() + " is " + target.bounty + " ENE now.");
    }

    private static void collectBounty(World world, Faction attacker, Faction target, Raid raid) {
        if (target.bounty == 0 || raid.isLost()) return;
        raid.loot.merge(ResourceType.ENERGY, target.bounty, Integer::sum);
        world.say(LogEntry.Kind.WAR, attacker.name() + " collects the bounty of " + target.bounty + " ENE.");
        target.bounty = 0;
    }

    private static Result checkArmy(Faction f, Map<UnitType, Integer> army) {
        if (army.values().stream().anyMatch(n -> n < 0) || army.values().stream().allMatch(n -> n == 0)) {
            return Result.no("Choose at least one unit.");
        }
        boolean atHome = army.entrySet().stream().allMatch(e -> f.unitsHome(e.getKey()) >= e.getValue());
        return atHome ? null : Result.no("Those units are not at home.");
    }

    private static void send(World world, Faction f, int faction, int district, Map<UnitType, Integer> army, int squad) {
        f.sendAway(army);
        int ticks = Rules.raidTicks(f);
        if (squad > 0) {
            f.account.squads.get(squad - 1).marching = true;
            ticks = (int) Math.round(ticks / (1 + f.account.talent(team(f, squad), Talent.SPEED)));
            f.stats().marches++;
        }
        world.raids.add(new Raid(f.id(), faction, district, army, ticks, squad));
    }

    // --- Squads of the living city ---

    static List<HeroType> team(Faction f, int squad) {
        return f.account.squads.get(squad - 1).heroes;
    }

    /** A squad goes to a district, a rival or the boss. The rules of the target are the same as without heroes. */
    static Result march(World world, Faction f, Command.March c) {
        String problem = Barracks.problem(f, c.squad());
        if (problem != null) return Result.no(problem);
        Map<UnitType, Integer> army = Barracks.escort(f);
        int squad = c.squad() + 1;
        problem = switch (c.goal()) {
            case BOSS -> world.boss.isHere() ? null : "The boss is not in the city.";
            case RIVAL -> raidProblem(world, f, c.id());
            case DISTRICT -> districtProblem(world, f, c.id());
        };
        if (problem != null) return Result.no(problem);
        String place = switch (c.goal()) {
            case BOSS -> world.boss.name();
            case RIVAL -> world.faction(c.id()).name();
            case DISTRICT -> world.districts.get(c.id()).name();
        };
        send(world, f, c.goal() == Command.Goal.RIVAL ? c.id() : -1, c.goal() == Command.Goal.DISTRICT ? c.id() : -1, army, squad);
        if (c.goal() == Command.Goal.RIVAL) warn(world, f, world.faction(c.id()));
        else if (c.goal() == Command.Goal.DISTRICT) warn(world, f, world.districts.get(c.id()));
        return Result.ok("Squad " + squad + " moves to " + place + ".");
    }

    private static double strength(Faction f, Raid raid) {
        return raid.squad() > 0 ? Barracks.attack(f, team(f, raid.squad()), raid.survivors) : Rules.attackPower(f, raid.survivors);
    }

    private static double toughness(Faction f, Raid raid) {
        return raid.squad() > 0 ? 1 - Math.min(0.6, f.account.talent(team(f, raid.squad()), Talent.TOUGH)) : 1;
    }

    private static void fightBoss(World world, Raid raid) {
        Faction f = world.faction(raid.attacker());
        if (world.boss.isHere()) {
            world.boss.hit(world, f, roll(world.random) * strength(f, raid));
            raid.survivors = afterLosses(raid.survivors, 0.05 * toughness(f, raid), world.random);
            raid.gold = Math.round(0.5 * Campaign.goldPerHour(world, f));
        }
        raid.turnBack();
    }

    // --- Time ---

    static void advance(World world) {
        for (Raid raid : List.copyOf(world.raids)) {
            if (--raid.remaining > 0) continue;
            if (raid.returning) {
                comeHome(world, raid);
            } else {
                if (raid.targetFaction() >= 0) fightPlayer(world, raid);
                else if (raid.isAgainstBoss()) fightBoss(world, raid);
                else fightDistrict(world, raid);
                if (raid.isLost()) comeHome(world, raid);
            }
        }
    }

    private static void comeHome(World world, Raid raid) {
        world.raids.remove(raid);
        Faction f = world.faction(raid.attacker());
        f.returnHome(raid.sent(), raid.survivors);
        raid.loot.forEach(f::add);
        if (raid.squad() > 0) {
            f.account.squads.get(raid.squad() - 1).marching = false;
            f.account.gold += raid.gold;
        }
        if (!raid.loot.isEmpty()) {
            Cost loot = Cost.FREE;
            for (var e : raid.loot.entrySet()) loot = loot.and(e.getKey(), e.getValue());
            world.tell(f.id(), LogEntry.Kind.GOOD, "Your army is home with " + loot + ".");
        }
    }

    private static void fightPlayer(World world, Raid raid) {
        Faction attacker = world.faction(raid.attacker());
        Faction target = world.faction(raid.targetFaction());
        if (world.havePeace(attacker.id(), target.id()) || isShielded(world, target)) {
            world.tell(attacker.id(), LogEntry.Kind.INFO, "Your army turns back: " + target.name() + " is not a target now.");
            raid.turnBack();
            return;
        }
        double attack = roll(world.random) * strength(attacker, raid);
        double defence = roll(world.random) * world.defenceOf(target);
        boolean won = attack > defence;
        raid.survivors = afterLosses(raid.survivors, attackerLosses(attack, defence) * toughness(attacker, raid), world.random);
        Map<UnitType, Integer> home = target.armyHome();
        Map<UnitType, Integer> left = afterLosses(home, won ? 0.40 : 0.30 * attack / defence, world.random);
        home.forEach((unit, count) -> target.addUnits(unit, left.getOrDefault(unit, 0) - count));
        if (won) {
            loot(world, attacker, target, raid);
            collectBounty(world, attacker, target, raid);
            attacker.stats().raidsWon++;
            target.stats().raidsSuffered++;
            target.shieldUntil = world.tick() + target.pace().shield;
            world.say(LogEntry.Kind.WAR, attacker.name() + " raids " + target.name() + " and wins.");
        } else {
            attacker.stats().raidsLost++;
            target.stats().raidsRepelled++;
            world.say(LogEntry.Kind.WAR, target.name() + " repels a raid of " + attacker.name() + ".");
        }
        raid.turnBack();
    }

    private static void fightDistrict(World world, Raid raid) {
        Faction attacker = world.faction(raid.attacker());
        District district = world.districts.get(raid.targetDistrict());
        if (district.owner == attacker.id() || world.havePeace(attacker.id(), district.owner)) {
            raid.turnBack();
            return;
        }
        double attack = roll(world.random) * strength(attacker, raid);
        double defence = roll(world.random) * world.defenceOf(district, attacker.id());
        raid.survivors = afterLosses(raid.survivors, attackerLosses(attack, defence) * toughness(attacker, raid), world.random);
        if (attack > defence) {
            String from = district.owner == District.NEUTRAL ? "" : " from " + world.faction(district.owner).name();
            district.owner = attacker.id();
            district.fort = 0;
            if (raid.squad() > 0) raid.gold = Math.round(Campaign.goldPerHour(world, attacker));
            attacker.stats().districtsTaken++;
            world.say(LogEntry.Kind.WAR, attacker.name() + " takes " + district.name() + from + ".");
        } else {
            world.tell(attacker.id(), LogEntry.Kind.BAD, "Your attack on " + district.name() + " failed.");
            if (district.owner != District.NEUTRAL) {
                world.tell(district.owner, LogEntry.Kind.GOOD, district.name() + " held against " + attacker.name() + ".");
            }
        }
        raid.turnBack();
    }

    static double roll(Random random) {
        return 0.9 + 0.2 * random.nextDouble();
    }

    /** From 5% in an easy win to 95% in a hopeless attack. */
    private static double attackerLosses(double attack, double defence) {
        double ratio = defence / Math.max(attack, 1);
        return ratio < 1 ? Math.max(0.05, 0.45 * ratio * ratio) : Math.min(0.95, 0.45 + 0.25 * ratio);
    }

    /** Applies a loss share. The rest of the division is a chance, so small armies also have losses. */
    static Map<UnitType, Integer> afterLosses(Map<UnitType, Integer> army, double share, Random random) {
        Map<UnitType, Integer> left = new EnumMap<>(UnitType.class);
        for (UnitType unit : UnitType.values()) {
            int count = army.getOrDefault(unit, 0);
            if (count == 0) continue;
            double exact = count * share;
            int lost = (int) exact + (random.nextDouble() < exact - (int) exact ? 1 : 0);
            if (count > lost) left.put(unit, count - lost);
        }
        return left;
    }

    private static void loot(World world, Faction attacker, Faction target, Raid raid) {
        if (raid.isLost()) return;
        raid.loot.putAll(Rules.scrap(target).times(world.mode.loot).amounts());
        double carry = 0;
        for (var e : raid.survivors.entrySet()) carry += e.getKey().carry * e.getValue();
        carry *= 1 + attacker.skillBonus(SkillType.PLUNDER_BONUS);
        if (raid.squad() > 0) {
            carry = (carry + 100) * Math.max(1, 3 * Rules.wealth(target)) * (1 + attacker.account.talent(team(attacker, raid.squad()), Talent.LOOT));
            raid.gold = Math.round(2 * Campaign.goldPerHour(world, attacker));
        }
        int safe = Rules.safeStock(target);
        Map<ResourceType, Double> open = new EnumMap<>(ResourceType.class);
        double total = 0;
        for (ResourceType type : ResourceType.values()) {
            double part = Math.max(0, target.amount(type) - safe) * Math.min(0.9, target.pace().loot * world.mode.loot);
            open.put(type, part);
            total += part;
        }
        if (total == 0) return;
        double fit = Math.min(1, carry / total);
        open.forEach((type, part) -> {
            int amount = (int) (part * fit);
            if (amount > 0) raid.loot.merge(type, (int) target.take(type, amount), Integer::sum);
        });
    }
}
