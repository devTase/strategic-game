package org.hsh.games.aoe.realm;

import java.util.List;

/** What floats in the unknown sea. */
public enum Flotsam {
    WRECK("A wreck", "Its crew swam home a long time ago. Nobody took the money.", Yield.Type.GOLD, 150, 50),
    LOGS("Drifting logs", "A whole forest wants to see the world.", Yield.Type.WOOD, 200, 0),
    NET("A lost net", "The fish in it look relieved.", Yield.Type.FOOD, 200, 0),
    RAFT("A raft of cut stone", "It floats. Nobody knows why, so nobody tells it.", Yield.Type.STONE, 120, 0),
    SEA_CHEST("A sea chest", "Its lock hums. It knows only one song.", Yield.Type.GEMS, 8, 0);

    public final String label;
    public final String text;
    final Yield loot;
    /** The chance of a chest in percent. */
    final int chest;

    Flotsam(String label, String text, Yield.Type type, int amount, int chest) {
        this.label = label;
        this.text = text;
        this.loot = new Yield(type, amount);
        this.chest = chest;
    }

    List<Yield> loot(boolean hasChest) {
        return hasChest ? List.of(loot, Yield.of(Yield.Type.CHEST, 1)) : List.of(loot);
    }
}
