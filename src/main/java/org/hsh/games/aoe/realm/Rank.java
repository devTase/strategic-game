package org.hsh.games.aoe.realm;

/** The ranks of the arena. A town gets the prize of each rank one time. */
public enum Rank {
    NOVICE("Novice", 0, 0, false), BRONZE("Bronze", 60, 8, false), SILVER("Silver", 150, 12, false), GOLD("Gold", 270, 20, true),
    CHAMPION("Champion", 420, 30, true), LEGEND("Legend", 600, 50, true);

    public final String label;
    /** The points that a town needs. */
    public final int points;
    public final int gems;
    /** The chest that comes with the gems. */
    public final boolean isRoyal;

    Rank(String label, int points, int gems, boolean isRoyal) {
        this.label = label;
        this.points = points;
        this.gems = gems;
        this.isRoyal = isRoyal;
    }

    static Rank of(int points) {
        Rank best = NOVICE;
        for (Rank rank : values()) if (points >= rank.points) best = rank;
        return best;
    }
}
