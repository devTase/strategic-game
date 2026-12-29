package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One player: the person or a bot. The engine makes no difference between them.
 * Other packages can only read it. Changes go through {@link World#execute}.
 */
public final class Faction implements Serializable {
    private static final long serialVersionUID = -1981102883086132547L;

    private final int id;
    private final String name;
    private final boolean human;
    private final Origin origin;
    private final EnumMap<ResourceType, Double> stock = new EnumMap<>(ResourceType.class);
    private final EnumMap<BuildingType, Integer> levels = new EnumMap<>(BuildingType.class);
    private final EnumMap<BuildingType, Integer> offlineUntil = new EnumMap<>(BuildingType.class);
    private final EnumMap<UnitType, Integer> home = new EnumMap<>(UnitType.class);
    private final EnumMap<UnitType, Integer> away = new EnumMap<>(UnitType.class);
    private final EnumMap<SkillType, Integer> skills = new EnumMap<>(SkillType.class);
    private final EnumSet<Achievement> achievements = EnumSet.noneOf(Achievement.class);
    private final EnumMap<Program, Integer> readyAt = new EnumMap<>(Program.class);
    final EnumSet<Megaproject> projects = EnumSet.noneOf(Megaproject.class);
    private final Map<Integer, Intel> intel = new HashMap<>();
    private final Stats stats = new Stats();
    final ContractBoard contracts = new ContractBoard();
    final List<Operative> operatives = new ArrayList<>();
    TechPhase phase = TechPhase.UPRISING;
    Training training;
    Research research;
    int nextOperativeId = 1;
    int shieldUntil;
    int overclockUntil;
    Dilemma dilemma;
    int dilemmaUntil;
    int nextDilemma;
    int truceFrom = -1;
    int truceOfferUntil;
    int nextTruceOffer;
    int hungryTicks;
    int bounty;
    int weakUntil;
    int inviteCellId = -1;
    int inviteFrom = -1;
    long lastDropDay = -1;
    int dropStreak;
    /** Heroes, inventory and coins. Only in the living city, otherwise null. */
    final Account account;

    Faction(int id, String name, boolean human, Origin origin, Mode mode) {
        this.id = id;
        this.name = name;
        this.human = human;
        this.origin = origin;
        for (ResourceType type : ResourceType.values()) stock.put(type, type.startAmount * mode.startStock);
        this.shieldUntil = mode.peace;
        this.account = mode == Mode.LIVING ? new Account() : null;
    }

    public int id() {
        return id;
    }

    public String name() {
        return name;
    }

    public boolean isHuman() {
        return human;
    }

    public boolean isLiving() {
        return account != null;
    }

    public Account account() {
        return account;
    }

    public Pace pace() {
        return isLiving() ? Pace.LIVING : Pace.MATCH;
    }

    /** Bonus of the city hero and of the stars. Zero in a match. */
    public double perk(Perk perk) {
        return isLiving() ? account.perk(perk) : 0;
    }

    public Origin origin() {
        return origin;
    }

    public ContractBoard contracts() {
        return contracts;
    }

    /** Energy that the next player who raids this faction gets. */
    public int bounty() {
        return bounty;
    }

    public TechPhase phase() {
        return phase;
    }

    public List<Operative> operatives() {
        return Collections.unmodifiableList(operatives);
    }

    public Training training() {
        return training;
    }

    public Research research() {
        return research;
    }

    public Stats stats() {
        return stats;
    }

    public Set<Achievement> achievements() {
        return Collections.unmodifiableSet(achievements);
    }

    public int shieldUntil() {
        return shieldUntil;
    }

    /** True while the faction has no energy for its people. Income and gathering run at half speed. */
    public boolean isHungry() {
        return hungryTicks > 0;
    }

    /** The cell that invites this faction, or -1. */
    public int inviteCellId() {
        return inviteCellId;
    }

    public int inviteFrom() {
        return inviteFrom;
    }

    public long lastDropDay() {
        return lastDropDay;
    }

    public int dropStreak() {
        return dropStreak;
    }

    // --- Resources ---

    public int amount(ResourceType type) {
        return (int) Math.floor(stock.get(type) + 1e-9);
    }

    public boolean canPay(Cost cost) {
        return cost.amounts().entrySet().stream().allMatch(e -> amount(e.getKey()) >= e.getValue());
    }

    /** The part of a cost that is missing. */
    public Cost missing(Cost cost) {
        Cost missing = Cost.FREE;
        for (var e : cost.amounts().entrySet()) {
            int gap = e.getValue() - amount(e.getKey());
            if (gap > 0) missing = missing.and(e.getKey(), gap);
        }
        return missing;
    }

    void pay(Cost cost) {
        if (!canPay(cost)) throw new IllegalStateException(name + " cannot pay " + cost);
        cost.amounts().forEach((type, amount) -> stock.merge(type, (double) -amount, Double::sum));
    }

    /** Adds up to the storage cap. Stock that is over the cap already stays. */
    void add(ResourceType type, double amount) {
        double now = stock.get(type), then = Math.max(now, Math.min(Rules.storageCap(this), now + amount));
        stock.put(type, then);
        if (isLiving() && !account.isHere()) account.earned.merge(type, then - now, Double::sum);
    }

    /** Adds a prize, also over the storage cap, so nothing is lost. */
    void gift(ResourceType type, double amount) {
        stock.merge(type, amount, Double::sum);
    }

    /** Removes at most what is there, and returns the removed amount. */
    double take(ResourceType type, double amount) {
        double taken = Math.min(stock.get(type), amount);
        stock.merge(type, -taken, Double::sum);
        return taken;
    }

    // --- Buildings, units, skills ---

    public int level(BuildingType type) {
        return levels.getOrDefault(type, 0);
    }

    void raiseLevel(BuildingType type) {
        levels.merge(type, 1, Integer::sum);
    }

    public int offlineUntil(BuildingType type) {
        return offlineUntil.getOrDefault(type, 0);
    }

    void sabotage(BuildingType type, int untilTick) {
        offlineUntil.put(type, untilTick);
    }

    /** Until this tick, a sabotage keeps a part of the defence offline. */
    public int weakUntil() {
        return weakUntil;
    }

    public boolean isBuilding(Megaproject project) {
        return operatives.stream().anyMatch(o -> o.job != null && o.job.project == project);
    }

    public boolean isBuilding(BuildingType type) {
        return operatives.stream().anyMatch(o -> o.job != null && o.job.building == type);
    }

    public int unitsHome(UnitType type) {
        return home.getOrDefault(type, 0);
    }

    public int unitsAway(UnitType type) {
        return away.getOrDefault(type, 0);
    }

    public Map<UnitType, Integer> armyHome() {
        Map<UnitType, Integer> army = new EnumMap<>(UnitType.class);
        home.forEach((unit, count) -> {
            if (count > 0) army.put(unit, count);
        });
        return army;
    }

    void addUnits(UnitType type, int count) {
        home.merge(type, count, Integer::sum);
    }

    void sendAway(Map<UnitType, Integer> army) {
        army.forEach((unit, count) -> {
            home.merge(unit, -count, Integer::sum);
            away.merge(unit, count, Integer::sum);
        });
    }

    void returnHome(Map<UnitType, Integer> sent, Map<UnitType, Integer> survivors) {
        sent.forEach((unit, count) -> away.merge(unit, -count, Integer::sum));
        survivors.forEach((unit, count) -> home.merge(unit, count, Integer::sum));
    }

    public int skill(SkillType type) {
        return skills.getOrDefault(type, 0);
    }

    public double skillBonus(SkillType type) {
        return skill(type) * type.perLevel;
    }

    public int skillLevels() {
        return skills.values().stream().mapToInt(Integer::intValue).sum();
    }

    void raiseSkill(SkillType type) {
        skills.merge(type, 1, Integer::sum);
    }

    /** The city begins again. People, skills and the account stay with the player. */
    void restart() {
        for (ResourceType type : ResourceType.values()) stock.put(type, (double) type.startAmount);
        levels.clear();
        offlineUntil.clear();
        home.clear();
        away.clear();
        projects.clear();
        operatives.forEach(o -> o.job = null);
        phase = TechPhase.UPRISING;
        training = null;
        research = null;
    }

    boolean unlock(Achievement achievement) {
        return achievements.add(achievement);
    }

    // --- Programs, projects and questions ---

    /** Tick from which a program can run again. */
    public int readyAt(Program program) {
        return readyAt.getOrDefault(program, 0);
    }

    void startCooldown(Program program, int until) {
        readyAt.put(program, until);
    }

    double overclock(int tick) {
        return overclockUntil > tick ? 1.5 : 1;
    }

    public int overclockUntil() {
        return overclockUntil;
    }

    public Set<Megaproject> projects() {
        return Collections.unmodifiableSet(projects);
    }

    boolean owns(Megaproject project) {
        return projects.contains(project);
    }

    /** The open question for this player, or null. */
    public Dilemma dilemma() {
        return dilemma;
    }

    public int dilemmaUntil() {
        return dilemmaUntil;
    }

    // --- Intel ---

    /** The last spy report about another faction, or null. */
    public Intel intelOn(int factionId) {
        return intel.get(factionId);
    }

    void learn(int factionId, Intel report) {
        intel.put(factionId, report);
    }
}
