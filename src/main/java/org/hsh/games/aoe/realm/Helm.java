package org.hsh.games.aoe.realm;

/** What the player can do in a fight at sea. */
public enum Helm {
    FIRE("Fire"), BRACE("Brace"), TURN("Turn");

    public final String label;

    Helm(String label) {
        this.label = label;
    }
}
