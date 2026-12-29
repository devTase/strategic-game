package org.hsh.games.aoe.engine;

/** Rules for the full match. All players have the same ones. */
public enum Mode {
    CLASSIC("Classic", "The normal rules", Rules.PEACE_TICKS, 1, 1, 1, 1, 1),
    WARZONE("War zone", "No peace at the start, double loot", 0, 1, 1, 2, 1, 1),
    GOLD_RUSH("Gold rush", "Twice the start stock, +40% gathering", Rules.PEACE_TICKS, 2, 1.4, 1, 1, 1),
    CHAOS("Chaos", "Twice as many events and dilemmas", Rules.PEACE_TICKS, 1, 1, 1, 0.5, 1),
    HUNTED("Hunted", "Corporate strikes come early and often", Rules.PEACE_TICKS, 1, 1, 1, 1, 0.45);

    public final String label;
    public final String effect;
    /** Ticks at the start without attacks between players. */
    public final int peace;
    final double startStock;
    public final double gathering;
    final double loot;
    /** Factors for the time between two events or dilemmas, and between two corporate strikes. */
    final double eventGap;
    final double strikeGap;

    Mode(String label, String effect, int peace, double startStock, double gathering, double loot, double eventGap, double strikeGap) {
        this.label = label;
        this.effect = effect;
        this.peace = peace;
        this.startStock = startStock;
        this.gathering = gathering;
        this.loot = loot;
        this.eventGap = eventGap;
        this.strikeGap = strikeGap;
    }
}
