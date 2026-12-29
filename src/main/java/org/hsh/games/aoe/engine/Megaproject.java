package org.hsh.games.aoe.engine;

import static org.hsh.games.aoe.engine.ResourceType.*;

/** Buildings that exist one time in the city. The first player to finish one owns it until the end. */
public enum Megaproject {
    ARCOLOGY("The Arcology", 5, 130, Cost.of(ENERGY, 1300).and(DATA, 1000).and(COMPONENTS, 700), "+2 operative slots"),
    BLACK_ICE("Black ICE", 5, 130, Cost.of(DATA, 1200).and(CIRCUITS, 350).and(NANOMATERIALS, 130), "+30% defence, blocks spies"),
    DATA_HAVEN("Data Haven", 5, 140, Cost.of(ENERGY, 1200).and(DATA, 900).and(CIRCUITS, 320), "+15% income"),
    MIND_VAULT("Mind Vault", 5, 130, Cost.of(DATA, 1200).and(NANOMATERIALS, 140).and(QUANTUM_ENERGY, 60), "+20% gathering"),
    ORBITAL_CANNON("Orbital Cannon", 5, 130, Cost.of(ENERGY, 1300).and(COMPONENTS, 900).and(CIRCUITS, 220), "+30% attack");

    public static final double REFUND = 0.75;

    public final String label;
    public final int unlockPhase;
    public final int ticks;
    private final Cost cost;
    public final String effect;

    Megaproject(String label, int unlockPhase, int ticks, Cost cost, String effect) {
        this.label = label;
        this.unlockPhase = unlockPhase;
        this.ticks = ticks;
        this.cost = cost;
        this.effect = effect;
    }

    /** Each megaproject that a player owns makes the next one 60% more expensive. */
    public Cost cost(Faction f) {
        return cost.times((1 + 0.6 * f.projects.size()) * Rules.scale(f, unlockPhase));
    }

    public int ticks(Faction f) {
        return ticks * f.pace().project;
    }

    static Result start(World world, Faction f, Megaproject project) {
        if (project.unlockPhase > f.phase.level()) return Result.no(project.label + " unlocks in phase " + project.unlockPhase + ".");
        Integer owner = world.projects.get(project);
        if (owner != null) return Result.no(world.faction(owner).name() + " owns " + project.label + ".");
        if (f.isBuilding(project)) return Result.no(project.label + " is under construction.");
        Cost cost = project.cost(f);
        if (!f.canPay(cost)) return Result.no("Missing " + f.missing(cost) + ".");
        var worker = Crew.freeOperative(f);
        if (worker.isEmpty()) return Result.no("All operatives are busy.");
        f.pay(cost);
        worker.get().job = Job.project(project, project.ticks(f));
        world.say(LogEntry.Kind.EVENT, f.name() + " starts to build " + project.label + ".");
        return Result.ok(worker.get().name() + " builds " + project.label + ".");
    }

    static void finish(World world, Faction f, Megaproject project) {
        world.projects.put(project, f.id());
        f.projects.add(project);
        world.say(LogEntry.Kind.EVENT, f.name() + " finishes " + project.label + "!");
        for (Faction other : world.factions) {
            for (Operative operative : other.operatives) {
                if (operative.job == null || operative.job.project != project) continue;
                operative.job = null;
                project.cost(other).times(REFUND).amounts().forEach(other::add);
                world.tell(other.id(), LogEntry.Kind.BAD, "Too late for " + project.label + ". You get 75% of the cost back.");
            }
        }
    }
}
