package org.hsh.games.aoe.realm;

/** What a hero can do that others cannot. Most talents help the own people near the hero. */
public enum Talent {
    STEWARD("Villagers near the hero gather 30% faster"),
    BREAKER("Double damage to buildings"),
    HEALER("Heals your people near the hero"),
    SWIFT("Your people near the hero walk 20% faster"),
    HUNTER("Double damage to animals and bandits"),
    SHIELD("+2 armour for your soldiers near the hero"),
    GOLDHAND("Double gold and gems from chests"),
    BANNER("Your soldiers near the hero hit 20% harder");

    /** Near means this distance in tiles. */
    static final double RANGE = 8;

    public final String effect;

    Talent(String effect) {
        this.effect = effect;
    }
}
