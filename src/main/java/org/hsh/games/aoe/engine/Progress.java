package org.hsh.games.aoe.engine;

/** Training, skills, tech phases, achievements and the daily drop. */
final class Progress {
    private Progress() {
    }

    static void advance(World world, Faction f) {
        if (f.training != null && --f.training.remaining <= 0) finishTraining(world, f);
        if (f.research != null && --f.research.remaining <= 0) finishResearch(world, f);
        f.stats().districtsHeld = world.districtsOf(f.id());
        if (f.isLiving()) Living.advance(world, f);
        else f.contracts.advance(world, f);
        checkGoals(world, f);
    }

    static void finishTraining(World world, Faction f) {
        f.addUnits(f.training.unit(), f.training.count());
        f.stats().trained += f.training.count();
        world.tell(f.id(), LogEntry.Kind.GOOD, f.training.count() + "x " + f.training.unit().label + " ready.");
        f.training = null;
    }

    static void finishResearch(World world, Faction f) {
        SkillType skill = f.research.skill();
        f.raiseSkill(skill);
        world.tell(f.id(), LogEntry.Kind.GOOD, skill.label + " is now level " + f.skill(skill) + ".");
        f.research = null;
    }

    static void checkGoals(World world, Faction f) {
        checkPhase(world, f);
        checkAchievements(world, f);
    }

    private static void checkPhase(World world, Faction f) {
        if (f.phase.isLast()) return;
        boolean ready = f.phase.requirements().entrySet().stream().allMatch(e -> f.level(e.getKey()) >= e.getValue());
        if (!ready) return;
        f.phase = f.phase.next();
        world.say(LogEntry.Kind.EVENT, f.name() + " enters phase " + f.phase.level() + ": " + f.phase.label + ".");
    }

    private static void checkAchievements(World world, Faction f) {
        for (Achievement achievement : Achievement.values()) {
            if (f.achievements().contains(achievement) || !achievement.reached.test(f)) continue;
            f.unlock(achievement);
            if (f.isLiving()) f.account.diamonds += Rules.ACHIEVEMENT_DIAMONDS;
            else f.add(achievement.reward, achievement.amount);
            world.tell(f.id(), LogEntry.Kind.GOOD, "Achievement: " + achievement.label + " (+" + (f.isLiving() ? Rules.ACHIEVEMENT_DIAMONDS + " diamonds" : achievement.amount + " " + achievement.reward.code) + ").");
        }
    }

    static Result train(Faction f, Command.Train c) {
        UnitType unit = c.unit();
        if (c.count() <= 0) return Result.no("Choose at least one unit.");
        if (f.level(unit.facility) < unit.facilityLevel) return Result.no("Needs " + unit.facility.label + " level " + unit.facilityLevel + ".");
        if (f.training != null) return Result.no("The facility trains " + f.training.unit().label + " now.");
        if (Rules.armyRoomUsed(f) + unit.room * c.count() > Rules.armyRoom(f)) return Result.no("Not enough army room.");
        Cost cost = Rules.unitCost(f, unit).times(c.count());
        if (!f.canPay(cost)) return Result.no("Missing " + f.missing(cost) + ".");
        f.pay(cost);
        f.training = new Training(unit, c.count(), Rules.unitTicks(f, unit) * c.count());
        return Result.ok("Training " + c.count() + "x " + unit.label + ".");
    }

    static Result learn(Faction f, Command.Learn c) {
        if (f.level(BuildingType.TACTICAL_CENTER) == 0) return Result.no("Build a Tactical Center first.");
        if (f.research != null) return Result.no("Already learning " + f.research.skill().label + ".");
        if (f.skill(c.skill()) >= SkillType.MAX_LEVEL) return Result.no(c.skill().label + " has its maximum level.");
        if (f.skill(c.skill()) >= Rules.skillCap(f)) return Result.no("Upgrade the Tactical Center first.");
        Cost cost = Rules.skillCost(f, c.skill());
        if (!f.canPay(cost)) return Result.no("Missing " + f.missing(cost) + ".");
        f.pay(cost);
        f.research = new Research(c.skill(), Rules.skillTicks(f, c.skill()));
        return Result.ok("Learning " + c.skill().label + ".");
    }

    static Result claimDrop(World world, Faction f, Command.ClaimDrop c) {
        if (f.isLiving()) return Result.no("The living city has its own daily gift.");
        if (f.lastDropDay >= c.epochDay()) return Result.no("You have today's drop. Come back tomorrow.");
        f.dropStreak = f.lastDropDay == c.epochDay() - 1 ? f.dropStreak + 1 : 1;
        f.lastDropDay = c.epochDay();
        int day = (f.dropStreak - 1) % 30 + 1;
        double factor = (1 + 0.08 * (day - 1)) * (1 + 0.3 * (f.phase.level() - 1));
        Cost drop = Cost.of(ResourceType.ENERGY, 80).and(ResourceType.DATA, 60).times(factor);
        if (day == 7) drop = drop.and(ResourceType.COMPONENTS, 80);
        if (day == 14) drop = drop.and(ResourceType.CIRCUITS, 80);
        if (day == 30) drop = drop.and(ResourceType.CRYPTO, 30);
        drop.amounts().forEach(f::add);
        world.tell(f.id(), LogEntry.Kind.GOOD, "Daily drop, day " + f.dropStreak + ": +" + drop + ".");
        return Result.ok("Daily drop: +" + drop + ".");
    }
}
