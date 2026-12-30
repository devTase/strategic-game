package org.hsh.games.aoe.realm;

/** What a task of the day can ask for. The first four are in the order of {@link Stuff}. New ones go to the end. */
public enum Duty {
    FOOD("Gather food", 600, true),
    WOOD("Gather wood", 600, true),
    GOLD("Gather gold", 400, true),
    STONE("Gather stone", 250, true),
    SOLDIERS("Train soldiers", 8, false),
    BUILD("Complete buildings", 3, false),
    FIGHT("Defeat enemies", 6, false),
    CHEST("Open chests on the map", 2, false),
    MISSION("Succeed in missions", 2, false),
    BUY("Buy from the merchant", 1, false),
    DUNGEON("Open doors in dungeons", 3, false),
    DUEL("Win duels in the arena", 2, false);

    static final int GEMS = 4;

    public final String label;
    final int amount;
    /** A later age must do more. */
    final boolean grows;

    Duty(String label, int amount, boolean grows) {
        this.label = label;
        this.amount = amount;
        this.grows = grows;
    }
}
