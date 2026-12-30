package org.hsh.games.aoe.realm;

/** How well a rival plays. It changes how fast and how large a rival thinks, never what it gets for free. */
public enum Level {
    EASY("Easy", 40, 18, 15, 24, 6, 15_000, 6_000, 0, 6_000, 12, 2, 1, 2, 25),
    NORMAL("Normal", 20, 30, 18, 45, 10, 10_800, 4_200, 1, 3_000, 0, 3, 3, 3, 50),
    HARD("Hard", 10, 42, 20, 60, 14, 7_200, 2_400, 2, 1_500, -8, 4, 5, 4, 75);

    public final String label;
    /** Ticks between two thoughts. */
    final int pause;
    final int villagers;
    /** Villagers that it wants before the next age. */
    final int villagersForAge;
    final int army;
    /** Soldiers in the first attack. Each later one is larger. */
    final int firstWave;
    final int firstAttack;
    final int ticksBetweenAttacks;
    final int towers;
    /** Ticks that it stays in an age before it thinks of the next one. */
    final int ticksInAge;
    /** Trust that it has in everybody from the start. */
    final int temper;
    final int fishingBoats;
    final int warships;
    final int traders;
    /** How often in 100 its hero stops a great blow in the arena. */
    final int nerve;

    Level(String label, int pause, int villagers, int villagersForAge, int army, int firstWave, int firstAttack, int ticksBetweenAttacks, int towers, int ticksInAge,
          int temper, int fishingBoats, int warships, int traders, int nerve) {
        this.label = label;
        this.pause = pause;
        this.villagers = villagers;
        this.villagersForAge = villagersForAge;
        this.army = army;
        this.firstWave = firstWave;
        this.firstAttack = firstAttack;
        this.ticksBetweenAttacks = ticksBetweenAttacks;
        this.towers = towers;
        this.ticksInAge = ticksInAge;
        this.temper = temper;
        this.fishingBoats = fishingBoats;
        this.warships = warships;
        this.traders = traders;
        this.nerve = nerve;
    }
}
