package org.hsh.games.aoe.realm;

import static org.hsh.games.aoe.realm.Price.FREE;

/**
 * Something beautiful for the town. It changes no number of the game, closes no tile, and nobody attacks it. A new one
 * needs one line here and its picture in {@code charms.js}.
 */
public enum Ornament {
    GRAVEL_PATH("Gravel Path", Group.WAYS, 1, 1, stone(2)),
    PLANK_PATH("Plank Path", Group.WAYS, 1, 1, wood(3, 0)),
    COBBLED_ROAD("Cobbled Road", Group.WAYS, 1, 2, stone(4)),
    FLOWER_BED("Flower Bed", Group.GARDENS, 1, 2, wood(20, 0)),
    CLIPPED_HEDGE("Clipped Hedge", Group.GARDENS, 1, 1, wood(15, 0)),
    HERB_GARDEN("Herb Garden", Group.GARDENS, 2, 5, new Price(30, 60, 0, 0)),
    BLOSSOM_TREE("Blossom Tree", Group.GARDENS, 1, 3, wood(40, 0)),
    GLOWCAP_RING("Glowcap Ring", Group.GARDENS, 2, 15, new Origin("Defeat 3 bosses of dungeons", Tally.DENS, 3)),
    VILLAGE_FOUNTAIN("Village Fountain", Group.WATER, 2, 8, new Price(0, 0, 60, 120)),
    FOUNDERS_STATUE("Founder's Statue", Group.WATER, 1, 6, new Price(0, 0, 40, 80)),
    SWAN_POND("Swan Pond", Group.WATER, 2, 12, 25),
    KINGS_FOUNTAIN("King's Fountain", Group.WATER, 2, 20, new Origin("Complete the " + Trove.KINGS.label, Tally.KINGS, Trove.KINGS.finds().size())),
    CHAMPIONS_STATUE("Champion's Statue", Group.WATER, 1, 12, new Origin("Reach the rank Gold in the arena", Tally.RANK, Rank.GOLD.ordinal())),
    TITANS_FOOTPRINT("Titan's Footprint", Group.WATER, 3, 25, new Origin("Defeat a titan", Tally.TITANS, 1)),
    STREET_LANTERN("Street Lantern", Group.LIGHTS, 1, 3, wood(20, 15)),
    TOWN_FLAG("Town Flag", Group.LIGHTS, 1, 3, wood(25, 10)),
    RIBBON_POLE("Ribbon Pole", Group.LIGHTS, 2, 10, new Origin("Celebrate 2 festivals", Tally.FEASTS, 2)),
    MOON_ARCH("Moon Arch", Group.LIGHTS, 2, 15, new Origin("Hold 5 waves in one siege night", Tally.WAVES, 5)),
    EVERBURNING_BRAZIER("Everburning Brazier", Group.LIGHTS, 1, 15, new Origin("Complete 4 chapters of the story", Tally.CHAPTERS, 4)),
    WOODEN_BENCH("Wooden Bench", Group.YARDS, 1, 2, wood(15, 0)),
    BIRDHOUSE("Birdhouse", Group.YARDS, 1, 2, wood(20, 0)),
    STORY_POLE("Carved Story Pole", Group.YARDS, 1, 8, 15),
    MUSIC_PAVILION("Music Pavilion", Group.YARDS, 3, 18, 40),
    FINDERS_CAIRN("Finder's Cairn", Group.YARDS, 1, 8, new Origin("Open 5 chests on the map", Tally.CHESTS, 5)),
    FEAST_TABLE("Feast Table", Group.AFAR, 2, 15, Origin.of("Reach the last step of the event The Long Table")),
    STAR_GLOBE("Star Globe", Group.AFAR, 2, 15, Origin.of("Reach the last step of the event Past the Last Milestone")),
    MASONS_CRANE("Mason's Crane", Group.AFAR, 2, 15, Origin.of("Reach the last step of the event Hammer and Rope")),
    WHITE_STAG("White Stag", Group.AFAR, 2, 15, Origin.of("Reach the last step of the event Horns at Dawn")),
    LANTERN_ARCH("Lantern Arch", Group.AFAR, 2, 15, Origin.of("Reach the last step of the event The Lantern Market")),
    TROPHY_OF_LANCES("Trophy of Lances", Group.AFAR, 2, 15, Origin.of("Reach the last step of the event The Broken Lance")),
    PATCHWORK_MAST("Patchwork Mast", Group.AFAR, 2, 12, Origin.of("Find the treasure of the Patchwrights in the unknown sea")),
    HUMMING_STONE("Humming Stone", Group.AFAR, 1, 12, Origin.of("Find the treasure of the Humfolk in the unknown sea")),
    SNAIL_SHELL("Great Snail Shell", Group.AFAR, 2, 12, Origin.of("Find the treasure of the Snailherds in the unknown sea")),
    LETTER_TREE("Letter Tree", Group.AFAR, 2, 12, Origin.of("Find the treasure of the Corkkeepers in the unknown sea"));

    /** The pages of the menu. The last one is for what events and islands bring, and the page shows it only with something in it. */
    public enum Group {
        WAYS("Ways"), GARDENS("Gardens"), WATER("Water and Statues"), LIGHTS("Lights and Flags"), YARDS("Yards"), AFAR("From Far Away");

        public final String label;

        Group(String label) {
            this.label = label;
        }
    }

    /** Only so many of one kind make the town more beautiful, and so many tiles of one kind of way. */
    private static final int COUNTED = 5;
    private static final int COUNTED_TILES = 20;

    public final String label;
    public final Group group;
    public final int size;
    final int beauty;
    final Price price;
    final int gems;
    /** Null for an ornament that the town can buy. */
    final Origin origin;

    Ornament(String label, Group group, int size, int beauty, Price price) {
        this(label, group, size, beauty, price, 0, null);
    }

    Ornament(String label, Group group, int size, int beauty, int gems) {
        this(label, group, size, beauty, FREE, gems, null);
    }

    Ornament(String label, Group group, int size, int beauty, Origin origin) {
        this(label, group, size, beauty, FREE, 0, origin);
    }

    Ornament(String label, Group group, int size, int beauty, Price price, int gems, Origin origin) {
        this.label = label;
        this.group = group;
        this.size = size;
        this.beauty = beauty;
        this.price = price;
        this.gems = gems;
        this.origin = origin;
    }

    boolean isWay() {
        return group == Group.WAYS;
    }

    /** The player draws a line of it. */
    boolean isLine() {
        return isWay() || this == CLIPPED_HEDGE;
    }

    int counted() {
        return isWay() ? COUNTED_TILES : COUNTED;
    }

    private static Price stone(int amount) {
        return new Price(0, 0, 0, amount);
    }

    private static Price wood(int amount, int gold) {
        return new Price(0, amount, gold, 0);
    }
}
