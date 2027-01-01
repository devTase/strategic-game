package org.hsh.games.aoe.realm;

/** What the {@link CrownPass} gives, in the order of the page. {@link Passes} has the numbers. */
public enum Privilege {
    STUDY("Automatic researches"),
    RAISE("Automatic buildings"),
    SPEED("Levels and researches " + Passes.percent(Passes.SPEED) + "% faster"),
    WORK("Villagers work " + Passes.percent(Passes.WORK) + "% faster"),
    AWAY(Passes.HOURS + " hours of work while you are away"),
    GEMS(Passes.GEMS + " gems each day"),
    SAGA("Double prizes on the road of the saga"),
    FRAME("A golden frame for your picture");

    final String label;

    Privilege(String label) {
        this.label = label;
    }
}
