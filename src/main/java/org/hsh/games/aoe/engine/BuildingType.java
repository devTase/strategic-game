package org.hsh.games.aoe.engine;

import static org.hsh.games.aoe.engine.ResourceType.*;

/**
 * Buildings. {@code baseCost} is the price of level 1; {@link Rules#buildCost} gives the price of the others.
 * A base cost may only use resources that the player can gather in {@code unlockPhase} (see RulesTest).
 */
public enum BuildingType {
    COMMAND_CENTER("Command Center", 1, 10, 12, Cost.of(ENERGY, 80).and(DATA, 60), "Small energy and data income, base defence"),
    OP_BASE("Operations Base", 1, 10, 10, Cost.of(ENERGY, 60).and(DATA, 40), "+1 operative slot per level"),
    RESOURCE_DEPOT("Resource Depot", 1, 10, 10, Cost.of(ENERGY, 50).and(DATA, 40), "Energy income, storage, raid-safe stock"),
    PROCESSING_PLANT("Processing Plant", 1, 10, 10, Cost.of(ENERGY, 70).and(DATA, 30), "Data income"),
    TACTICAL_CENTER("Tactical Center", 1, 5, 15, Cost.of(ENERGY, 80).and(DATA, 80), "Unlocks skills up to its level"),
    TRAINING_FACILITY("Training Facility", 2, 10, 16, Cost.of(ENERGY, 90).and(DATA, 60).and(COMPONENTS, 40), "Runners, Sentinels (L2), Flak Turrets (L5), +8 army room"),
    WEAPONS_RANGE("Weapons Range", 2, 10, 16, Cost.of(ENERGY, 80).and(DATA, 50).and(COMPONENTS, 50), "+5% attack, +3% defence per level"),
    VEHICLE_BAY("Vehicle Bay", 3, 10, 20, Cost.of(ENERGY, 120).and(COMPONENTS, 60).and(CIRCUITS, 20), "Strike Drones, Titan Mechs (L3), +6 army room"),
    TRADE_HUB("Trade Hub", 3, 10, 18, Cost.of(DATA, 90).and(COMPONENTS, 40).and(CIRCUITS, 15), "Opens the black market, lower fee, components"),
    TECH_FOUNDRY("Tech Foundry", 4, 10, 22, Cost.of(ENERGY, 120).and(COMPONENTS, 60).and(CIRCUITS, 30).and(NANOMATERIALS, 10), "Circuits and nanomaterials income"),
    SUPPLY_STATION("Supply Station", 4, 10, 18, Cost.of(DATA, 80).and(COMPONENTS, 60).and(CIRCUITS, 20), "Large energy income"),
    CRYPTO_MINE("Crypto Mining Facility", 5, 10, 24, Cost.of(ENERGY, 150).and(CIRCUITS, 40).and(NANOMATERIALS, 20).and(QUANTUM_ENERGY, 8), "Crypto income"),
    LAUNCH_PAD("Launch Pad", 5, 10, 24, Cost.of(COMPONENTS, 90).and(CIRCUITS, 40).and(QUANTUM_ENERGY, 10), "Quantum income, faster raids"),
    COMM_RELAY("Communications Relay", 6, 10, 26, Cost.of(DATA, 150).and(CIRCUITS, 50).and(NANOMATERIALS, 25).and(CRYPTO, 5), "Better spies, blocks enemy spies"),
    NEURAL_NEXUS("Neural Nexus", 6, 10, 30, Cost.of(DATA, 150).and(NANOMATERIALS, 30).and(QUANTUM_ENERGY, 15).and(CRYPTO, 8), "Razor Cyborgs, +4% income and gathering per level"),
    RESEARCH_LAB("Research Laboratory", 7, 10, 30, Cost.of(DATA, 180).and(CIRCUITS, 60).and(QUANTUM_ENERGY, 20).and(CRYPTO, 10), "Nanomaterials and quantum income");

    public final String label;
    public final int unlockPhase;
    public final int maxLevel;
    public final int baseTicks;
    public final Cost baseCost;
    public final String effect;

    BuildingType(String label, int unlockPhase, int maxLevel, int baseTicks, Cost baseCost, String effect) {
        this.label = label;
        this.unlockPhase = unlockPhase;
        this.maxLevel = maxLevel;
        this.baseTicks = baseTicks;
        this.baseCost = baseCost;
        this.effect = effect;
    }
}
