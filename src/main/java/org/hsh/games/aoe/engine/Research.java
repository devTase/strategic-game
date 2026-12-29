package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** The skill that a faction learns now. */
public final class Research implements Serializable {
    private static final long serialVersionUID = 2493612400347539274L;

    private final SkillType skill;
    private final int total;
    int remaining;

    Research(SkillType skill, int total) {
        this.skill = skill;
        this.total = total;
        this.remaining = total;
    }

    public SkillType skill() {
        return skill;
    }

    public int remaining() {
        return remaining;
    }

    public double progress() {
        return 1 - (double) remaining / total;
    }
}
