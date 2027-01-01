package org.hsh.games.aoe.realm;

/** The places that people can explore on an island, and what they tell about each one. */
public enum Nook {
    STONES("An X of white stones", "Somebody marked this place with care. Then he forgot why."),
    CAVE("A cave that breathes", "It breathes in, and your hat is gone. It breathes out, and you have two."),
    DOOR("A tree with a door", "Behind the door there is more tree."),
    STEPS("A ring of footprints", "They start nowhere and go around. Now yours do that too."),
    SOUP("A hut with warm soup", "Nobody is at home. The soup is excellent."),
    WELL("A well that answers", "You ask it a question. It says that it must think."),
    STAIR("A stair into the sea", "It goes down and down. A crab uses it each morning."),
    NEST("A nest as large as a boat", "Everybody leaves on the tips of the toes."),
    BELL("A bell without a rope", "It rings when nobody looks at it."),
    GARDEN("A garden that someone waters", "The water can is still wet. The carrots say nothing."),
    CHAIR("A very large chair", "It looks at the sea. The seat is still warm."),
    LETTERS("A box full of letters", "All of them begin with \"Dear Tuesday\"."),
    GOAT("A goat on a roof", "There is no house below the roof."),
    SWING("A swing above the waves", "The wind uses it at night. Your people use it now."),
    MIRROR("A pond without ripples", "It shows you with a better hat."),
    STATUE("A statue that points", "It points at a second statue, and that one points back.");

    public final String label;
    public final String text;

    Nook(String label, String text) {
        this.label = label;
        this.text = text;
    }
}
