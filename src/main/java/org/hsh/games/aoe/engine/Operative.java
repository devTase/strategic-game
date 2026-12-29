package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** A worker. It repeats its standing order until the player changes it. */
public final class Operative implements Serializable {
    private static final long serialVersionUID = -5448140552981583533L;

    private final int id;
    private final String name;
    Job job;
    ResourceType standingOrder;

    Operative(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int id() {
        return id;
    }

    public String name() {
        return name;
    }

    /** The current work, or null. */
    public Job job() {
        return job;
    }

    /** The resource that this operative gathers when it has no other work, or null. */
    public ResourceType standingOrder() {
        return standingOrder;
    }

    /** True if the operative can start other work now. A gatherer can: it returns to its order later. */
    public boolean isAvailable() {
        return job == null || job.kind == Job.Kind.GATHER;
    }
}
