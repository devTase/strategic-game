package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Random;

/**
 * The full state of one match. {@link #advance()} moves it by one tick (one game minute) and
 * {@link #execute} runs the command of a player. It has no threads, no clock and no output:
 * the same seed and the same commands always give the same match.
 */
public final class World implements Serializable {
    private static final long serialVersionUID = -3963845741079425896L;

    private static final int LOG_SIZE = 400;
    private static final int LIVING_LOG_SIZE = 1500;
    private static final int SCORE_SAMPLE_TICKS = 30;

    final Random random;
    final List<Faction> factions = new ArrayList<>();
    final List<District> districts = District.city();
    final List<Raid> raids = new ArrayList<>();
    final List<Cell> cells = new ArrayList<>();
    final Market market = new Market();
    final EventDeck events = new EventDeck();
    final EnumMap<Megaproject, Integer> projects = new EnumMap<>(Megaproject.class);
    final List<Truce> truces = new ArrayList<>();
    final Corporation corporation;
    final Mode mode;
    /** Only in the living city, otherwise null. */
    final Season season;
    final Boss boss;
    private final Deque<LogEntry> log = new ArrayDeque<>();
    private final List<List<Integer>> scoreHistory = new ArrayList<>();
    private final int endTick;
    /** Ticks from midnight to the start of the world. */
    private int dayShift;
    private int tick;
    private int dominator = District.NEUTRAL;
    private int dominationTicks;
    private Victory victory;

    /** @param endTick last tick of the match, or 0 for a match without a time limit */
    public World(long seed, int endTick, Mode mode) {
        this.random = new Random(seed);
        this.mode = mode;
        this.corporation = new Corporation(mode);
        this.endTick = endTick;
        this.season = mode == Mode.LIVING ? new Season() : null;
        this.boss = mode == Mode.LIVING ? new Boss() : null;
    }

    /** Moves the start of the day, so that it is midnight for the player. */
    public void setTimeOfDay(int ticksSinceMidnight) {
        dayShift = Math.floorMod(ticksSinceMidnight - tick, Pace.DAY);
    }

    public int addPlayer(String name, boolean human, Origin origin) {
        if (tick > 0) throw new IllegalStateException("Players join before the match starts");
        Faction faction = new Faction(factions.size(), name, human, origin, mode);
        // Each player gets the first question at a different time.
        faction.nextDilemma = (int) (mode.eventGap * random.nextInt(120, 260));
        for (int i = 0; i < Rules.START_OPERATIVES; i++) Crew.hire(faction);
        factions.add(faction);
        scoreHistory.add(new ArrayList<>());
        return faction.id();
    }

    /** Continues the daily streak of an older match. */
    public void restoreDailyDrop(int factionId, long lastDay, int streak) {
        if (tick > 0) throw new IllegalStateException("The match has started");
        faction(factionId).lastDropDay = lastDay;
        faction(factionId).dropStreak = streak;
    }

    // --- Time ---

    public void advance() {
        if (isOver()) return;
        tick++;
        events.advance(this);
        market.advance(tick, random);
        for (Faction faction : factions) {
            Economy.advance(this, faction);
            Crew.advance(this, faction);
            Progress.advance(this, faction);
            Dilemma.advance(this, faction);
            Diplomacy.advance(this, faction);
        }
        War.advance(this);
        if (mode == Mode.LIVING) {
            season.advance(this);
            boss.advance(this);
        } else {
            corporation.advance(this);
        }
        truces.removeIf(t -> t.until() <= tick);
        if (tick % (mode == Mode.LIVING ? 6 * Pace.HOUR : SCORE_SAMPLE_TICKS) == 0) factions.forEach(f -> scoreHistory.get(f.id()).add(score(f)));
        if (mode != Mode.LIVING) checkVictory();
    }

    private void checkVictory() {
        for (Faction faction : factions) {
            if (faction.phase.isLast()) {
                end(faction.id(), Victory.Kind.ASCENSION);
                return;
            }
        }
        int holder = factions.stream().filter(f -> districtsOf(f.id()) >= Rules.DISTRICTS_TO_DOMINATE)
                .map(Faction::id).findFirst().orElse(District.NEUTRAL);
        if (holder == District.NEUTRAL || holder != dominator) dominationTicks = 0;
        if (holder != District.NEUTRAL && holder != dominator) {
            say(LogEntry.Kind.WAR, faction(holder).name() + " controls most of the city! " + Rules.DOMINATION_TICKS + " ticks to stop it.");
        }
        dominator = holder;
        if (holder != District.NEUTRAL && ++dominationTicks >= Rules.DOMINATION_TICKS) {
            end(holder, Victory.Kind.DOMINATION);
        } else if (endTick > 0 && tick >= endTick) {
            end(ranking().getFirst().id(), Victory.Kind.SCORE);
        }
    }

    private void end(int winner, Victory.Kind kind) {
        victory = new Victory(winner, kind);
        say(LogEntry.Kind.EVENT, faction(winner).name() + " " + kind.label + " and wins the match!");
    }

    // --- Commands ---

    public Result execute(int factionId, Command command) {
        if (isOver()) return Result.no("The match is over.");
        Faction f = faction(factionId);
        return switch (command) {
            case Command.Gather c -> Crew.gather(f, c);
            case Command.Recall c -> Crew.recall(f, c);
            case Command.Recruit ignored -> Crew.recruit(f);
            case Command.Build c -> Crew.build(f, c);
            case Command.Spy c -> Crew.covert(this, f, c.targetId(), false);
            case Command.Sabotage c -> Crew.covert(this, f, c.targetId(), true);
            case Command.Train c -> Progress.train(f, c);
            case Command.Learn c -> Progress.learn(f, c);
            case Command.ClaimDrop c -> Progress.claimDrop(this, f, c);
            case Command.RaidPlayer c -> War.raidPlayer(this, f, c);
            case Command.SeizeDistrict c -> War.seizeDistrict(this, f, c);
            case Command.TakeContract c -> f.contracts.take(this, f, c.index());
            case Command.PlaceBounty c -> War.placeBounty(this, f, c);
            case Command.Trade c -> Economy.trade(this, f, c);
            case Command.FoundCell c -> Diplomacy.found(this, f, c);
            case Command.Invite c -> Diplomacy.invite(this, f, c);
            case Command.AnswerInvite c -> Diplomacy.answer(this, f, c);
            case Command.LeaveCell ignored -> Diplomacy.leave(this, f);
            case Command.Donate c -> Diplomacy.donate(this, f, c);
            case Command.RunProgram c -> Program.run(this, f, c.program());
            case Command.BuildProject c -> Megaproject.start(this, f, c.project());
            case Command.AnswerDilemma c -> Dilemma.answer(this, f, c.accept());
            case Command.OfferTruce c -> Diplomacy.offerTruce(this, f, c);
            case Command.AnswerTruce c -> Diplomacy.answerTruce(this, f, c.accept());
            case Command.Fortify c -> War.fortify(this, f, c);
            case Command.Say c -> Diplomacy.say(this, f, c);
            case Command.Living c -> Living.execute(this, f, c);
        };
    }

    // --- Queries ---

    public PlayerView viewOf(int factionId) {
        return new PlayerView(this, factionId);
    }

    public int tick() {
        return tick;
    }

    /** Number of the day in the living city. */
    int day() {
        return (tick + dayShift) / Pace.DAY;
    }

    int ticksToMidnight() {
        return Pace.DAY - (tick + dayShift) % Pace.DAY;
    }

    public int endTick() {
        return endTick;
    }

    public boolean isOver() {
        return victory != null;
    }

    public Victory victory() {
        return victory;
    }

    public List<Faction> factions() {
        return Collections.unmodifiableList(factions);
    }

    public Faction faction(int id) {
        return factions.get(id);
    }

    public int score(Faction f) {
        return Rules.score(f, districtsOf(f.id()));
    }

    public List<Faction> ranking() {
        return factions.stream().sorted(Comparator.comparingInt((Faction f) -> score(f)).reversed()).toList();
    }

    public int districtsOf(int factionId) {
        return (int) districts.stream().filter(d -> d.owner == factionId).count();
    }

    int dominator() {
        return dominator;
    }

    int dominationTicksLeft() {
        return Rules.DOMINATION_TICKS - dominationTicks;
    }

    List<Integer> scoreHistory(int factionId) {
        return Collections.unmodifiableList(scoreHistory.get(factionId));
    }

    Cell cellOf(int factionId) {
        return cells.stream().filter(c -> c.members.contains(factionId)).findFirst().orElse(null);
    }

    boolean areAllies(int a, int b) {
        Cell cell = cellOf(a);
        return cell != null && cell.members.contains(b);
    }

    int truceTicks(int a, int b) {
        if (dominator == a || dominator == b) return 0;
        return truces.stream().filter(t -> t.isBetween(a, b)).mapToInt(t -> t.until() - tick).findFirst().orElse(0);
    }

    /** True if two players cannot attack each other: the same cell, or a truce. Nobody has peace with the player that controls the city. */
    boolean havePeace(int a, int b) {
        return areAllies(a, b) && dominator != a && dominator != b || truceTicks(a, b) > 0;
    }

    int cellLevel(Faction f) {
        Cell cell = cellOf(f.id());
        return cell == null ? 0 : cell.level;
    }

    double defenceOf(Faction f) {
        return fullDefenceOf(f) * (f.weakUntil > tick ? Rules.SABOTAGED_DEFENCE : 1);
    }

    /** The defence without the effect of a sabotage. */
    double fullDefenceOf(Faction f) {
        Cell cell = cellOf(f.id());
        return Rules.defencePower(f, cell == null ? 0 : cell.members.size() - 1);
    }

    double defenceOf(District district, int attackerId) {
        if (district.owner == District.NEUTRAL) return district.garrison() * Rules.overreach(districtsOf(attackerId));
        return district.garrison() * 0.6 + 25 + Rules.FORT_DEFENCE * district.fort
                + Rules.guardShare(districtsOf(district.owner)) * defenceOf(faction(district.owner));
    }

    // --- News feed ---

    void say(LogEntry.Kind kind, String text) {
        tell(LogEntry.ALL, kind, text);
    }

    void tell(int factionId, LogEntry.Kind kind, String text) {
        log.addFirst(new LogEntry(tick, kind, text, factionId));
        if (log.size() > (mode == Mode.LIVING ? LIVING_LOG_SIZE : LOG_SIZE)) log.removeLast();
    }

    /** News that a faction can see, the newest first. */
    List<LogEntry> newsFor(int factionId) {
        return log.stream().filter(e -> e.visibleTo() == LogEntry.ALL || e.visibleTo() == factionId).toList();
    }
}
