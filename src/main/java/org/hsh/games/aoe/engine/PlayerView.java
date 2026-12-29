package org.hsh.games.aoe.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * What one player can see and do. The console and the bots get only this object, never the
 * {@link World}. So a bot cannot see more than a person: it needs a spy to know a rival's army.
 */
public final class PlayerView {
    /** Public facts about another player. */
    public record Rival(int id, String name, boolean human, TechPhase phase, int score, int districts,
                        String cell, boolean ally, int shieldTicks, int weakTicks, int truceTicks, Origin origin, int bounty) {
    }

    /** An army that comes for this player. The size of a player's army is unknown (-1). */
    public record Threat(String attacker, String place, int ticks, int power, boolean againstBase) {
    }

    /** One district with the defence that this player meets there. */
    public record Place(District district, String owner, boolean mine, boolean peace, int defence) {
    }

    private final World world;
    private final int id;

    PlayerView(World world, int id) {
        this.world = world;
        this.id = id;
    }

    public Result execute(Command command) {
        return world.execute(id, command);
    }

    // --- Me ---

    public Faction me() {
        return world.faction(id);
    }

    public int score() {
        return world.score(me());
    }

    public int districtCount() {
        return world.districtsOf(id);
    }

    public int defence() {
        return (int) world.defenceOf(me());
    }

    /** Income from buildings and districts, minus the energy that the base uses. */
    public double netPerTick(ResourceType type) {
        double income = Economy.incomePerTick(world, me(), type);
        return type == ResourceType.ENERGY ? income - Rules.upkeepPerTick(me()) : income;
    }

    /** Average result of the standing orders of the crew. */
    public double gatherPerTick(ResourceType type) {
        long crew = me().operatives().stream().filter(o -> o.standingOrder() == type).count();
        return crew * (type.minYield + type.maxYield) / 2.0 * Rules.gatherFactor(me()) * world.mode.gathering * me().overclock(world.tick()) / type.gatherTicks;
    }

    public List<Raid> myRaids() {
        return world.raids.stream().filter(r -> r.attacker() == id).toList();
    }

    public List<Threat> threats() {
        List<Threat> threats = new ArrayList<>();
        for (Raid r : world.raids) {
            if (r.isReturning() || !War.isAgainst(world, r, id)) continue;
            boolean base = r.targetFaction() == id;
            threats.add(new Threat(world.faction(r.attacker()).name(),
                    base ? "your base" : world.districts.get(r.targetDistrict()).name(), r.remaining(), -1, base));
        }
        if (world.corporation.attacks(id)) {
            threats.add(new Threat(Corporation.NAME, "your base", world.corporation.ticksLeft(world), world.corporation.power(), true));
        }
        return threats;
    }

    // --- The others ---

    /** All players in order of score, this player included. */
    public List<Rival> ranking() {
        return world.ranking().stream().map(this::describe).toList();
    }

    public List<Rival> rivals() {
        return ranking().stream().filter(r -> r.id() != id).toList();
    }

    public String nameOf(int factionId) {
        return world.faction(factionId).name();
    }

    private Rival describe(Faction f) {
        Cell cell = world.cellOf(f.id());
        return new Rival(f.id(), f.name(), f.isHuman(), f.phase(), world.score(f), world.districtsOf(f.id()),
                cell == null ? "" : cell.name(), world.areAllies(id, f.id()) && f.id() != id,
                Math.max(0, f.shieldUntil() - world.tick()), Math.max(0, f.weakUntil() - world.tick()), world.truceTicks(id, f.id()), f.origin(), f.bounty());
    }

    /** The last spy report about a rival, or null if there is none or it is too old. */
    public Intel intelOn(int factionId) {
        Intel intel = me().intelOn(factionId);
        return intel == null || world.tick() - intel.tick() > Rules.INTEL_TICKS ? null : intel;
    }

    /** Defence that my army meets at a rival if it leaves now, or -1 without a report. */
    public int expectedDefence(Rival rival) {
        Intel intel = intelOn(rival.id());
        if (intel == null) return -1;
        return (int) (intel.defence() * (rival.weakTicks() >= Rules.raidTicks(me()) ? Rules.SABOTAGED_DEFENCE : 1));
    }

    public List<Integer> scoreHistory(int factionId) {
        return world.scoreHistory(factionId);
    }

    // --- The city ---

    public int tick() {
        return world.tick();
    }

    public int endTick() {
        return world.endTick();
    }

    public Victory victory() {
        return world.victory();
    }

    public List<Place> places() {
        return world.districts.stream().map(d -> new Place(d,
                d.owner() == District.NEUTRAL ? "" : world.faction(d.owner()).name(),
                d.owner() == id, d.owner() != District.NEUTRAL && d.owner() != id && world.havePeace(id, d.owner()),
                (int) world.defenceOf(d, id))).toList();
    }

    /** Name of the owner of a megaproject, or null. */
    public String ownerOf(Megaproject project) {
        Integer owner = world.projects.get(project);
        return owner == null ? null : nameOf(owner);
    }

    public Mode mode() {
        return world.mode;
    }

    /** The player who offers me a truce, or -1. */
    public int truceOfferFrom() {
        return me().truceFrom;
    }

    public int truceOfferTicks() {
        return me().truceOfferUntil - world.tick();
    }

    /** Name of the player that is close to a domination victory, or null. */
    public String dominator() {
        return world.dominator() == District.NEUTRAL ? null : world.faction(world.dominator()).name();
    }

    public int dominationTicksLeft() {
        return world.dominationTicksLeft();
    }

    public Market market() {
        return world.market;
    }

    /** The event that is active now, or null. */
    public WorldEvent event() {
        return world.events.active();
    }

    public int eventTicksLeft() {
        return Math.max(0, world.events.endsAt() - world.tick());
    }

    /** My cell, or null. */
    public Cell cell() {
        return world.cellOf(id);
    }

    public int cellRoom() {
        return Diplomacy.maxMembers(world);
    }

    /** Name of the cell that invites me, or null. */
    public String invitation() {
        return world.cells.stream().filter(c -> c.id() == me().inviteCellId()).map(Cell::name).findFirst().orElse(null);
    }

    public List<LogEntry> news() {
        return world.newsFor(id);
    }
}
