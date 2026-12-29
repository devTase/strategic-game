package org.hsh.games.aoe.engine;

/** An item from the bag that saves time or helps the city. */
public enum Booster {
    SPEED_5M("Speed-up 5 min", "Shortens a construction, a training or a skill", Pace.HOUR / 12, Rarity.COMMON),
    SPEED_1H("Speed-up 1 h", "Shortens a construction, a training or a skill", Pace.HOUR, Rarity.RARE),
    SPEED_8H("Speed-up 8 h", "Shortens a construction, a training or a skill", 8 * Pace.HOUR, Rarity.EPIC),
    RUSH("City rush", "+50% income and gathering for 4 hours", 4 * Pace.HOUR, Rarity.RARE),
    SHIELD("Peace field", "Nobody can raid your base for 24 hours", Pace.DAY, Rarity.RARE);

    public final String label;
    public final String effect;
    public final int ticks;
    public final Rarity rarity;

    Booster(String label, String effect, int ticks, Rarity rarity) {
        this.label = label;
        this.effect = effect;
        this.ticks = ticks;
        this.rarity = rarity;
    }

    public boolean isSpeedUp() {
        return this == SPEED_5M || this == SPEED_1H || this == SPEED_8H;
    }
}
