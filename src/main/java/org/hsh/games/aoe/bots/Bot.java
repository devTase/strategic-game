package org.hsh.games.aoe.bots;

import org.hsh.games.aoe.engine.BuildingType;
import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Contract;
import org.hsh.games.aoe.engine.Cost;
import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.Intel;
import org.hsh.games.aoe.engine.Job;
import org.hsh.games.aoe.engine.Megaproject;
import org.hsh.games.aoe.engine.Operative;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.Program;
import org.hsh.games.aoe.engine.ResourceType;
import org.hsh.games.aoe.engine.Rules;
import org.hsh.games.aoe.engine.SkillType;
import org.hsh.games.aoe.engine.UnitType;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/**
 * A computer player. It reads a {@link PlayerView} and sends commands, like the console does.
 * Each decision looks at one need after the other: people, buildings, trade, army, spies, war, friends.
 */
public final class Bot implements Serializable {
    private static final long serialVersionUID = -4978810605588503636L;

    private static final int CHAT_GAP = 90;
    private static final int SPY_GAP = 60;

    private final int factionId;
    private final Personality personality;
    private final Difficulty difficulty;
    private final Random random;
    private final Map<String, Integer> grudges = new HashMap<>();
    private final Set<Integer> invited = new HashSet<>();
    private int nextTurn;
    private int nextChat;
    private int nextSpy;
    private int lastNewsTick;
    /** Only in the living city, otherwise null. */
    private OnlineLife life;

    public Bot(int factionId, Personality personality, Difficulty difficulty, long seed) {
        this.factionId = factionId;
        this.personality = personality;
        this.difficulty = difficulty;
        this.random = new Random(seed);
        this.nextTurn = 1 + this.random.nextInt(difficulty.thinkTicks);
    }

    public int factionId() {
        return factionId;
    }

    public Personality personality() {
        return personality;
    }

    public Difficulty difficulty() {
        return difficulty;
    }

    /** Called on each tick. The bot acts only when its time to think has passed. */
    public void act(PlayerView view) {
        if (view.me().isLiving()) {
            visit(view);
            return;
        }
        if (view.tick() < nextTurn) return;
        nextTurn = view.tick() + Math.max(1, difficulty.thinkTicks / 2 + random.nextInt(difficulty.thinkTicks));
        readNews(view);
        if (random.nextDouble() < difficulty.distraction) return;

        takeContract(view);
        answer(view);
        Cost goal = develop(view);
        assignCrew(view, goal);
        runPrograms(view, goal);
        trade(view, goal);
        learn(view, goal);
        train(view, goal);
        spy(view);
        placeBounty(view);
        fight(view);
        fortify(view, goal);
        makeTruce(view);
        socialize(view, goal);
    }

    private void visit(PlayerView view) {
        if (life == null) life = new OnlineLife(new Random(random.nextLong()));
        if (!life.isTurn(view)) return;
        int since = lastNewsTick;
        readNews(view);
        life.collect(view);
        life.trainHeroes(view);
        answer(view);
        life.answerSwap(view);
        Cost goal = develop(view);
        life.build(view, wishList(view.me()));
        runPrograms(view, goal);
        trade(view, goal);
        learn(view, goal);
        train(view, goal);
        spy(view);
        life.march(view, personality.aggression, difficulty.caution);
        fortify(view, goal);
        makeTruce(view);
        socialize(view, goal);
        life.offerSwap(view);
        life.talk(view, since);
    }

    // --- Memory and talk ---

    /** Learns who attacked from the public feed, as a person does. */
    private void readNews(PlayerView view) {
        String me = view.me().name();
        for (var entry : view.news()) {
            if (entry.tick() <= lastNewsTick) break;
            for (var rival : view.rivals()) {
                if (entry.text().startsWith(rival.name() + " raids " + me)
                        || entry.text().contains("an army of " + rival.name())
                        || entry.text().contains("an agent of " + rival.name())) {
                    int grudge = grudges.merge(rival.name(), 1, Integer::sum);
                    if (grudge <= 3) talk(view, personality.threats);
                }
            }
        }
        lastNewsTick = view.tick();
        if (random.nextInt(60) == 0) grudges.replaceAll((name, value) -> Math.max(0, value - 1));
    }

    private void talk(PlayerView view, List<String> lines) {
        if (view.tick() < nextChat) return;
        nextChat = view.tick() + CHAT_GAP + random.nextInt(CHAT_GAP);
        view.execute(new Command.Say(lines.get(random.nextInt(lines.size()))));
    }

    // --- Contracts ---

    /** Takes the best offer that fits the style. */
    private void takeContract(PlayerView view) {
        var board = view.me().contracts();
        if (board.active() != null || board.offers().isEmpty()) return;
        int best = 0;
        for (int i = 1; i < board.offers().size(); i++) {
            if (appeal(board.offers().get(i)) > appeal(board.offers().get(best))) best = i;
        }
        view.execute(new Command.TakeContract(best));
    }

    private double appeal(Contract offer) {
        return offer.reward().value() * switch (offer.kind()) {
            case BUILD -> 1.0;
            case GATHER -> 0.8;
            case TRAIN -> personality.army;
            case SEIZE, RAID -> personality.aggression * 0.8;
            case SPY -> Math.min(1, personality.curiosity * 0.7);
            case SELL -> personality == Personality.BROKER ? 0.8 : 0.3;
        };
    }

    private static boolean hasContract(PlayerView view, Contract.Kind kind) {
        Contract active = view.me().contracts().active();
        return active != null && active.kind() == kind;
    }

    // --- Economy ---

    /** Builds what it can, and returns the cost of the next thing that it saves for. */
    private Cost develop(PlayerView view) {
        Faction me = view.me();
        if (me.operatives().size() < Rules.operativeSlots(me) && me.canPay(Rules.recruitCost(me))) {
            view.execute(new Command.Recruit());
        }
        Cost goal = Cost.FREE;
        Megaproject dream = dream(view);
        boolean isSaving = dream != null && !view.execute(new Command.BuildProject(dream)).ok();
        if (isSaving) goal = dream.cost(me);
        for (BuildingType type : wishList(me)) {
            // While it saves for a megaproject, it only builds what it can pay on top.
            if (isSaving && !leaves(me, Rules.buildCost(me, type), goal)) continue;
            if (view.execute(new Command.Build(type)).ok()) continue;
            if (goal == Cost.FREE && !me.isBuilding(type)) goal = Rules.buildCost(me, type);
        }
        return goal;
    }

    /** The megaproject that this bot wants now, or null. Each style has a favourite one and waits for the others. */
    private Megaproject dream(PlayerView view) {
        Faction me = view.me();
        for (Megaproject project : Megaproject.values()) {
            int patience = project == personality.dream ? 0 : 1;
            if (me.phase().level() < project.unlockPhase + patience || view.ownerOf(project) != null) continue;
            if (!me.isBuilding(project)) return project;
        }
        return null;
    }

    private static boolean leaves(Faction me, Cost cost, Cost goal) {
        return cost.amounts().entrySet().stream().allMatch(e -> me.amount(e.getKey()) - e.getValue() >= goal.get(e.getKey()));
    }

    private List<BuildingType> wishList(Faction me) {
        List<BuildingType> wishes = new ArrayList<>();
        me.phase().requirements().entrySet().stream()
                .filter(e -> me.level(e.getKey()) < e.getValue())
                .sorted(Comparator.comparingInt(e -> me.level(e.getKey())))
                .forEach(e -> wishes.add(e.getKey()));
        int phase = me.phase().level();
        for (BuildingType type : personality.buildings) if (me.level(type) < phase) wishes.add(type);
        if (me.level(BuildingType.TACTICAL_CENTER) < Math.min(phase, 5)) wishes.add(BuildingType.TACTICAL_CENTER);
        if (me.level(BuildingType.TRADE_HUB) < 1) wishes.add(BuildingType.TRADE_HUB);
        for (BuildingType type : BuildingType.values()) if (me.level(type) < phase - 1) wishes.add(type);
        return wishes.stream().distinct()
                .filter(type -> type.unlockPhase <= phase && me.level(type) < Rules.levelCap(me, type))
                .toList();
    }

    /** Spreads the crew over the resources, the most urgent first. */
    private void assignCrew(PlayerView view, Cost goal) {
        Faction me = view.me();
        Map<ResourceType, Double> need = new EnumMap<>(ResourceType.class);
        for (ResourceType type : ResourceType.values()) {
            if (type.unlockPhase > me.phase().level()) continue;
            double wanted = Math.min(Rules.storageCap(me), goal.get(type) * 1.3 + reserve(me, type));
            double gap = Math.max(0, wanted - me.amount(type) - 40 * view.netPerTick(type));
            if (hasContract(view, Contract.Kind.GATHER) && me.contracts().active().resource() == type) {
                gap += me.contracts().active().amount() - me.contracts().progress(me);
            }
            need.put(type, gap / averageHaul(me, type));
        }
        for (Operative operative : me.operatives()) {
            ResourceType best = need.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
            ResourceType now = operative.standingOrder();
            // Changing an order loses the work in progress, so stay when the need is almost the same.
            if (now != null && need.getOrDefault(now, 0.0) >= need.get(best) * 0.7 && need.get(now) > 0) best = now;
            if (now != best) view.execute(new Command.Gather(operative.id(), best));
            need.compute(best, (type, trips) -> trips * 0.55);
        }
    }

    private static double averageHaul(Faction me, ResourceType type) {
        return (type.minYield + type.maxYield) / 2.0 * Rules.gatherFactor(me) * 12 / type.gatherTicks;
    }

    private static double reserve(Faction me, ResourceType type) {
        int phase = me.phase().level();
        return switch (type) {
            case ENERGY -> 120 + 60 * phase;
            case DATA -> 80 + 40 * phase;
            case COMPONENTS -> 40 * phase;
            case CIRCUITS -> 15 * phase;
            default -> 4 * phase;
        };
    }

    private void trade(PlayerView view, Cost goal) {
        Faction me = view.me();
        if (me.level(BuildingType.TRADE_HUB) == 0) return;
        Cost missing = me.missing(goal);
        ResourceType buy = missing.amounts().entrySet().stream()
                .filter(e -> e.getKey().unlockPhase <= me.phase().level())
                .max(Comparator.comparingInt(e -> e.getKey().baseValue * e.getValue()))
                .map(Map.Entry::getKey).orElse(null);
        if (buy == null) return;
        int cap = Rules.storageCap(me);
        for (ResourceType sell : ResourceType.values()) {
            double spare = me.amount(sell) - goal.get(sell) - reserve(me, sell);
            if (sell != buy && spare > cap * (personality == Personality.BROKER ? 0.15 : 0.20)) {
                view.execute(new Command.Trade(sell, (int) (spare / 2), buy));
                return;
            }
        }
    }

    private void learn(PlayerView view, Cost goal) {
        Faction me = view.me();
        if (me.research() != null) return;
        for (SkillType skill : personality.skills) {
            if (me.skill(skill) < Rules.skillCap(me) && affordable(me, Rules.skillCost(me, skill), goal)) {
                view.execute(new Command.Learn(skill));
                return;
            }
        }
    }

    /** True if the bot can pay and still has a part of its building goal. */
    private boolean affordable(Faction me, Cost cost, Cost goal) {
        double keep = 1 - personality.army * 0.7;
        return cost.amounts().entrySet().stream()
                .allMatch(e -> me.amount(e.getKey()) - e.getValue() >= goal.get(e.getKey()) * keep);
    }

    // --- Programs and questions ---

    private void runPrograms(PlayerView view, Cost goal) {
        Faction me = view.me();
        for (Program program : Program.values()) {
            if (program.unlockPhase > me.phase().level() || me.readyAt(program) > view.tick()) continue;
            boolean useful = switch (program) {
                case OVERCLOCK -> leaves(me, Rules.programCost(me, program), goal) || random.nextInt(4) == 0;
                case EMP -> !view.threats().isEmpty();
                case SMOKESCREEN -> view.threats().stream().anyMatch(t -> t.againstBase()
                        && t.ticks() < me.pace().effect && (t.power() < 0 || t.power() > view.defence())) && personality != Personality.WARLORD;
                case BLITZ -> view.myRaids().stream().anyMatch(r -> !r.isReturning() && r.remaining() > 20);
                case OVERTIME -> me.operatives().stream().filter(o -> isLong(o.job())).count() >= 2;
            };
            if (useful) view.execute(new Command.RunProgram(program));
        }
    }

    private static boolean isLong(Job job) {
        return job != null && (job.kind == Job.Kind.BUILD || job.kind == Job.Kind.PROJECT) && job.remaining() > 20;
    }

    private void answer(PlayerView view) {
        if (view.me().dilemma() != null) view.execute(new Command.AnswerDilemma(random.nextDouble() < 0.65));
        int from = view.truceOfferFrom();
        if (from < 0) return;
        int hate = grudges.getOrDefault(view.nameOf(from), 0);
        view.execute(new Command.AnswerTruce(hate <= 2 && random.nextDouble() > personality.aggression * 0.8));
    }

    // --- War ---

    private void train(PlayerView view, Cost goal) {
        Faction me = view.me();
        int wanted = (int) (Rules.armyRoom(me) * personality.army) - Rules.armyRoomUsed(me);
        if (me.training() != null || wanted <= 0) return;
        List<UnitType> choices = new ArrayList<>(List.of(personality.favourite));
        int guards = me.unitsHome(UnitType.SENTINEL);
        if (guards < Rules.armyRoom(me) * 0.2 && random.nextInt(2) == 0) choices.addFirst(UnitType.SENTINEL);
        else choices.remove(UnitType.SENTINEL);
        if (choices.isEmpty() || choices.getFirst() != UnitType.SENTINEL) choices.addFirst(UnitType.CYBORG);
        else if (random.nextBoolean()) choices.addFirst(UnitType.TURRET);
        choices.add(UnitType.MECH);
        choices.add(UnitType.DRONE);
        choices.add(UnitType.RUNNER);
        for (UnitType unit : choices) {
            for (int count = Math.min(12, wanted / unit.room); count > 0; count /= 2) {
                if (affordable(me, Rules.unitCost(me, unit).times(count), goal)
                        && view.execute(new Command.Train(unit, count)).ok()) return;
            }
        }
    }

    private void spy(PlayerView view) {
        if (view.me().phase().level() < Rules.SPY_PHASE || view.tick() < nextSpy) return;
        nextSpy = view.tick() + (int) (SPY_GAP / personality.curiosity) + random.nextInt(SPY_GAP);
        if (hasContract(view, Contract.Kind.SPY)) nextSpy = view.tick() + SPY_GAP / 2;
        boolean busy = view.me().operatives().stream().anyMatch(o -> !o.isAvailable() && o.job().target >= 0);
        if (busy) return;
        pickVictim(view).ifPresent(rival -> {
            Intel report = view.intelOn(rival.id());
            boolean old = report == null || personality == Personality.GHOST && view.tick() - report.tick() > view.me().pace().secrets;
            if (old || personality.aggression > 0.8 && random.nextInt(3) > 0) view.execute(new Command.Spy(rival.id()));
            else if (personality == Personality.GHOST || grudge(rival) > 2) view.execute(new Command.Sabotage(rival.id()));
        });
    }

    private Optional<PlayerView.Rival> pickVictim(PlayerView view) {
        return view.rivals().stream().filter(r -> !r.ally() && r.truceTicks() == 0 && r.shieldTicks() < 60)
                .max(Comparator.comparingDouble(r -> grudge(r) * 60 + r.bounty() * 0.3 + r.score() * 0.2 + random.nextInt(120)));
    }

    private int grudge(PlayerView.Rival rival) {
        return grudges.getOrDefault(rival.name(), 0);
    }

    /** Pays others to attack an enemy that is stronger or that attacked this bot. */
    private void placeBounty(PlayerView view) {
        Faction me = view.me();
        if (me.amount(ResourceType.ENERGY) < Rules.bountyStep(me) * 4 + reserve(me, ResourceType.ENERGY)) return;
        if (random.nextInt(Math.max(1, 300 / difficulty.thinkTicks)) > 0) return;
        view.rivals().stream()
                .filter(r -> !r.ally() && r.bounty() < Rules.bountyStep(me) * 3 && grudge(r) >= 2)
                .max(Comparator.comparingInt(this::grudge))
                .ifPresent(r -> view.execute(new Command.PlaceBounty(r.id())));
    }

    private void fight(PlayerView view) {
        Map<UnitType, Integer> army = view.me().armyHome();
        // Someone comes: keep the army at home.
        if (army.isEmpty() || !view.threats().isEmpty()) return;
        army.remove(UnitType.SENTINEL);
        army.remove(UnitType.TURRET);
        double power = Rules.attackPower(view.me(), army);
        if (army.isEmpty()) return;
        if (random.nextDouble() < personality.aggression && raid(view, army, power)) return;
        view.places().stream()
                .filter(p -> !p.mine() && !p.peace() && power > p.defence() * (isUrgent(view, p) ? 1.05 : difficulty.caution))
                .filter(p -> view.myRaids().stream().noneMatch(r -> r.targetDistrict() == p.district().id()))
                .max(Comparator.comparingDouble(p -> prize(view, p)))
                .ifPresent(p -> view.execute(new Command.SeizeDistrict(p.district().id(), army)));
    }

    /** Value of a district. To stop a player that dominates the city comes first, and then one that is near to it. */
    private double prize(PlayerView view, PlayerView.Place place) {
        double income = place.district().perTick() * place.district().resource().baseValue;
        return income + (isUrgent(view, place) ? 100 : isLeader(view, place) ? 40 : 2 * grudges.getOrDefault(place.owner(), 0));
    }

    private static boolean isUrgent(PlayerView view, PlayerView.Place place) {
        return !place.owner().isEmpty() && place.owner().equals(view.dominator());
    }

    private static boolean isLeader(PlayerView view, PlayerView.Place place) {
        return view.rivals().stream().anyMatch(r -> r.id() == place.district().owner() && r.districts() >= Rules.DISTRICTS_TO_DOMINATE - 2);
    }

    private boolean raid(PlayerView view, Map<UnitType, Integer> army, double power) {
        for (var rival : view.rivals()) {
            Intel intel = view.intelOn(rival.id());
            // An old report is not reliable: the rival has more units now.
            if (intel == null || view.tick() - intel.tick() > 200 || rival.ally() || rival.truceTicks() > 0 || rival.shieldTicks() > 0) continue;
            boolean worthIt = intel.lootValue(100) > 300 || grudge(rival) > 0 || rival.bounty() > 0
                    || hasContract(view, Contract.Kind.RAID) || personality == Personality.WARLORD;
            if (worthIt && power > view.expectedDefence(rival) * difficulty.caution
                    && view.execute(new Command.RaidPlayer(rival.id(), army)).ok()) {
                talk(view, personality.taunts);
                return true;
            }
        }
        return false;
    }

    private void fortify(PlayerView view, Cost goal) {
        if (random.nextInt(6) > 0) return;
        Faction me = view.me();
        view.places().stream()
                .filter(p -> p.mine() && p.district().fort() < Rules.MAX_FORT && leaves(me, Rules.fortCost(me, p.district()).times(2), goal))
                .max(Comparator.comparingDouble(p -> prize(view, p)))
                .ifPresent(p -> view.execute(new Command.Fortify(p.district().id())));
    }

    // --- Friends ---

    /** Asks the worst enemy for a pause. A warlord never asks. */
    private void makeTruce(PlayerView view) {
        if (personality == Personality.WARLORD || random.nextInt(8) > 0) return;
        view.rivals().stream()
                .filter(r -> !r.ally() && r.truceTicks() == 0 && grudge(r) >= 2 && r.score() > view.score() * 0.95)
                .max(Comparator.comparingInt(this::grudge))
                .ifPresent(r -> view.execute(new Command.OfferTruce(r.id())));
    }

    private void socialize(PlayerView view, Cost goal) {
        Faction me = view.me();
        if (view.invitation() != null) {
            int hate = grudges.getOrDefault(view.nameOf(me.inviteFrom()), 0);
            view.execute(new Command.AnswerInvite(hate == 0 && random.nextDouble() < personality.sociability + 0.2));
            return;
        }
        if (view.cell() == null) {
            boolean wantsCell = me.phase().level() >= 3 && random.nextDouble() < personality.sociability * 0.02;
            if (wantsCell) view.execute(new Command.FoundCell(me.name().split("[-_ ]")[0] + " Net"));
            return;
        }
        if (view.cell().leader() == factionId && view.cell().members().size() < view.cellRoom()) {
            view.rivals().stream()
                    .filter(r -> r.cell().isEmpty() && grudge(r) == 0 && !invited.contains(r.id()))
                    .findAny().ifPresent(r -> {
                        if (view.execute(new Command.Invite(r.id())).ok()) invited.add(r.id());
                    });
        }
        donate(view, goal);
    }

    /** Gives stock that the next building does not need. A bot alone in its cell keeps everything. */
    private void donate(PlayerView view, Cost goal) {
        Faction me = view.me();
        if (view.cell().members().size() < 2 || view.cell().level() >= Rules.CELL_MAX_LEVEL) return;
        if (random.nextDouble() > personality.sociability * 0.15) return;
        for (ResourceType type : ResourceType.values()) {
            double spare = me.amount(type) - goal.get(type) - reserve(me, type);
            if (spare > Rules.storageCap(me) * 0.08) {
                view.execute(new Command.Donate(type, (int) (spare / 2)));
                return;
            }
        }
    }
}
