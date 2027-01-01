package org.hsh.games.aoe.realm;

/** How strong the enemy of a war is, compared with the army of the town, and what a win gives. */
public enum Odds {
    EASY("Easy", .85, .97, .6, 5, 1, 0, 1, 34),
    FAIR("Fair", 1, 1, 1, 10, 0, 1, 2, 50),
    HARD("Hard", 1.12, 1.05, 1.6, 18, 0, 2, 4, 100);

    public final String label;
    final double men;
    final double skill;
    /** The part of the normal loot. */
    final double loot;
    final int gems;
    final int chests;
    final int royals;
    /** Laurels bring the next {@link Glory}. */
    final int laurels;
    /** The resistance that a win takes from a town. */
    final int breach;

    Odds(String label, double men, double skill, double loot, int gems, int chests, int royals, int laurels, int breach) {
        this.label = label;
        this.men = men;
        this.skill = skill;
        this.loot = loot;
        this.gems = gems;
        this.chests = chests;
        this.royals = royals;
        this.laurels = laurels;
        this.breach = breach;
    }
}
