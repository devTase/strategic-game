package org.hsh.games.aoe.realm;

/** The buildings of a colony. */
public enum Hut {
    CAMP("Gathering camp"), WORKSHOP("Workshop"), WALL("Storm wall"), SIGNAL("Signal fire");

    static final int MOST = 5;
    private static final int MINUTES = 2;

    public final String label;

    Hut(String label) {
        this.label = label;
    }

    /** The price of a level, and its ticks. */
    static Price price(int level) {
        return new Price(0, 300 * level, 150 * level, 150 * level);
    }

    static int ticks(int level) {
        return MINUTES * level * 60 * Realm.TICKS_PER_SECOND;
    }

    /** What this level gives, for an island of this kind. */
    String effect(Isle kind, int level) {
        return switch (this) {
            case CAMP -> Colony.GOODS * level + " goods each minute";
            case WORKSHOP -> kind.effect(level);
            case WALL -> "A storm stops the work for " + Colony.words(Colony.storm(level));
            case SIGNAL -> "All ways at sea are " + Math.round(100 * Colony.SIGNAL * level) + "% faster";
        };
    }
}
