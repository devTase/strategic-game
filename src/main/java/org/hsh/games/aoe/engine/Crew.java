package org.hsh.games.aoe.engine;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Operatives and their jobs: gathering, construction and covert missions. */
final class Crew {
    private static final List<String> NAMES = List.of("Nix", "Vega", "Rook", "Jinx", "Cipher", "Echo", "Blaze", "Wren",
            "Hex", "Koda", "Lynx", "Mira", "Onyx", "Pixel", "Raze", "Sable", "Talon", "Vex", "Zed", "Ash");

    private static final double STOLEN_SHARE = 0.12;

    private Crew() {
    }

    static void hire(Faction f) {
        int id = f.nextOperativeId++;
        String name = NAMES.get((id - 1 + f.id() * 5) % NAMES.size());
        f.operatives.add(new Operative(id, name));
    }

    // --- Commands ---

    static Result gather(Faction f, Command.Gather c) {
        Operative operative = find(f, c.operativeId());
        if (operative == null) return Result.no("Unknown operative.");
        if (c.resource().unlockPhase > f.phase().level()) {
            return Result.no(c.resource().label + " unlocks in phase " + c.resource().unlockPhase + ".");
        }
        if (operative.standingOrder == c.resource()) return Result.no(operative.name() + " already gathers " + c.resource().label + ".");
        operative.standingOrder = c.resource();
        if (operative.isAvailable()) operative.job = Job.gather(c.resource());
        return Result.ok(operative.name() + " gathers " + c.resource().label + ".");
    }

    static Result recall(Faction f, Command.Recall c) {
        Operative operative = find(f, c.operativeId());
        if (operative == null) return Result.no("Unknown operative.");
        operative.standingOrder = null;
        if (operative.isAvailable()) operative.job = null;
        return Result.ok(operative.name() + (operative.job == null ? " is back at base." : " returns to base after this job."));
    }

    static Result recruit(Faction f) {
        if (f.operatives.size() >= Rules.operativeSlots(f)) return Result.no("No free slot. Upgrade the Operations Base.");
        Cost cost = Rules.recruitCost(f);
        if (!f.canPay(cost)) return Result.no("Missing " + f.missing(cost) + ".");
        f.pay(cost);
        hire(f);
        return Result.ok(f.operatives.getLast().name() + " joins your crew.");
    }

    static Result build(Faction f, Command.Build c) {
        BuildingType type = c.building();
        if (type.unlockPhase > f.phase().level()) return Result.no(type.label + " unlocks in phase " + type.unlockPhase + ".");
        if (f.isBuilding(type)) return Result.no(type.label + " is under construction.");
        if (f.level(type) >= type.maxLevel) return Result.no(type.label + " has its maximum level.");
        if (f.level(type) >= Rules.levelCap(f, type)) return Result.no("Reach the next tech phase to upgrade it more.");
        Cost cost = Rules.buildCost(f, type);
        if (!f.canPay(cost)) return Result.no("Missing " + f.missing(cost) + ".");
        if (buildersBusy(f)) return Result.no("Both building teams have work. Add it to your plan.");
        Optional<Operative> worker = freeOperative(f);
        if (worker.isEmpty()) return Result.no("All operatives are busy.");
        f.pay(cost);
        worker.get().job = Job.build(type, Rules.buildTicks(f, type));
        return Result.ok(worker.get().name() + " builds " + type.label + " level " + (f.level(type) + 1) + ".");
    }

    /** A living city builds only some things at the same time, so there is a reason to choose. */
    static boolean buildersBusy(Faction f) {
        return f.isLiving() && f.operatives.stream().filter(o -> o.job != null && o.job.kind == Job.Kind.BUILD).count() >= Rules.BUILDING_TEAMS;
    }

    static Result covert(World world, Faction f, int targetId, boolean sabotage) {
        if (!War.isRival(world, f, targetId)) return Result.no("Choose a rival.");
        int phase = sabotage ? Rules.SABOTAGE_PHASE : Rules.SPY_PHASE;
        if (f.phase().level() < phase) return Result.no("This mission unlocks in phase " + phase + ".");
        if (sabotage && world.havePeace(f.id(), targetId)) return Result.no("You have peace with that player.");
        if (sabotage && War.isShielded(world, world.faction(targetId))) return Result.no("That player is under protection.");
        Optional<Operative> agent = freeOperative(f);
        if (agent.isEmpty()) return Result.no("All operatives are busy.");
        agent.get().job = Job.covert(sabotage, targetId, f.pace().spy);
        return Result.ok(agent.get().name() + (sabotage ? " goes to sabotage " : " goes to spy on ") + world.faction(targetId).name() + ".");
    }

    /** Average result of one gatherer. */
    static double haulPerTick(Faction f, ResourceType type) {
        return (type.minYield + type.maxYield) / 2.0 / type.gatherTicks * Rules.gatherFactor(f);
    }

    private static Operative find(Faction f, int id) {
        return f.operatives.stream().filter(o -> o.id() == id).findFirst().orElse(null);
    }

    /** An idle operative, or else the gatherer that just started. */
    static Optional<Operative> freeOperative(Faction f) {
        return f.operatives.stream().filter(Operative::isAvailable)
                .min(Comparator.comparingDouble(o -> o.job == null ? -1 : o.job.progress()));
    }

    // --- Time ---

    static void advance(World world, Faction f) {
        for (Operative operative : List.copyOf(f.operatives)) {
            if (operative.job == null) {
                if (operative.standingOrder != null) operative.job = Job.gather(operative.standingOrder);
                continue;
            }
            // Without energy the crew gathers at half speed.
            if (f.isHungry() && operative.job.kind == Job.Kind.GATHER && world.tick() % 2 == 0) continue;
            if (--operative.job.remaining <= 0) finish(world, f, operative);
        }
    }

    static void finish(World world, Faction f, Operative operative) {
        Job done = operative.job;
        operative.job = null;
        switch (done.kind) {
            case GATHER -> finishGather(world, f, operative, done.resource);
            case BUILD -> finishBuild(world, f, done.building);
            case PROJECT -> Megaproject.finish(world, f, done.project);
            case SPY, SABOTAGE -> finishCovert(world, f, operative, done);
        }
        if (operative.standingOrder != null) operative.job = Job.gather(operative.standingOrder);
    }

    private static void finishGather(World world, Faction f, Operative operative, ResourceType type) {
        if (!f.isLiving() && world.random.nextDouble() < type.risk.lossChance && lose(f, operative)) {
            world.tell(f.id(), LogEntry.Kind.BAD, operative.name() + " did not return from a " + type.label + " run.");
            return;
        }
        WorldEvent event = world.events.active();
        double yield = world.random.nextInt(type.minYield, type.maxYield + 1) * Rules.gatherFactor(f) * world.mode.gathering * f.overclock(world.tick())
                * (event == null ? 1 : event.gatherFactor(type));
        if (world.random.nextDouble() < type.risk.injuryChance) yield /= 2;
        int amount = (int) Math.round(yield);
        f.add(type, amount);
        f.stats().addGathered(type, amount);
    }

    private static void finishBuild(World world, Faction f, BuildingType type) {
        f.raiseLevel(type);
        f.stats().built++;
        world.tell(f.id(), LogEntry.Kind.GOOD, type.label + " is now level " + f.level(type) + ".");
    }

    private static void finishCovert(World world, Faction f, Operative operative, Job job) {
        Faction target = world.faction(job.target);
        boolean sabotage = job.kind == Job.Kind.SABOTAGE;
        if (world.random.nextDouble() < Rules.spyChance(f, target, sabotage, world.events.active())) {
            f.stats().spySuccesses++;
            if (sabotage) breakBuilding(world, f, target);
            else {
                Intel old = f.intelOn(target.id());
                boolean fresh = old == null || world.tick() - old.tick() >= f.pace().secrets;
                f.learn(target.id(), scan(world, target));
                String stolen = steal(f, target) + (fresh ? sellSecrets(f, target) : "");
                world.tell(f.id(), LogEntry.Kind.GOOD, operative.name() + " brings a report about " + target.name() + stolen + ".");
            }
            return;
        }
        boolean lost = !f.isLiving() && world.random.nextDouble() < 0.4 && lose(f, operative);
        world.tell(f.id(), LogEntry.Kind.BAD, operative.name() + " failed at " + target.name() + (lost ? " and is gone." : " but escaped."));
        world.tell(target.id(), LogEntry.Kind.WAR, "Your firewall caught an agent of " + f.name() + ".");
    }

    static Intel scan(World world, Faction target) {
        Map<ResourceType, Integer> stock = new EnumMap<>(ResourceType.class);
        for (ResourceType type : ResourceType.values()) stock.put(type, target.amount(type));
        return new Intel(world.tick(), world.fullDefenceOf(target), target.armyHome(), stock);
    }

    /** An agent also takes a part of the resource with the highest total value. */
    private static String steal(Faction f, Faction target) {
        ResourceType best = List.of(ResourceType.values()).stream()
                .max(Comparator.comparingInt(r -> target.amount(r) * r.baseValue)).orElseThrow();
        int amount = (int) (target.amount(best) * STOLEN_SHARE);
        if (amount == 0) return "";
        f.add(best, target.take(best, amount));
        return " and " + amount + " " + best.label;
    }

    /** Data that is worth more than the stock of a rival. Two missions in a short time find it only once. */
    private static String sellSecrets(Faction f, Faction target) {
        int amount = Rules.secrets(f, target);
        f.add(ResourceType.DATA, amount);
        return ", and secrets for " + amount + " " + ResourceType.DATA.label;
    }

    private static void breakBuilding(World world, Faction f, Faction target) {
        List<BuildingType> built = List.of(BuildingType.values()).stream()
                .filter(b -> target.level(b) > 0 && b != BuildingType.OP_BASE).toList();
        if (built.isEmpty()) return;
        BuildingType victim = built.get(world.random.nextInt(built.size()));
        target.sabotage(victim, world.tick() + f.pace().sabotage);
        target.weakUntil = world.tick() + f.pace().sabotage;
        world.tell(f.id(), LogEntry.Kind.GOOD, "Sabotage! " + victim.label + " of " + target.name() + " is offline and the defences are down.");
        world.tell(target.id(), LogEntry.Kind.BAD, "Sabotage! Your " + victim.label + " is offline and your defences are down for " + f.pace().sabotage + " ticks.");
    }

    /** Removes an operative, but never leaves a faction with too few hands to recover. */
    private static boolean lose(Faction f, Operative operative) {
        if (f.operatives.size() <= Rules.MIN_OPERATIVES) return false;
        f.operatives.remove(operative);
        f.stats().operativesLost++;
        return true;
    }

    static void desert(World world, Faction f) {
        Operative last = f.operatives.getLast();
        if (lose(f, last)) world.tell(f.id(), LogEntry.Kind.BAD, last.name() + " left: there is no energy at the base.");
    }
}
