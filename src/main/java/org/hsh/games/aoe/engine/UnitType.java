package org.hsh.games.aoe.engine;

import static org.hsh.games.aoe.engine.ResourceType.*;

public enum UnitType {
    RUNNER("Street Runner", 4, 3, 20, 1, 4, BuildingType.TRAINING_FACILITY, 1, Cost.of(ENERGY, 20).and(DATA, 10).and(COMPONENTS, 5)),
    SENTINEL("Sentinel", 2, 7, 5, 1, 5, BuildingType.TRAINING_FACILITY, 2, Cost.of(ENERGY, 25).and(COMPONENTS, 20)),
    DRONE("Strike Drone", 10, 4, 15, 1, 6, BuildingType.VEHICLE_BAY, 1, Cost.of(COMPONENTS, 20).and(CIRCUITS, 8)),
    MECH("Titan Mech", 28, 20, 60, 3, 14, BuildingType.VEHICLE_BAY, 3, Cost.of(COMPONENTS, 60).and(CIRCUITS, 25).and(NANOMATERIALS, 10));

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
