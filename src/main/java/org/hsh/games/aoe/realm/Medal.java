package org.hsh.games.aoe.realm;

import java.util.Arrays;

/** What a town can be proud of. Each one comes in bronze, silver and gold. New ones go to the end. */
public enum Medal {
    BUILDER("Builder", "Complete buildings", 15, 50, 120),
    HARVESTER("Provider", "Gather resources", 5_000, 30_000, 120_000),
    WARRIOR("Warrior", "Defeat enemies", 40, 200, 800),
    WATCHMAN("Watchman", "Hold waves in one siege night", 3, 5, 8),
    TAMER("Friend of Animals", "Have different animals", 2, 4, 6),
    KEEPER("Keeper", "Have things for the museum", 3, 6, 12),
    CHAMPION("Mentor", "Lead a hero to this level", 5, 14, 25),
    DELVER("Delver", "Defeat bosses of dungeons", 1, 5, 12),
    SLAYER("Slayer of Titans", "Defeat titans", 1, 3, 7),
    GLADIATOR("Gladiator", "Win duels in the arena", 3, 12, 30),
    ADVENTURER("Adventurer", "Open chests on the map", 5, 20, 50),
    REVELLER("Reveller", "Celebrate festivals", 2, 6, 14);

    /** Gems for bronze, silver and gold. */
    static final int[] GEMS = {5, 12, 25};
    static final int LEVELS = 3;

    public final String label;
    public final String text;
    final int[] amounts;

    Medal(String label, String text, int... amounts) {
        this.label = label;
        this.text = text;
        this.amounts = amounts;
    }

    int done(Lord lord) {
        return switch (this) {
            case BUILDER -> lord.deeds[Duty.BUILD.ordinal()];
            case HARVESTER -> Arrays.stream(lord.deeds, 0, Stuff.values().length).sum();
            case WARRIOR -> lord.deeds[Duty.FIGHT.ordinal()];
            case WATCHMAN -> lord.bestNight;
            case TAMER -> lord.pets.size();
            case KEEPER -> lord.finds.size();
            case CHAMPION -> lord.heroes.stream().mapToInt(h -> h.level).max().orElse(0);
            case DELVER -> lord.dens;
            case SLAYER -> lord.titans;
            case GLADIATOR -> lord.victories;
            case ADVENTURER -> lord.chests;
            case REVELLER -> lord.feasts;
        };
    }

    /** 0 for nothing, 1 for bronze, 2 for silver and 3 for gold. */
    int level(Lord lord) {
        int done = done(lord);
        return (int) Arrays.stream(amounts).filter(a -> a <= done).count();
    }
}
