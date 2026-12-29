package org.hsh.games.aoe.realm;

/** What a boss of a dungeon guards. It helps the town for all time, and the same relic from a later visit makes it stronger. */
public enum Relic {
    LAMP("Miner's Lamp", "Villagers get gold and stone 6% faster"),
    CROWN("Crown of Bones", "Soldiers hit 4% harder"),
    SILK("Silk Cloak", "Your people walk 4% faster"),
    DISC("Sun Disc", "Villagers get food and wood 6% faster"),
    HEART("Dragon Heart", "Heroes hit 10% harder");

    /** The highest level. Each level adds the same again. */
    static final int LEVELS = 5;
    static final double MINE = .06;
    static final double HIT = .04;
    static final double WALK = .04;
    static final double FIELD = .06;
    static final double HERO = .1;
    /** For a relic that has its highest level. */
    static final int GEMS = 15;

    public final String label;
    /** What one level does. */
    public final String effect;

    Relic(String label, String effect) {
        this.label = label;
        this.effect = effect;
    }
}
