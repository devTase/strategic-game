package org.hsh.games.aoe.realm;

import java.util.List;

/** The types of dungeons. Behind each entrance there are {@code rooms} rooms, and the boss waits in the last one. */
public enum Den {
    OLD_MINE("Abandoned Mine", Growth.OLD_MINE, Age.DARK, 4, List.of(Kind.BANDIT, Kind.BOAR, Kind.BANDIT_ARCHER), Kind.TROLL, Relic.LAMP, Stuff.STONE),
    CRYPT("Forgotten Crypt", Growth.CRYPT, Age.FEUDAL, 5, List.of(Kind.SKELETON, Kind.SKELETON_ARCHER, Kind.WOLF), Kind.BONE_KING, Relic.CROWN, Stuff.STONE),
    NEST("Spider Nest", Growth.NEST, Age.GUILDS, 5, List.of(Kind.SPIDER, Kind.SPIDER, Kind.BEAR), Kind.SPIDER_QUEEN, Relic.SILK, Stuff.WOOD),
    TEMPLE("Sunken Temple", Growth.TEMPLE, Age.CASTLES, 6, List.of(Kind.TROLL, Kind.SKELETON, Kind.SKELETON_ARCHER), Kind.STONE_GIANT, Relic.DISC, Stuff.FOOD),
    VAULT("Dragon Vault", Growth.VAULT, Age.KNIGHTS, 6, List.of(Kind.TROLL, Kind.SPIDER, Kind.BEAR), Kind.DRAGON, Relic.HEART, Stuff.STONE);

    /** The strength that a group needs in each age. About ten good soldiers of this age and its heroes have it. */
    private static final int[] NEED = {135, 150, 225, 275, 305, 420, 500, 520, 650, 780};

    public final String label;
    /** Its entrance on the map. */
    public final Growth entrance;
    /** The enemies inside are never weaker than in this age. */
    public final Age age;
    public final int rooms;
    final List<Kind> foes;
    final Kind boss;
    public final Relic relic;
    /** What lies there beside the gold. */
    final Stuff stuff;

    Den(String label, Growth entrance, Age age, int rooms, List<Kind> foes, Kind boss, Relic relic, Stuff stuff) {
        this.label = label;
        this.entrance = entrance;
        this.age = age;
        this.rooms = rooms;
        this.foes = foes;
        this.boss = boss;
        this.relic = relic;
        this.stuff = stuff;
    }

    /** Null if this thing on the map is not an entrance. */
    static Den of(Growth growth) {
        for (Den den : values()) if (den.entrance == growth) return den;
        return null;
    }

    /** How hard it is for a town of this age, as the number of an age. */
    int level(Age town) {
        return Math.max(age.ordinal(), town.ordinal());
    }

    /** The strength of a group that comes to the end with some losses. */
    static int need(int level) {
        return NEED[level];
    }
}
