package org.hsh.games.aoe.realm;

/** What can give points in a {@link Jubilee}. The first ones count with a {@link Duty}, and the others only here. */
public enum Merit {
    FOOD("Bring food home", Duty.FOOD),
    WOOD("Bring wood home", Duty.WOOD),
    GOLD("Bring gold home", Duty.GOLD),
    STONE("Bring stone home", Duty.STONE),
    BUILD("Complete buildings", Duty.BUILD),
    SOLDIERS("Train soldiers", Duty.SOLDIERS),
    FIGHT("Defeat enemies", Duty.FIGHT),
    CHEST("Open chests on the map", Duty.CHEST),
    MISSION("Complete missions", Duty.MISSION),
    BUY("Buy from the merchant", Duty.BUY),
    DUNGEON("Go through doors in a dungeon", Duty.DUNGEON),
    DUEL("Win duels", Duty.DUEL),
    WAR("Win great battles", Duty.WAR),
    LAND("Discover new land", null),
    LEVEL("Raise buildings to a new level", null),
    WILD("Defeat enemies of the wild", null),
    DEER("Hunt deer", null),
    BOSS("Defeat a boss", null),
    LOAD("Bring loads of carts and ships home", null);

    public final String label;
    /** Null if no duty counts this. */
    final Duty duty;

    Merit(String label, Duty duty) {
        this.label = label;
        this.duty = duty;
    }

    /** Null for a duty that no event asks for. */
    static Merit of(Duty duty) {
        for (Merit merit : values()) if (merit.duty == duty) return merit;
        return null;
    }
}
