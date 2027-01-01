package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** What can come to the town of the player from outside, and what the player must decide then. */
public enum Omen {
    DRAGON("A dragon is on its way", "It wants to feed on your fields."),
    TOURNEY("The king's tournament", "Three knights wait at the lists. Each one is stronger, and who falls goes home with nothing."),
    PLAGUE("A plague in the town", "Some villagers are sick. They work at half speed, and others can catch it.");

    /** The dragon comes only one of so many times when it can. */
    private static final int RARE = 10;

    public final String label;
    public final String text;

    Omen(String label, String text) {
        this.label = label;
        this.text = text;
    }

    /** One that can come, and a different one than the last time if there is a choice. Null if only the dragon can come, and it does not want to. */
    static Omen pick(List<Omen> able, Omen last, Random luck) {
        List<Omen> usual = new ArrayList<>(able);
        boolean isDragon = usual.remove(DRAGON) && last != DRAGON && luck.nextInt(RARE) == 0;
        if (isDragon) return DRAGON;
        if (usual.size() > 1) usual.remove(last);
        return usual.isEmpty() ? null : usual.get(luck.nextInt(usual.size()));
    }
}
