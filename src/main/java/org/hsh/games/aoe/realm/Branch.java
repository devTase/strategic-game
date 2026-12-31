package org.hsh.games.aoe.realm;

/** The four parts of the tree in the university. */
public enum Branch {
    WAR("War"), FARMING("Farming"), ECONOMY("Economy"), DISCOVERY("Discovery");

    public final String label;

    Branch(String label) {
        this.label = label;
    }
}
