package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** Work of one operative. Only the fields of its kind are set. */
public final class Job implements Serializable {
    private static final long serialVersionUID = 5471634131888952969L;

    public enum Kind { GATHER, BUILD, PROJECT, SPY, SABOTAGE }

    public final Kind kind;
    public final ResourceType resource;
    public final BuildingType building;
    public final Megaproject project;
    public final int target;
    public final int total;
    int remaining;

    private Job(Kind kind, ResourceType resource, BuildingType building, Megaproject project, int target, int total) {
        this.kind = kind;
        this.resource = resource;
        this.building = building;
        this.project = project;
        this.target = target;
        this.total = total;
        this.remaining = total;
    }

    static Job gather(ResourceType resource) {
        return new Job(Kind.GATHER, resource, null, null, -1, resource.gatherTicks);
    }

    static Job build(BuildingType building, int ticks) {
        return new Job(Kind.BUILD, null, building, null, -1, ticks);
    }

    static Job project(Megaproject project, int ticks) {
        return new Job(Kind.PROJECT, null, null, project, -1, ticks);
    }

    static Job covert(boolean sabotage, int target, int ticks) {
        return new Job(sabotage ? Kind.SABOTAGE : Kind.SPY, null, null, null, target, ticks);
    }

    public int remaining() {
        return remaining;
    }

    public double progress() {
        return 1 - (double) remaining / total;
    }
}
