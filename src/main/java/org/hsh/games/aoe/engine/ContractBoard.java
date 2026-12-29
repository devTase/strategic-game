package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The contracts of one player: some offers, which change from time to time, and one that is active. */
public final class ContractBoard implements Serializable {
    private static final long serialVersionUID = 250137101729250987L;

    public static final int OFFERS = 3;
    public static final int TIME_LIMIT = 240;
    private static final int FIRST = 30;
    private static final int NEW_OFFERS = 180;

    private final List<Contract> offers = new ArrayList<>();
    private Contract active;
    private int startCount;
    private int deadline;
    private int nextOffers = FIRST;

    public List<Contract> offers() {
        return Collections.unmodifiableList(offers);
    }

    /** The contract that the player works on, or null. */
    public Contract active() {
        return active;
    }

    /** Tick when the active contract fails. */
    public int deadline() {
        return deadline;
    }

    /** Tick when the offers change. */
    public int nextOffers() {
        return nextOffers;
    }

    public int progress(Faction f) {
        return active == null ? 0 : Math.min(active.amount(), active.counter(f) - startCount);
    }

    Result take(World world, Faction f, int index) {
        if (active != null) return Result.no("Finish your contract first.");
        if (index < 0 || index >= offers.size()) return Result.no("Choose a contract.");
        active = offers.remove(index);
        startCount = active.counter(f);
        deadline = world.tick() + TIME_LIMIT;
        return Result.ok("Contract: " + active.goal() + ".");
    }

    void advance(World world, Faction f) {
        if (active != null && progress(f) >= active.amount()) {
            Cost reward = active.reward();
            reward.amounts().forEach(f::add);
            f.stats().contracts++;
            world.tell(f.id(), LogEntry.Kind.GOOD, "Contract done: " + active.goal() + " (+" + reward + ").");
            active = null;
        } else if (active != null && world.tick() >= deadline) {
            world.tell(f.id(), LogEntry.Kind.BAD, "Contract failed: " + active.goal() + ".");
            active = null;
        }
        if (world.tick() < nextOffers) return;
        nextOffers = world.tick() + NEW_OFFERS;
        offers.clear();
        List<Contract.Kind> kinds = open(world, f);
        Collections.shuffle(kinds, world.random);
        for (Contract.Kind kind : kinds.subList(0, Math.min(OFFERS, kinds.size()))) offers.add(draw(kind, f, world.random));
    }

    /** Only jobs that the player can do now. */
    private static List<Contract.Kind> open(World world, Faction f) {
        List<Contract.Kind> kinds = new ArrayList<>(List.of(Contract.Kind.GATHER, Contract.Kind.BUILD));
        boolean army = f.level(BuildingType.TRAINING_FACILITY) > 0;
        if (army) kinds.add(Contract.Kind.TRAIN);
        if (army) kinds.add(Contract.Kind.SEIZE);
        if (army && world.tick() >= world.mode.peace) kinds.add(Contract.Kind.RAID);
        if (f.phase.level() >= Rules.SPY_PHASE) kinds.add(Contract.Kind.SPY);
        if (f.level(BuildingType.TRADE_HUB) > 0) kinds.add(Contract.Kind.SELL);
        return kinds;
    }

    private static Contract draw(Contract.Kind kind, Faction f, Random random) {
        int phase = f.phase.level();
        ResourceType[] known = List.of(ResourceType.values()).stream().filter(r -> r.unlockPhase <= phase).toArray(ResourceType[]::new);
        ResourceType resource = kind == Contract.Kind.GATHER ? known[random.nextInt(known.length)] : null;
        int amount = switch (kind) {
            case GATHER -> Rules.contractHaul(f, resource);
            case BUILD -> 2 + random.nextInt(2);
            case TRAIN -> 3 + phase;
            case SPY -> 1 + random.nextInt(2);
            case SELL -> 400 * phase;
            case SEIZE, RAID -> 1;
        };
        // The best resources pay half of the time, so that a contract helps with the next building.
        ResourceType pay = known[random.nextBoolean() ? known.length - 1 : random.nextInt(known.length)];
        if (pay == resource) pay = known[(pay.ordinal() + 1) % known.length];
        int reward = (int) Math.max(1, Rules.contractValue(f, kind) * (0.85 + 0.3 * random.nextDouble()) / pay.baseValue);
        return new Contract(kind, resource, amount, Cost.of(pay, reward));
    }
}
