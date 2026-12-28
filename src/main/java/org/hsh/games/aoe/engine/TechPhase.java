package org.hsh.games.aoe.engine;

import java.util.EnumMap;
import java.util.Map;

/** The nine tech phases. The first player to reach EXO_REALITY wins the match. */
public enum TechPhase {
    UPRISING("Uprising"),
    AUGMENTED_STREETS("Augmented Streets"),
    NEURAL_NEXUS("Neural Nexus"),
    DRONE_DOMINION("Drone Dominion"),
    QUANTUM_DAWN("Quantum Dawn"),
    SINGULARITY_PREP("Singularity Prep"),
    POST_SINGULARITY("Post-Singularity"),
    HYPER_MESH("Hyper-Mesh"),
    EXO_REALITY("Exo-Reality");

    public final String label;

    TechPhase(String label) {
        this.label = label;
    }

    public int level() {
        return ordinal() + 1;
    }

    public boolean isLast() {
        return this == EXO_REALITY;
    }

    public TechPhase next() {
        return isLast() ? this : values()[ordinal() + 1];
    }

    /** Building levels that a player needs to leave this phase. Each phase adds one building to the list. */
    public Map<BuildingType, Integer> requirements() {
        Map<BuildingType, Integer> needed = new EnumMap<>(BuildingType.class);
        int level = level();
        needed.put(BuildingType.COMMAND_CENTER, level);
        needed.put(BuildingType.OP_BASE, level);
        if (level >= 2) needed.put(BuildingType.RESOURCE_DEPOT, level);
        if (level >= 3) needed.put(BuildingType.PROCESSING_PLANT, level);
        if (level >= 4) needed.put(BuildingType.TRAINING_FACILITY, level);
        if (level >= 5) needed.put(BuildingType.WEAPONS_RANGE, level);
        if (level >= 6) needed.put(BuildingType.TECH_FOUNDRY, level);
        if (level >= 7) needed.put(BuildingType.COMM_RELAY, level);
        if (level >= 8) needed.put(BuildingType.RESEARCH_LAB, level);
        return needed;
    }
}
