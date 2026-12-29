package org.hsh.games.aoe.engine;

/** How long things take. A quick match counts in minutes. The living city counts in hours, so a player can do something else. */
public enum Pace {
    MATCH(Rules.SHIELD_TICKS, Rules.TRUCE_TICKS, 60, Rules.INTEL_TICKS, Rules.SECRETS_TICKS, Rules.SABOTAGE_TICKS, Rules.RAID_TICKS, Rules.SPY_TICKS,
            Program.EFFECT_TICKS, 1, 1, 1, 1, 0.50),
    LIVING(8 * Pace.HOUR, 24 * Pace.HOUR, Pace.HOUR / 3, 24 * Pace.HOUR, 8 * Pace.HOUR, 2 * Pace.HOUR, Pace.HOUR / 6, Pace.HOUR / 15,
            Pace.HOUR, 18, 4, 40, 9, 0.10);

    /** Seconds of one tick in the living city. */
    public static final int TICK_SECONDS = 5;
    /** Ticks of one hour and of one day in the living city. */
    public static final int HOUR = 3600 / TICK_SECONDS;
    public static final int DAY = 24 * HOUR;

    public final int shield;
    public final int truce;
    /** Time to answer a player or a question. */
    public final int offer;
    public final int intel;
    public final int secrets;
    public final int sabotage;
    public final int raid;
    public final int spy;
    /** Duration of a program. */
    public final int effect;
    /** Factors for the time between two runs of a program, for training, for a megaproject and for an event. */
    final int cooldown;
    final int training;
    final int project;
    final int event;
    /** Part of the open stock that a raid can take. */
    final double loot;

    Pace(int shield, int truce, int offer, int intel, int secrets, int sabotage, int raid, int spy, int effect,
         int cooldown, int training, int project, int event, double loot) {
        this.shield = shield;
        this.truce = truce;
        this.offer = offer;
        this.intel = intel;
        this.secrets = secrets;
        this.sabotage = sabotage;
        this.raid = raid;
        this.spy = spy;
        this.effect = effect;
        this.cooldown = cooldown;
        this.training = training;
        this.project = project;
        this.event = event;
        this.loot = loot;
    }
}
