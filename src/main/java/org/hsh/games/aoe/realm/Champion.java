package org.hsh.games.aoe.realm;

/** All heroes of the game. The numbers are for level 1 without things. */
public enum Champion {
    ODO("Odo", "the Reeve", Rarity.COMMON, Talent.STEWARD, Power.HARVEST, 150, 9, 1, 0),
    BERTA("Berta", "of the Forge", Rarity.COMMON, Talent.BREAKER, Power.MEND, 170, 11, 1, 0),
    WYNN("Wynn", "Quickfoot", Rarity.COMMON, Talent.SWIFT, Power.WIND, 120, 9, 0, 5),
    HILDA("Hilda", "the Shepherd", Rarity.COMMON, Talent.HUNTER, Power.SNARE, 140, 10, 1, 0),
    GARRICK("Garrick", "the Wall", Rarity.RARE, Talent.SHIELD, Power.WALL, 230, 11, 3, 0),
    ROWENA("Rowena", "Hawkeye", Rarity.RARE, Talent.HUNTER, Power.VOLLEY, 135, 13, 0, 6),
    TANCRED("Tancred", "Goldhand", Rarity.RARE, Talent.GOLDHAND, Power.GOLD, 180, 13, 2, 0),
    ANSELM("Brother Anselm", "the Kind", Rarity.RARE, Talent.HEALER, Power.PRAYER, 170, 9, 1, 0),
    ISOLDE("Isolde", "of the Lake", Rarity.EPIC, Talent.HEALER, Power.FROST, 200, 15, 2, 5),
    ULRIC("Ulric", "Gatebreaker", Rarity.EPIC, Talent.BREAKER, Power.QUAKE, 270, 18, 2, 0),
    MAERWYN("Queen Maerwyn", "the Bold", Rarity.LEGENDARY, Talent.BANNER, Power.BANNER, 260, 21, 3, 0),
    CEDRIC("Sir Cedric", "Stormblade", Rarity.LEGENDARY, Talent.BANNER, Power.STORM, 320, 24, 4, 0);

    public final String label;
    public final String title;
    public final Rarity rarity;
    public final Talent talent;
    public final Power power;
    final int hp;
    final int attack;
    final int armour;
    /** 0 for a fight hand to hand. */
    public final double reach;

    Champion(String label, String title, Rarity rarity, Talent talent, Power power, int hp, int attack, int armour, double reach) {
        this.label = label;
        this.title = title;
        this.rarity = rarity;
        this.talent = talent;
        this.power = power;
        this.hp = hp;
        this.attack = attack;
        this.armour = armour;
        this.reach = reach;
    }
}
