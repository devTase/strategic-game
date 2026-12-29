package org.hsh.games.aoe.bots;

/** How well a bot plays. All levels obey the same rules: a hard bot gets no extra resources. */
public enum Difficulty {
    EASY("Easy", 110, 0.45, 1.6),
    NORMAL("Normal", 36, 0.20, 1.2),
    HARD("Hard", 5, 0.0, 1.15);

    public final String label;
    /** Average ticks between two decisions. */
    final int thinkTicks;
    /** Chance to waste a turn. */
    final double distraction;
    /** Attack only with this many times the power of the defence. */
    final double caution;

    Difficulty(String label, int thinkTicks, double distraction, double caution) {
        this.label = label;
        this.thinkTicks = thinkTicks;
        this.distraction = distraction;
        this.caution = caution;
    }
}
