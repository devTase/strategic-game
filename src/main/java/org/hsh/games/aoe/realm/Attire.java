package org.hsh.games.aoe.realm;

/**
 * Clothes for the heroes: a colour for the coat, or a complete set. They change no number of the game. A new one needs one
 * line here and its look in {@code attire.js}.
 */
public enum Attire {
    CHALK("Chalk", "#e9e4d8"),
    CHESTNUT("Chestnut", "#5f412a"),
    MOSS("Moss", "#4f5a34"),
    SLATE("Slate", "#7c8794", new Origin("Have 3 things for the museum", Tally.FINDS, 3)),
    CHARCOAL("Charcoal", "#34363c", new Origin("Defeat a boss of a dungeon", Tally.DENS, 1)),
    WINE("Wine", "#6b2233", new Origin("Win 3 duels in the arena", Tally.WINS, 3)),
    INK("Ink", "#232c4a", beauty(Beauty.FRIENDLY_VILLAGE)),
    ICE("Ice", "#c4d6dd", 15),
    HARVEST_DRESS("Harvest Dress", new Origin("Celebrate 6 festivals", Tally.FEASTS, 6)),
    LANTERN_WATCH("Lantern Watch", new Origin("Hold 8 waves in one siege night", Tally.WAVES, 8)),
    TOURNEY_SILKS("Tourney Silks", new Origin("Reach the rank Champion in the arena", Tally.RANK, Rank.CHAMPION.ordinal())),
    LAMP_MINER("Lamp Miner", new Origin("Defeat 12 bosses of dungeons", Tally.DENS, 12)),
    TITAN_HIDE("Titan Hide", new Origin("Defeat 3 titans", Tally.TITANS, 3)),
    HEARTH_KEEPER("Hearth Keeper", new Origin("Complete 8 chapters of the story", Tally.CHAPTERS, 8)),
    CROWN_GARDENER("Crown Gardener", beauty(Beauty.FAIR_TOWN)),
    MOONLIT_MASQUE("Moonlit Masque", null, 60);

    public final String label;
    /** The colour of the coat, or null for a set. */
    final String tone;
    final int gems;
    /** Null for clothes that the town has from the start or can buy. */
    final Origin origin;

    /** A colour that the town has from the start. */
    Attire(String label, String tone) {
        this(label, tone, 0, null);
    }

    Attire(String label, String tone, int gems) {
        this(label, tone, gems, null);
    }

    Attire(String label, String tone, Origin origin) {
        this(label, tone, 0, origin);
    }

    Attire(String label, Origin origin) {
        this(label, null, 0, origin);
    }

    Attire(String label, String tone, int gems, Origin origin) {
        this.label = label;
        this.tone = tone;
        this.gems = gems;
        this.origin = origin;
    }

    boolean isFromStart() {
        return gems == 0 && origin == null;
    }

    private static Origin beauty(Beauty level) {
        return new Origin("Make your town a " + level.label, Tally.BEAUTY, level.ordinal() + 1);
    }
}
