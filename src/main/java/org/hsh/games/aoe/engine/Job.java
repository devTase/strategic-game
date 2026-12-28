package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** Work of one operative. Only the fields of its kind are set. */
public final class Job implements Serializable {
    public enum Kind { GATHER, BUILD, SPY, SABOTAGE }

    public final Kind kind;
    public final ResourceType resource;
    public final BuildingType building;
    public final int target;
    public final int total;
    int remaining;

    private Job(Kind kind, ResourceType resource, BuildingType building, int target, int total) {
        this.kind = kind;
        this.resource = resource;
        this.building = building;
        this.target = target;
        this.total = total;
        this.remaining = total;
    }

    static Job gather(ResourceType resource) {
        return new Job(Kind.GATHER, resource, null, -1, resource.gatherTicks);
    }

    static Job build(BuildingType building, int ticks) {
        return new Job(Kind.BUILD, null, building, -1, ticks);
    }

    static Job covert(boolean sabotage, int target) {
        return new Job(sabotage ? Kind.SABOTAGE : Kind.SPY, null, null, target, Rules.SPY_TICKS);
    }

    public int remaining() {
        return remaining;
    }

    public double progress() {
        return 1 - (double) remaining / total;
    }
}
