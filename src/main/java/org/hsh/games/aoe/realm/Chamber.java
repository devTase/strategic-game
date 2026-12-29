package org.hsh.games.aoe.realm;

/** What is in one room of a dungeon. {@code foes} is the part of the strength of the group that its monsters have, and {@code loot} its part of the treasure. */
public enum Chamber {
    FOES("Monsters", 38, .3, 1),
    HOARD("Guarded treasure", 24, .43, 2.4),
    TRAP("Traps", 13, 0, 1.4),
    SPRING("Healing spring", 13, 0, 0),
    /** It becomes one of the others behind the door. */
    SECRET("Unknown", 12, 0, 0),
    /** A treasure that nobody guards. Only a secret can be one. */
    TREASURE("Lost treasure", 0, 0, 2),
    BOSS("Boss", 0, .62, 5);

    public final String label;
    /** The chance of a door with it, in parts of 100. */
    final int chance;
    final double foes;
    final double loot;

    Chamber(String label, int chance, double foes, double loot) {
        this.label = label;
        this.chance = chance;
        this.foes = foes;
        this.loot = loot;
    }

    boolean hasFoes() {
        return foes > 0;
    }
}
