package org.hsh.games.aoe.engine;

import java.util.Map;

/**
 * All balance formulas in one place. Pure functions: no state, no random numbers.
 * After a change here, run {@code ./play --simulate --matches 20} and read the result.
 */
public final class Rules {
    public static final int TICKS_PER_MINUTE = 60;
    public static final int START_OPERATIVES = 3;
    public static final int MIN_OPERATIVES = 2;
    public static final int PEACE_TICKS = 300;
    public static final int SHIELD_TICKS = 150;
    public static final int RAID_TICKS = 40;
    public static final int SPY_TICKS = 24;
    public static final int SPY_PHASE = 2;
    public static final int SABOTAGE_PHASE = 3;
    public static final int SABOTAGE_TICKS = 90;
    /** Part of the defence that is left after a sabotage. */
    public static final double SABOTAGED_DEFENCE = 0.65;
    public static final int INTEL_TICKS = 300;
    public static final int SECRETS_TICKS = 150;
    public static final int DISTRICTS_TO_DOMINATE = 7;
    public static final int DOMINATION_TICKS = 240;
    public static final int MAX_FORT = 3;
    public static final int FORT_DEFENCE = 40;
    public static final int TRUCE_TICKS = 300;
    public static final int CELL_MAX_MEMBERS = 3;
    public static final int CELL_MAX_LEVEL = 5;
    public static final int CELL_PHASE = 2;
    /** Constructions at the same time in the living city. */
    public static final int BUILDING_TEAMS = 2;
    static final int ACHIEVEMENT_DIAMONDS = 25;
    private static final double LIVING_START = 0.3;
    private static final double LIVING_GROWTH = 2.4;
    private static final double LIVING_BUILD_TIME = 2.7;
    private static final int LIVING_LONGEST_BUILD = 12 * Pace.HOUR;
    private static final double COST_GROWTH = 1.62;
    private static final double OPERATIVE_ENERGY = 0.12;
    private static final double ARMY_ENERGY = 0.09;
    private static final double CELL_INCOME = 0.05;

    private Rules() {
    }

    // --- The living city ---

    /** Factor for prices and gifts. In a match it is 1. In the living city it starts low and then grows with each step. */
    static double scale(Faction f, double step) {
        return f.isLiving() ? LIVING_START * Math.pow(LIVING_GROWTH, step) : 1;
    }

    /** The scale that fits the phase of a player. */
    static double wealth(Faction f) {
        return scale(f, f.phase().level() - 1);
    }

    // --- Construction ---

    public static Cost buildCost(Faction f, BuildingType type) {
        double growth = Math.pow(COST_GROWTH, f.level(type));
        return type.baseCost.times(growth * scale(f, f.level(type)) * (1 - f.skillBonus(SkillType.CONSTRUCTION_COST) - f.origin().buildCost - f.perk(Perk.BUILD_COST)));
    }

    public static int buildTicks(Faction f, BuildingType type) {
        double growth = f.isLiving() ? 2 * Math.pow(LIVING_BUILD_TIME, f.level(type)) : 1 + 0.35 * f.level(type);
        double ticks = type.baseTicks * growth * (1 - f.skillBonus(SkillType.CONSTRUCTION_SPEED));
        if (f.isLiving()) ticks = Math.min(LIVING_LONGEST_BUILD, ticks) / (1 + f.perk(Perk.BUILD_SPEED));
        return Math.max(1, (int) Math.round(ticks));
    }

    /** Buildings can be at most one level ahead of the tech phase. */
    public static int levelCap(Faction f, BuildingType type) {
        return Math.min(type.maxLevel, f.phase().level() + 1);
    }

    // --- Economy ---

    public static int storageCap(Faction f) {
        int depot = f.level(BuildingType.RESOURCE_DEPOT);
        // Enough for a night, so a player who sleeps loses almost nothing.
        if (f.isLiving()) return (int) (3000 * Math.pow(2.6, depot));
        return 600 + 400 * depot + 40 * depot * depot;
    }

    /** Stock that raiders cannot take, for each resource. */
    public static int safeStock(Faction f) {
        return f.isLiving() ? storageCap(f) / 4 : 40 + 25 * f.level(BuildingType.RESOURCE_DEPOT);
    }

    public static int operativeSlots(Faction f) {
        return START_OPERATIVES + f.level(BuildingType.OP_BASE) + (f.owns(Megaproject.ARCOLOGY) ? 2 : 0);
    }

    public static Cost recruitCost(Faction f) {
        int extra = Math.max(0, f.operatives().size() - START_OPERATIVES);
        return Cost.of(ResourceType.ENERGY, 60 + 35 * extra).and(ResourceType.DATA, 50 + 30 * extra).times(scale(f, extra + 1));
    }

    /** Grows with the price of the levels, so that a high level still pays for itself during a match. */
    private static double curve(int level) {
        return level * Math.pow(1.17, level - 1);
    }

    /** Income per tick of one building at a level. */
    static double buildingIncome(BuildingType building, int level, ResourceType resource) {
        if (level == 0) return 0;
        double perLevel = switch (building) {
            case COMMAND_CENTER -> resource == ResourceType.ENERGY || resource == ResourceType.DATA ? 0.10 : 0;
            case RESOURCE_DEPOT -> resource == ResourceType.ENERGY ? 0.25 : 0;
            case PROCESSING_PLANT -> resource == ResourceType.DATA ? 0.30 : 0;
            case TRADE_HUB -> resource == ResourceType.COMPONENTS ? 0.16 : 0;
            case SUPPLY_STATION -> resource == ResourceType.ENERGY ? 0.60 : 0;
            case TECH_FOUNDRY -> resource == ResourceType.CIRCUITS ? 0.12 : resource == ResourceType.NANOMATERIALS ? 0.05 : 0;
            case CRYPTO_MINE -> resource == ResourceType.CRYPTO ? 0.03 : 0;
            case LAUNCH_PAD -> resource == ResourceType.QUANTUM_ENERGY ? 0.04 : 0;
            case RESEARCH_LAB -> resource == ResourceType.NANOMATERIALS ? 0.08 : resource == ResourceType.QUANTUM_ENERGY ? 0.05 : 0;
            default -> 0;
        };
        return perLevel * curve(level);
    }

    /** Additional income for each member of a cell. */
    public static double cellBonus(int cellLevel) {
        return CELL_INCOME * cellLevel;
    }

    public static double incomeMultiplier(Faction f, int cellLevel) {
        return (1 + 0.04 * f.level(BuildingType.NEURAL_NEXUS)) * (1 + cellBonus(cellLevel)) * (f.owns(Megaproject.DATA_HAVEN) ? 1.15 : 1) * (1 + f.perk(Perk.INCOME));
    }

    public static double upkeepPerTick(Faction f) {
        return OPERATIVE_ENERGY * f.operatives().size() + ARMY_ENERGY * armyRoomUsed(f);
    }

    public static double gatherFactor(Faction f) {
        return (1 + 0.22 * (f.phase().level() - 1))
                * (1 + f.skillBonus(SkillType.HARVESTING) + f.origin().gathering + f.perk(Perk.GATHER))
                * (1 + 0.04 * f.level(BuildingType.NEURAL_NEXUS)) * (f.owns(Megaproject.MIND_VAULT) ? 1.2 : 1);
    }

    // --- Skills ---

    public static Cost skillCost(Faction f, SkillType skill) {
        double growth = Math.pow(1.7, f.skill(skill));
        return Cost.of(ResourceType.DATA, 90).and(ResourceType.ENERGY, 60).times(growth * scale(f, 1.6 * f.skill(skill) + 1));
    }

    public static int skillTicks(Faction f, SkillType skill) {
        return f.isLiving() ? (int) (60 * Math.pow(3, f.skill(skill))) : 30 * (f.skill(skill) + 1);
    }

    public static int skillCap(Faction f) {
        return Math.min(SkillType.MAX_LEVEL, f.level(BuildingType.TACTICAL_CENTER));
    }

    // --- War ---

    public static int armyRoom(Faction f) {
        return 8 * f.level(BuildingType.TRAINING_FACILITY) + 6 * f.level(BuildingType.VEHICLE_BAY);
    }

    /** Room used by units at home, in training and on raids. */
    public static int armyRoomUsed(Faction f) {
        int used = 0;
        for (UnitType unit : UnitType.values()) used += unit.room * (f.unitsHome(unit) + f.unitsAway(unit));
        return used + (f.training() == null ? 0 : f.training().unit().room * f.training().count());
    }

    public static Cost unitCost(Faction f, UnitType unit) {
        return f.isLiving() ? unit.cost.times(wealth(f)) : unit.cost;
    }

    public static int unitTicks(Faction f, UnitType unit) {
        return unit.trainTicks * f.pace().training;
    }

    public static double attackPower(Faction f, Map<UnitType, Integer> army) {
        double power = 0;
        for (var e : army.entrySet()) power += e.getKey().attack * e.getValue();
        return power * (1 + 0.05 * f.level(BuildingType.WEAPONS_RANGE)) * (1 + f.skillBonus(SkillType.WARFARE) + f.origin().attack + (f.owns(Megaproject.ORBITAL_CANNON) ? 0.30 : 0));
    }

    public static double defencePower(Faction f, int cellMates) {
        double power = 10 * f.phase().level() + 7 * f.level(BuildingType.COMMAND_CENTER);
        for (UnitType unit : UnitType.values()) power += unit.defence * f.unitsHome(unit);
        if (f.isLiving()) power = (power + f.account.guardPower()) * (1 + f.perk(Perk.DEFENCE));
        return power * (1 + 0.03 * f.level(BuildingType.WEAPONS_RANGE)) * (1 + 0.10 * cellMates) * (f.owns(Megaproject.BLACK_ICE) ? 1.3 : 1);
    }

    /** The corporations defend a neutral district harder against a player that has many districts. */
    public static double overreach(int districtsOwned) {
        return 1 + 0.10 * districtsOwned;
    }

    /** Share of the home defence that helps each district. With more districts the guard gets thinner. */
    public static double guardShare(int districtsOwned) {
        return 0.5 / (1 + 0.09 * (districtsOwned - 1));
    }

    /** Scrap that a won raid always gives, also when the target has an empty store. */
    public static Cost scrap(Faction target) {
        int phase = target.phase().level();
        return Cost.of(ResourceType.COMPONENTS, 80 * phase).and(ResourceType.CIRCUITS, 32 * phase).and(ResourceType.DATA, 80 * phase).times(wealth(target));
    }

    public static int raidTicks(Faction f) {
        return (int) Math.round(f.pace().raid * (1 - 0.05 * f.level(BuildingType.LAUNCH_PAD)));
    }

    public static double spyChance(Faction spy, Faction target, boolean sabotage, WorldEvent event) {
        double chance = 0.70
                + 0.06 * (spy.level(BuildingType.COMM_RELAY) - target.level(BuildingType.COMM_RELAY))
                + spy.skillBonus(SkillType.STEALTH) + spy.origin().spying
                - (sabotage ? 0.15 : 0) - (target.owns(Megaproject.BLACK_ICE) ? 0.25 : 0)
                - (event == WorldEvent.SIGNAL_STORM ? 0.25 : 0);
        return Math.clamp(chance, 0.10, 0.95);
    }

    /** Data from a spy mission against a player that the spy did not visit for {@link Pace#secrets}. */
    static int secrets(Faction f, Faction target) {
        return (int) (110 * target.phase().level() * wealth(f));
    }

    /** Price that a player adds to the head of a rival with one command. */
    public static int bountyStep(Faction f) {
        return (int) (60 * f.phase().level() * Math.max(1, wealth(f)));
    }

    public static Cost fortCost(Faction f, District district) {
        return Cost.of(ResourceType.COMPONENTS, (60 + district.garrison()) * (district.fort() + 1)).times(wealth(f));
    }

    /** Normal strength of a corporate strike force: a base without an army cannot stop it. */
    static double strikePower(Faction target) {
        return 24 * target.phase().level();
    }

    public static Cost programCost(Faction f, Program program) {
        return Cost.of(ResourceType.DATA, program.dataPerPhase * f.phase().level()).times(wealth(f));
    }

    // --- Contracts ---

    /** Amount of a gathering contract: about 130 ticks of work for two operatives. */
    static int contractHaul(Faction f, ResourceType type) {
        double haul = (type.minYield + type.maxYield) / 2.0 / type.gatherTicks * gatherFactor(f) * 260;
        return Math.max(5, (int) (haul / 5) * 5);
    }

    /** Value of a reward. It follows the income of a normal player: about 40% more in each phase. */
    static double contractValue(Faction f, Contract.Kind kind) {
        double effort = switch (kind) {
            case GATHER, SELL -> 25;
            case BUILD, TRAIN -> 30;
            case SPY -> 40;
            case SEIZE -> 50;
            case RAID -> 65;
        };
        return effort * 42 * Math.pow(1.4, f.phase().level() - 1) * (1 + f.origin().contracts);
    }

    // --- Market and cells ---

    public static double marketFee(Faction f) {
        return Math.max(0.08, 0.26 - 0.02 * f.level(BuildingType.TRADE_HUB));
    }

    /** Vault value that a cell needs for its next level. */
    public static int cellLevelValue(Faction f, int level) {
        return (int) (2000 * (level + 1) * (level + 1) * scale(f, 1.4 * level + 2.5));
    }

    public static int score(Faction f, int districts) {
        int score = 100 * f.phase().level();
        for (BuildingType type : BuildingType.values()) score += 10 * f.level(type);
        for (UnitType unit : UnitType.values()) score += (unit.attack + unit.defence) * (f.unitsHome(unit) + f.unitsAway(unit)) / 5;
        if (f.isLiving()) {
            Account a = f.account;
            score += 1000 * a.stars + 5 * a.stage + a.heroes().values().stream().mapToInt(a::power).sum() / 2;
        }
        return score + 80 * f.projects().size() + 60 * districts + 15 * f.skillLevels() + 15 * f.achievements().size();
    }
}
