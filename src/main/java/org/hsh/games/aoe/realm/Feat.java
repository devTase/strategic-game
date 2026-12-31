package org.hsh.games.aoe.realm;

/** What the {@link Power} of a hero does in a great battle. The eighteen powers have six effects there. */
public enum Feat {
    RALLY("Gives heart to your battalions near, and who runs away stands again", "Nobody near is afraid"),
    HASTE("Your battalions near march and charge 70% faster", "No battalion near is on its way"),
    BIND("The enemies near cannot walk, and hit half as hard", "No enemy is near"),
    WARD("Your battalions near take half the damage", "No battalion near is in a fight"),
    STRIKE("A mighty hit on the nearest battalion of the enemy", "No enemy is near"),
    FURY("Your battalions near hit 40% harder", "No battalion near is in a fight");

    /** Ticks of the battle until the hero can do it again. */
    static final int REST = 700;
    /** Near means this distance. */
    static final double RANGE = 270;

    public final String effect;
    /** The reason if there is nothing to do. */
    final String nobody;

    Feat(String effect, String nobody) {
        this.effect = effect;
        this.nobody = nobody;
    }

    static Feat of(Power power) {
        return switch (power) {
            case HARVEST, PRAYER, DAWN -> RALLY;
            case WIND -> HASTE;
            case SNARE, FROST, QUAKE, ROOTS, HOURGLASS -> BIND;
            case MEND, WALL -> WARD;
            case VOLLEY, GOLD, STORM, REAP, METEOR, EMBERS -> STRIKE;
            case BANNER -> FURY;
        };
    }
}
