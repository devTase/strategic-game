package org.hsh.games.aoe.engine;

import java.util.function.Predicate;

/** Goals with a one-time reward. The reward grows with the phase of the player. */
public enum Achievement {
    FIRST_MODULE("First Module", "Finish 1 construction", ResourceType.ENERGY, 60, f -> f.stats().built >= 1),
    GRID_ARCHITECT("Grid Architect", "Finish 15 constructions", ResourceType.DATA, 150, f -> f.stats().built >= 15),
    MASTER_BUILDER("Master Builder", "Finish 40 constructions", ResourceType.COMPONENTS, 200, f -> f.stats().built >= 40),
    DATA_MINER("Data Miner", "Gather 1000 data", ResourceType.ENERGY, 150, f -> f.stats().gathered(ResourceType.DATA) >= 1000),
    POWER_GRID("Power Grid", "Gather 2000 energy", ResourceType.DATA, 150, f -> f.stats().gathered(ResourceType.ENERGY) >= 2000),
    DEEP_VEIN("Deep Vein", "Gather 100 nanomaterials", ResourceType.CIRCUITS, 60, f -> f.stats().gathered(ResourceType.NANOMATERIALS) >= 100),
    FULL_CREW("Full Crew", "Have 6 operatives", ResourceType.ENERGY, 120, f -> f.operatives().size() >= 6),
    NETWORK("The Network", "Have 10 operatives", ResourceType.DATA, 250, f -> f.operatives().size() >= 10),
    FIRST_BLOOD("First Blood", "Win a raid", ResourceType.COMPONENTS, 60, f -> f.stats().raidsWon >= 1),
    WARLORD("Warlord", "Win 10 raids", ResourceType.NANOMATERIALS, 60, f -> f.stats().raidsWon >= 10),
    FIREWALL("Firewall", "Repel 3 raids", ResourceType.CIRCUITS, 60, f -> f.stats().raidsRepelled >= 3),
    LANDLORD("Street Landlord", "Control 3 districts at once", ResourceType.COMPONENTS, 120, f -> f.stats().districtsHeld >= 3),
    GHOST("Ghost in the Wire", "Complete 5 spy missions", ResourceType.DATA, 200, f -> f.stats().spySuccesses >= 5),
    BROKER("Broker", "Sell goods worth 10000 on the market", ResourceType.CIRCUITS, 80, f -> f.stats().tradedValue >= 10_000),
    SAVANT("Savant", "Learn 8 skill levels", ResourceType.DATA, 300, f -> f.skillLevels() >= 8),
    TRUSTED("Trusted Hand", "Complete 5 contracts", ResourceType.COMPONENTS, 150, f -> f.stats().contracts >= 5),
    BOUNTY_BAIT("Most Wanted", "Have a bounty of 500 on your head", ResourceType.DATA, 200, f -> f.bounty() >= 500),
    LANDMARK("Landmark", "Finish a megaproject", ResourceType.CIRCUITS, 150, f -> !f.projects().isEmpty()),
    CORPO_KILLER("Corpo Killer", "Beat 2 corporate strikes", ResourceType.COMPONENTS, 200, f -> f.stats().strikesRepelled >= 2),
    SCRIPT_KIDDIE("Script Kiddie", "Run 5 programs", ResourceType.ENERGY, 200, f -> f.stats().programs >= 5),
    QUANTUM_LEAP("Quantum Leap", "Reach Quantum Dawn", ResourceType.QUANTUM_ENERGY, 15, f -> f.phase().level() >= 5);

    public final String label;
    public final String goal;
    public final ResourceType reward;
    public final int amount;
    final Predicate<Faction> reached;

    Achievement(String label, String goal, ResourceType reward, int amount, Predicate<Faction> reached) {
        this.label = label;
        this.goal = goal;
        this.reward = reward;
        this.amount = amount;
        this.reached = reached;
    }
}
