package org.hsh.games.aoe.realm;

/** What a hero can do now and then, when the player says so. The power finds its targets itself. The last six belong to the mythic heroes. */
public enum Power {
    HARVEST("Harvest Call", "Villagers near the hero work twice as fast for 20 seconds", "No villager is near", 900, 9, 200),
    MEND("Quick Hammers", "Buildings near the hero get 35% of their health back", "No building here needs repair", 750, 10, 0),
    WIND("Tailwind", "Your people near the hero walk 60% faster for 10 seconds", "Nobody is near", 450, 9, 100),
    SNARE("Snares", "Enemies near the hero cannot walk for 5 seconds", "No enemy is near", 500, 6, 50),
    WALL("Shield Wall", "Your soldiers near the hero take half the damage for 8 seconds", "Nobody is near", 600, 8, 80),
    VOLLEY("Rain of Arrows", "Arrows rain on the largest group of enemies for 3 seconds", "No enemy is near", 500, 10, 30),
    GOLD("Golden Strike", "One mighty hit on the strongest enemy. A part of the damage becomes gold", "No enemy is near", 500, 7, 0),
    PRAYER("Prayer", "Your people near the hero get 45% of their health back", "Nobody here is hurt", 600, 9, 0),
    FROST("Breath of the Lake", "Hurts the enemies near the hero and freezes them for 4 seconds", "No enemy is near", 600, 5.5, 40),
    QUAKE("Earthquake", "Breaks buildings near the hero, and enemies fall down for a moment", "No enemy is near", 650, 5.5, 15),
    BANNER("For the Crown", "Your soldiers near the hero hit 40% harder for 10 seconds", "Nobody is near", 700, 9, 100),
    STORM("Storm", "Lightning hits up to 7 enemies near the hero", "No enemy is near", 650, 9, 0),
    DAWN("Second Dawn", "Burns the enemies near the hero and heals your people by 40%", "Nobody here needs the sun", 800, 9, 0),
    REAP("Reaping", "Hurts all enemies near the hero, who takes half of it as health", "No enemy is near", 650, 6, 0),
    METEOR("Falling Star", "A star falls on the largest group of enemies and breaks buildings", "No enemy is near", 850, 11, 30),
    ROOTS("The Wood Wakes", "Roots hold all enemies near and hurt them for 6 seconds", "No enemy is near", 750, 8, 60),
    EMBERS("Dragon Fire", "Fire goes with the hero for 7 seconds and burns enemies and buildings", "No enemy is near", 800, 4.5, 70),
    HOURGLASS("Hourglass", "Time stops for the enemies near for 5 seconds, and your other heroes here can use their powers again", "No enemy is near", 1200, 9, 50);

    /** Ticks for the page to show a power that is over in a moment. */
    private static final int SHOW = 20;

    public final String label;
    public final String effect;
    /** The reason if there is nothing to do. */
    final String nobody;
    /** Ticks until the hero can do it again. */
    final int rest;
    /** In tiles from the hero. */
    final double range;
    /** How long it stays. 0 for one moment. */
    final int ticks;

    Power(String label, String effect, String nobody, int rest, double range, int ticks) {
        this.label = label;
        this.effect = effect;
        this.nobody = nobody;
        this.rest = rest;
        this.range = range;
        this.ticks = ticks;
    }

    int shown() {
        return Math.max(SHOW, ticks);
    }
}
