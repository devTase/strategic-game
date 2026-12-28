package org.hsh.games.aoe.engine;

/** Danger of a gathering mission: chance of an injury (half of the haul) and of losing the operative. */
public enum Risk {
    EASY(0.00, 0.000),
    MEDIUM(0.10, 0.010),
    HARD(0.18, 0.025),
    EXTREME(0.25, 0.040);

    public final double injuryChance;
    public final double lossChance;

    Risk(double injuryChance, double lossChance) {
        this.injuryChance = injuryChance;
        this.lossChance = lossChance;
    }
}
