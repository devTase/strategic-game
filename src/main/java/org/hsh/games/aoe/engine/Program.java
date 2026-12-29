package org.hsh.games.aoe.engine;

/** Active powers. Each one costs data and then needs time before it can run again. */
public enum Program {
    OVERCLOCK("Overclock", 2, 40, 300, "+50% gathering and income for 1:00"),
    SMOKESCREEN("Smokescreen", 3, 50, 480, "Protection from attacks for 1:00"),
    BLITZ("Blitz", 3, 30, 200, "Your moving armies arrive 3 times faster"),
    EMP("EMP Burst", 4, 45, 300, "Attackers on their way lose 30%"),
    OVERTIME("Overtime", 5, 50, 360, "Halves the time of all your constructions");

    public static final int EFFECT_TICKS = 60;

    public final String label;
    public final int unlockPhase;
    /** Price in data for each phase of the player. */
    final int dataPerPhase;
    public final int cooldown;
    public final String effect;

    Program(String label, int unlockPhase, int dataPerPhase, int cooldown, String effect) {
        this.label = label;
        this.unlockPhase = unlockPhase;
        this.dataPerPhase = dataPerPhase;
        this.cooldown = cooldown;
        this.effect = effect;
    }

    static Result run(World world, Faction f, Program program) {
        if (program.unlockPhase > f.phase.level()) return Result.no(program.label + " unlocks in phase " + program.unlockPhase + ".");
        int wait = f.readyAt(program) - world.tick();
        if (wait > 0) return Result.no(program.label + " needs " + wait + " more ticks.");
        Cost cost = Rules.programCost(f, program);
        if (!f.canPay(cost)) return Result.no("Missing " + f.missing(cost) + ".");
        String problem = switch (program) {
            case BLITZ -> world.raids.stream().noneMatch(r -> r.attacker() == f.id()) ? "You have no army on the move." : null;
            case EMP -> world.viewOf(f.id()).threats().isEmpty() ? "Nobody attacks you now." : null;
            case OVERTIME -> f.operatives.stream().noneMatch(Program::isConstruction) ? "You have no construction in progress." : null;
            default -> null;
        };
        if (problem != null) return Result.no(problem);
        f.pay(cost);
        f.startCooldown(program, world.tick() + program.cooldown * f.pace().cooldown);
        f.stats().programs++;
        switch (program) {
            case OVERCLOCK -> f.overclockUntil = world.tick() + f.pace().effect;
            case SMOKESCREEN -> f.shieldUntil = Math.max(f.shieldUntil, world.tick() + f.pace().effect);
            case BLITZ -> world.raids.stream().filter(r -> r.attacker() == f.id()).forEach(r -> r.remaining = Math.max(1, r.remaining / 3));
            case EMP -> War.emp(world, f);
            case OVERTIME -> f.operatives.stream().filter(Program::isConstruction).forEach(o -> o.job.remaining = Math.max(1, o.job.remaining / 2));
        }
        return Result.ok(program.label + " runs.");
    }

    private static boolean isConstruction(Operative o) {
        return o.job != null && (o.job.kind == Job.Kind.BUILD || o.job.kind == Job.Kind.PROJECT);
    }
}
