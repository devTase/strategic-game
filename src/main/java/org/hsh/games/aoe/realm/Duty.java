package org.hsh.games.aoe.realm;

/** What a task of the day can ask for. The first four are in the order of {@link Stuff}. New ones go to the end. */
public enum Duty {
    FOOD("Gather food", 600, true, 800, 1),
    WOOD("Gather wood", 600, true, 800, 1),
    GOLD("Gather gold", 400, true, 600, 1),
    STONE("Gather stone", 250, true, 400, 1),
    SOLDIERS("Train soldiers", 8, false, 8, 1),
    BUILD("Complete buildings", 3, false, 4, 1),
    FIGHT("Defeat enemies", 6, false, 8, 1),
    CHEST("Open chests on the map", 2, false, 1, 3),
    MISSION("Succeed in missions", 2, false, 1, 3),
    BUY("Buy from the merchant", 1, false, 1, 2),
    DUNGEON("Open doors in dungeons", 3, false, 1, 2),
    DUEL("Win duels in the arena", 2, false, 1, 3),
    WAR("Win great battles", 1, false, 1, 8);

    static final int GEMS = 4;

    public final String label;
    final int amount;
    /** A later age must do more. */
    final boolean grows;
    /** Each {@code share} of it gives this fame for the {@link Saga}. */
    final int share;
    final int fame;

    Duty(String label, int amount, boolean grows, int share, int fame) {
        this.label = label;
        this.amount = amount;
        this.grows = grows;
        this.share = share;
        this.fame = fame;
    }
}
