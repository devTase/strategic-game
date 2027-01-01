package org.hsh.games.aoe.realm;

import java.util.List;

/**
 * An event of the week. Each one asks for different work, and brings its own {@link Toy} to the land around the town. Its
 * last step gives a frame for the picture of the player and an ornament for the town: see {@link Fairs}.
 */
public enum Jubilee {
    TABLE("The Long Table", "The whole town cooks for one table that is too long for every house.", "Stubborn turnip", "Wheat Wreath", Ornament.FEAST_TABLE, Stuff.FOOD,
            List.of(new Way(Merit.FOOD, 100, 4), new Way(Merit.WOOD, 100, 2))),
    MILESTONE("Past the Last Milestone", "Who knows what is behind the hill? This week the town wants to know.", "Crooked signpost", "Compass Rose", Ornament.STAR_GLOBE, Stuff.WOOD,
            List.of(new Way(Merit.LAND, 100, 1), new Way(Merit.CHEST, 1, 15), new Way(Merit.MISSION, 1, 15), new Way(Merit.DUNGEON, 1, 6))),
    HAMMER("Hammer and Rope", "The masons of the land come to see who builds best.", "Swinging stone", "Carved Stone", Ornament.MASONS_CRANE, Stuff.STONE,
            List.of(new Way(Merit.BUILD, 1, 5), new Way(Merit.LEVEL, 1, 5), new Way(Merit.STONE, 50, 3), new Way(Merit.WOOD, 100, 2))),
    HORNS("Horns at Dawn", "A white stag walks through the land, and everybody wants to see him one time.", "Silver tracks", "Silver Antlers", Ornament.WHITE_STAG, Stuff.FOOD,
            List.of(new Way(Merit.WILD, 1, 3), new Way(Merit.DEER, 1, 5), new Way(Merit.BOSS, 1, 30))),
    LANTERNS("The Lantern Market", "The stalls stay open all night, and the road to them is full of light.", "Player of cups", "Ring of Lanterns", Ornament.LANTERN_ARCH, Stuff.GOLD,
            List.of(new Way(Merit.GOLD, 100, 5), new Way(Merit.LOAD, 1, 6), new Way(Merit.BUY, 1, 20))),
    LANCE("The Broken Lance", "Seven days for all who want to show their courage.", "Straw knight", "Crossed Lances", Ornament.TROPHY_OF_LANCES, Stuff.GOLD,
            List.of(new Way(Merit.FIGHT, 1, 1), new Way(Merit.SOLDIERS, 1, 1), new Way(Merit.DUEL, 1, 10), new Way(Merit.WAR, 1, 40)));

    public final String label;
    final String text;
    /** The small thing on the map, the frame and the ornament. */
    final String toy;
    final String frame;
    final Ornament ornament;
    /** What a toy gives besides its points. */
    final Stuff stuff;
    final List<Way> ways;

    Jubilee(String label, String text, String toy, String frame, Ornament ornament, Stuff stuff, List<Way> ways) {
        this.label = label;
        this.text = text;
        this.toy = toy;
        this.frame = frame;
        this.ornament = ornament;
        this.stuff = stuff;
        this.ways = ways;
    }

    Jubilee next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** Each full {@code share} of the work gives the points. A later age needs more of a resource. */
    record Way(Merit merit, int share, int points) {
        int share(Lord lord) {
            return merit.duty != null && merit.duty.grows ? Merchant.scaled(lord, share) : share;
        }
    }
}
