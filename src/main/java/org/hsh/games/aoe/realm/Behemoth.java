package org.hsh.games.aoe.realm;

/**
 * The enormous enemies of a clan. Nobody meets them on the map. Each one has one great blow of its own: {@code lift} are
 * the ticks before it lands, {@code sway} are the ticks more that nobody knows before, {@code hits} is how many times it
 * lands, and {@code beat} are the ticks between two of them. A new one goes to the end.
 */
public enum Behemoth {
    BARROWBACK("Barrowback", "The hill that walks", "Quake", "It lifts its feet, and the ground breaks", 17, 0, 1, 0, .18, 20),
    MIREMAW("Old Miremaw", "The hunger of the lake", "Three waves", "Its arms fall one after the other", 15, 0, 3, 12, .078, 8),
    CINDERMOTH("Cindermoth", "The night with wings", "Ember storm", "It folds its wings, and nobody knows for how long", 16, 16, 1, 0, .19, 18);

    public final String label;
    public final String title;
    public final String blow;
    public final String effect;
    final int lift;
    final int sway;
    final int hits;
    final int beat;
    /** The part of its health that each person loses when nobody lifts the shield. */
    final double pain;
    /** After this nobody can hit for so many ticks. */
    final int daze;

    Behemoth(String label, String title, String blow, String effect, int lift, int sway, int hits, int beat, double pain, int daze) {
        this.label = label;
        this.title = title;
        this.blow = blow;
        this.effect = effect;
        this.lift = lift;
        this.sway = sway;
        this.hits = hits;
        this.beat = beat;
        this.pain = pain;
        this.daze = daze;
    }

    Behemoth next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
