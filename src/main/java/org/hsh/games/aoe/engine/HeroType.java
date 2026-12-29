package org.hsh.games.aoe.engine;

/** All heroes of the living city. A player can have each of them one time. A second copy gives shards. */
public enum HeroType {
    DEX("Dex", Rarity.RARE, Crewmark.BREAKER, Talent.ATTACK, Perk.GATHER, "Courier. Never late, often followed."),
    MAKO("Mako", Rarity.RARE, Crewmark.GUARD, Talent.TOUGH, Perk.DEFENCE, "Bouncer of the last honest bar."),
    FUSE("Fuse", Rarity.RARE, Crewmark.BREAKER, Talent.ATTACK, Perk.BUILD_COST, "Builds bombs. Also decent bookshelves."),
    PICO("Pico", Rarity.RARE, Crewmark.HACKER, Talent.SPEED, Perk.INCOME, "Fourteen patents, no fixed address."),
    RIVET("Rivet", Rarity.RARE, Crewmark.GUARD, Talent.TOUGH, Perk.BUILD_SPEED, "Welder with two good arms. Both new."),
    JUNO("Juno", Rarity.RARE, Crewmark.HACKER, Talent.LOOT, Perk.GOLD, "Counts your money before you do."),
    UMBRA("Umbra", Rarity.EPIC, Crewmark.HACKER, Talent.SPEED, Perk.BUILD_SPEED, "Runs the city from a room without windows."),
    VESPER("Vesper", Rarity.EPIC, Crewmark.HACKER, Talent.LOOT, Perk.INCOME, "Sang for the rich, then read their mail."),
    KESTREL("Kestrel", Rarity.EPIC, Crewmark.BREAKER, Talent.ATTACK, Perk.GATHER, "Jumps first. The parachute is optional."),
    BASTION("Bastion", Rarity.EPIC, Crewmark.GUARD, Talent.TOUGH, Perk.DEFENCE, "Held Rust Market alone for nine nights."),
    TORQUE("Torque", Rarity.EPIC, Crewmark.BREAKER, Talent.ATTACK, Perk.BUILD_COST, "Every engine in the city owes her a favour."),
    HALO("Halo", Rarity.EPIC, Crewmark.GUARD, Talent.TOUGH, Perk.GOLD, "Street medic. Sends the bill to NovaCorp."),
    NYX("Nyx Zero", Rarity.LEGENDARY, Crewmark.HACKER, Talent.SPEED, Perk.BUILD_SPEED, "Deleted herself from every camera on Earth."),
    RAIJIN("Raijin", Rarity.LEGENDARY, Crewmark.BREAKER, Talent.ATTACK, Perk.GATHER, "The blackout of '71 has his name."),
    EMPRESS("Empress Lin", Rarity.LEGENDARY, Crewmark.GUARD, Talent.TOUGH, Perk.INCOME, "Owns nothing. Everybody pays her rent."),
    SAINT("Old Saint", Rarity.LEGENDARY, Crewmark.BREAKER, Talent.LOOT, Perk.GOLD, "Robbed the same bank eleven times.");

    /** Three heroes with the same mark make a stronger squad. */
    public enum Crewmark {
        BREAKER("Breaker"), GUARD("Guard"), HACKER("Hacker");

        public final String label;

        Crewmark(String label) {
            this.label = label;
        }
    }

    public final String label;
    public final Rarity rarity;
    public final Crewmark mark;
    public final Talent talent;
    public final Perk perk;
    public final String story;

    HeroType(String label, Rarity rarity, Crewmark mark, Talent talent, Perk perk, String story) {
        this.label = label;
        this.rarity = rarity;
        this.mark = mark;
        this.talent = talent;
        this.perk = perk;
        this.story = story;
    }

    /** 1 for a rare hero, 1.5 for an epic one, 2 for a legendary one. */
    double strength() {
        return 0.5 + 0.5 * rarity.ordinal();
    }
}
