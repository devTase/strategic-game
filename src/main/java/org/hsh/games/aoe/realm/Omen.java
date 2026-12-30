package org.hsh.games.aoe.realm;

/** What can come to the town of the player from outside, and what the player must decide then. */
public enum Omen {
    DRAGON("A dragon is on its way", "It wants to feed on your fields."),
    TOURNEY("The king's tournament", "Three knights wait at the lists. Each one is stronger, and who falls goes home with nothing."),
    PLAGUE("A plague in the town", "Some villagers are sick. They work at half speed, and others can catch it.");

    public final String label;
    public final String text;

    Omen(String label, String text) {
        this.label = label;
        this.text = text;
    }
}
