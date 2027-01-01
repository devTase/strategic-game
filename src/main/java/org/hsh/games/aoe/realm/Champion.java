package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;

/**
 * All heroes of the game. The numbers are for level 1 without things. Two heroes can share a talent or a power, but
 * never both. A mythic hero has a power that nobody else has.
 */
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
    CEDRIC("Sir Cedric", "Stormblade", Rarity.LEGENDARY, Talent.BANNER, Power.STORM, 320, 24, 4, 0),
    PIP("Pip", "the Stable Boy", Rarity.COMMON, Talent.SWIFT, Power.HARVEST, 115, 9, 0, 0),
    MARTHA("Martha", "of the Mill", Rarity.COMMON, Talent.STEWARD, Power.PRAYER, 145, 8, 1, 0),
    EDMUND("Edmund", "the Fletcher", Rarity.COMMON, Talent.SWIFT, Power.VOLLEY, 120, 9, 0, 5),
    GODA("Goda", "the Herbalist", Rarity.COMMON, Talent.HEALER, Power.HARVEST, 130, 8, 0, 0),
    BALDWIN("Baldwin", "the Watchman", Rarity.COMMON, Talent.SHIELD, Power.SNARE, 165, 9, 2, 0),
    TILDA("Tilda", "the Trapper", Rarity.COMMON, Talent.HUNTER, Power.WIND, 125, 10, 0, 5),
    OSRIC("Osric", "the Mason", Rarity.COMMON, Talent.STEWARD, Power.MEND, 165, 10, 1, 0),
    JORY("Jory", "the Fisher", Rarity.COMMON, Talent.GOLDHAND, Power.SNARE, 140, 9, 1, 0),
    LEOFRIC("Leofric", "the Miner", Rarity.RARE, Talent.BREAKER, Power.GOLD, 210, 13, 2, 0),
    SUNNIVA("Sunniva", "Snowfoot", Rarity.RARE, Talent.SWIFT, Power.FROST, 145, 12, 1, 5),
    BARNABY("Barnaby", "the Peddler", Rarity.RARE, Talent.GOLDHAND, Power.WIND, 170, 11, 1, 0),
    RAGNA("Ragna", "Ironbraid", Rarity.RARE, Talent.SHIELD, Power.MEND, 220, 12, 3, 0),
    FULK("Fulk", "the Falconer", Rarity.RARE, Talent.HUNTER, Power.GOLD, 140, 13, 0, 6),
    ELSWYTH("Sister Elswyth", "of the Abbey", Rarity.RARE, Talent.HEALER, Power.WALL, 175, 10, 2, 0),
    MORCANT("Morcant", "the Piper", Rarity.RARE, Talent.SWIFT, Power.BANNER, 165, 11, 1, 0),
    ZAHRA("Zahra", "of the Dunes", Rarity.RARE, Talent.SWIFT, Power.SNARE, 150, 13, 1, 5),
    ALARIC("Alaric", "Wolfsbane", Rarity.EPIC, Talent.HUNTER, Power.STORM, 240, 17, 2, 0),
    BRYNJA("Brynja", "Bearheart", Rarity.EPIC, Talent.BREAKER, Power.BANNER, 265, 17, 2, 0),
    CASSIAN("Cassian", "the Duelist", Rarity.EPIC, Talent.SWIFT, Power.GOLD, 215, 19, 1, 0),
    THEODORA("Abbess Theodora", "the Wise", Rarity.EPIC, Talent.HEALER, Power.BANNER, 220, 14, 2, 0),
    GWENDOLYN("Gwenda", "Silverbow", Rarity.EPIC, Talent.BANNER, Power.VOLLEY, 195, 17, 1, 6),
    TORSTEN("Torsten", "Stonefist", Rarity.EPIC, Talent.SHIELD, Power.QUAKE, 285, 15, 4, 0),
    RASHID("Rashid", "the Astronomer", Rarity.EPIC, Talent.STEWARD, Power.STORM, 190, 16, 1, 5),
    IVETTE("Ivette", "Nightcloak", Rarity.EPIC, Talent.BREAKER, Power.SNARE, 205, 18, 1, 0),
    ALDRIC("Lord Aldric", "the Unbroken", Rarity.LEGENDARY, Talent.SHIELD, Power.BANNER, 340, 20, 5, 0),
    FREYDIS("Freydis", "Winterborn", Rarity.LEGENDARY, Talent.BREAKER, Power.FROST, 300, 23, 3, 0),
    KASIMIR("Prince Kasimir", "the Golden", Rarity.LEGENDARY, Talent.GOLDHAND, Power.BANNER, 280, 22, 3, 0),
    ELEANOR("Lady Eleanor", "of the Roses", Rarity.LEGENDARY, Talent.HEALER, Power.VOLLEY, 240, 21, 2, 6),
    WULFGAR("Wulfgar", "the Old Wolf", Rarity.LEGENDARY, Talent.HUNTER, Power.QUAKE, 310, 24, 3, 0),
    ORLA("Orla", "Stormcaller", Rarity.LEGENDARY, Talent.SWIFT, Power.STORM, 250, 22, 2, 5),
    AURELIA("Aurelia", "of the Rising Sun", Rarity.MYTHIC, Talent.HEALER, Power.DAWN, 360, 27, 4, 0),
    MORWEN("Morwen", "the Pale Rider", Rarity.MYTHIC, Talent.BREAKER, Power.REAP, 380, 30, 4, 0),
    BRANOK("King Branok", "under the Mountain", Rarity.MYTHIC, Talent.SHIELD, Power.METEOR, 430, 28, 6, 0),
    LINNEA("Linnea", "of the Greenwood", Rarity.MYTHIC, Talent.STEWARD, Power.ROOTS, 320, 27, 3, 6),
    VALDRIC("Valdric", "the Dragon's Son", Rarity.MYTHIC, Talent.BANNER, Power.EMBERS, 400, 31, 5, 0),
    OPHIRA("Ophira", "of the Hours", Rarity.MYTHIC, Talent.SWIFT, Power.HOURGLASS, 310, 28, 3, 6),
    /** The friends of the story: see {@link Chapter}. No chest and nobody else has them. */
    HESPER("Dame Hesper", "Rook", Rarity.EPIC, Talent.BANNER, Power.WALL, 275, 17, 4, 0),
    OONA("Oona", "Marl", Rarity.LEGENDARY, Talent.HEALER, Power.STORM, 290, 22, 2, 0);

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

    /** The ones that chance can bring: all of this category without the friends of the story. */
    static List<Champion> of(Rarity rarity) {
        return Arrays.stream(values()).filter(c -> c.rarity == rarity && !c.isFromStory()).toList();
    }

    boolean isFromStory() {
        return this == HESPER || this == OONA;
    }
}
