package org.hsh.games.aoe.realm;

/** The four things that villagers gather. */
public enum Stuff {
    FOOD("Food"), WOOD("Wood"), GOLD("Gold"), STONE("Stone");

    public final String label;

    Stuff(String label) {
        this.label = label;
    }
}
