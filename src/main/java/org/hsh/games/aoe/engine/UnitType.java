package org.hsh.games.aoe.engine;

import static org.hsh.games.aoe.engine.ResourceType.*;

public enum UnitType {
    RUNNER("Street Runner", 4, 3, 20, 1, 4, BuildingType.TRAINING_FACILITY, 1, Cost.of(ENERGY, 35).and(DATA, 20).and(COMPONENTS, 10)),
    SENTINEL("Sentinel", 2, 7, 5, 1, 5, BuildingType.TRAINING_FACILITY, 2, Cost.of(ENERGY, 45).and(COMPONENTS, 35)),
    DRONE("Strike Drone", 10, 4, 15, 1, 6, BuildingType.VEHICLE_BAY, 1, Cost.of(COMPONENTS, 40).and(CIRCUITS, 16)),
    MECH("Titan Mech", 28, 20, 60, 3, 14, BuildingType.VEHICLE_BAY, 3, Cost.of(COMPONENTS, 130).and(CIRCUITS, 55).and(NANOMATERIALS, 22)),
    TURRET("Flak Turret", 0, 17, 0, 2, 9, BuildingType.TRAINING_FACILITY, 5, Cost.of(ENERGY, 70).and(COMPONENTS, 75)),
    CYBORG("Razor Cyborg", 27, 8, 30, 2, 12, BuildingType.NEURAL_NEXUS, 1, Cost.of(COMPONENTS, 90).and(CIRCUITS, 45).and(NANOMATERIALS, 25));

    public final String label;
    public final int attack;
    public final int defence;
    public final int carry;
    public final int room;
    public final int trainTicks;
    public final BuildingType facility;
    public final int facilityLevel;
    public final Cost cost;

    UnitType(String label, int attack, int defence, int carry, int room, int trainTicks,
             BuildingType facility, int facilityLevel, Cost cost) {
        this.label = label;
        this.attack = attack;
        this.defence = defence;
        this.carry = carry;
        this.room = room;
        this.trainTicks = trainTicks;
        this.facility = facility;
        this.facilityLevel = facilityLevel;
        this.cost = cost;
    }
}
