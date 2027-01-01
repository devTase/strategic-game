package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/** The animals that hatch from eggs. {@link Kind} has their numbers for level 1. {@code minutes} is the time in the egg. */
public enum Beast {
    WOLF(Kind.TAME_WOLF, Rarity.COMMON, "Fast and brave", null, "Wolf Cub", "Grey Wolf", "Dire Wolf"),
    FALCON(Kind.FALCON, Rarity.COMMON, "Sees far and hits often", null, "Fledgling", "Falcon", "Storm Falcon"),
    BEAR(Kind.TAME_BEAR, Rarity.RARE, "Takes many hits", null, "Bear Cub", "Brown Bear", "Armoured Bear"),
    STAG(Kind.WHITE_STAG, Rarity.RARE, "Heals everybody near it", null, "White Fawn", "White Stag", "Crowned Stag"),
    GRIFFIN(Kind.GRIFFIN, Rarity.EPIC, "Strong and very fast", null, "Griffin Chick", "Griffin", "Royal Griffin"),
    DRAKE(Kind.DRAKE, Rarity.LEGENDARY, "Its fire burns everybody around the target", null, "Baby Dragon", "Young Dragon", "Dragon"),
    RAVEN(Kind.TAME_RAVEN, Rarity.COMMON, "Finds %d gold when your town wins a fight near it", new int[] {2, 3, 5}, "Raven Chick", "Raven", "Old Raven"),
    BADGER(Kind.TAME_BADGER, Rarity.COMMON, "Your villagers near it work %d%% faster", new int[] {15, 22, 30}, "Badger Cub", "Badger", "Great Badger"),
    OWL(Kind.TAME_OWL, Rarity.COMMON, "Its hero learns %d%% more from a fight", new int[] {30, 45, 60}, "Owlet", "Owl", "Wise Owl"),
    BOAR(Kind.TAME_BOAR, Rarity.COMMON, "Hits up to %d%% harder when it is hurt", new int[] {60, 90, 130}, "Piglet", "Tusker", "Great Tusker"),
    LYNX(Kind.TAME_LYNX, Rarity.RARE, "Its hero and squad see %d tiles farther", new int[] {2, 3, 4}, "Lynx Kitten", "Lynx", "Shadow Lynx"),
    TORTOISE(Kind.TORTOISE, Rarity.RARE, "Takes %d%% of the hits for its hero", new int[] {25, 35, 50}, "Little Shell", "Tortoise", "Giant Tortoise"),
    TOAD(Kind.WART_TOAD, Rarity.RARE, "Its bite poisons: %d damage each second", new int[] {2, 3, 5}, "Wart Tadpole", "Warty Toad", "Grand Wart"),
    RAM(Kind.TAME_RAM, Rarity.RARE, "Its hero and squad hit buildings %d%% harder", new int[] {20, 35, 50}, "Lamb", "Ram", "Iron Horn"),
    GOLEM(Kind.MOSS_GOLEM, Rarity.EPIC, "Repairs your buildings near it, %d health each second", new int[] {4, 7, 11}, "Pebble", "Moss Golem", "Hill Golem"),
    FOX(Kind.THREE_TAILS, Rarity.EPIC, "Its hero gets the power back %d%% sooner", new int[] {15, 25, 35}, "Fox Kit", "Three-Tailed Fox", "Moon Fox"),
    SERPENT(Kind.LAND_SERPENT, Rarity.EPIC, "Enemies near it walk %d%% slower", new int[] {20, 30, 40}, "Sea Worm", "Sea Serpent", "Tide Serpent"),
    UNICORN(Kind.TAME_UNICORN, Rarity.LEGENDARY, "Your soldiers near it have %d more armour", new int[] {1, 2, 3}, "Unicorn Foal", "Unicorn", "Silver Unicorn"),
    PHOENIX(Kind.PHOENIX, Rarity.LEGENDARY, "Its hero stands up again with %d%% of the health", new int[] {30, 50, 70}, "Ember Chick", "Phoenix", "Sun Phoenix"),
    GRUMBLER(Kind.GRUMBLER, Rarity.LEGENDARY, "Its great burp stops enemies near it for %d seconds", new int[] {2, 3, 4}, "Little Grumble", "Grumbler", "Grandfather Grumble"),
    /** Only the story brings her: see {@link Chapter}. She never comes out of an egg. */
    SOOT(Kind.HEARTH_CAT, Rarity.EPIC, "Enemies near her hit %d%% softer", new int[] {10, 15, 20}, "Soot Kitten", "Hearth Cat", "Great Hearth Cat");

    public final Kind kind;
    public final Rarity rarity;
    private final String effect;
    /** The number of its effect in each stage, or null. */
    private final int[] amounts;
    /** Its name in each of the three stages of its life. */
    final List<String> names;

    Beast(Kind kind, Rarity rarity, String effect, int[] amounts, String... names) {
        this.kind = kind;
        this.rarity = rarity;
        this.effect = effect;
        this.amounts = amounts;
        this.names = List.of(names);
    }

    /** The ones that an egg of this category can have. */
    static List<Beast> of(Rarity rarity) {
        return Arrays.stream(values()).filter(b -> b.rarity == rarity && b != SOOT).toList();
    }

    int amount(int stage) {
        return amounts[stage];
    }

    /** What it does, with the number of each stage. */
    public List<String> effects() {
        return IntStream.range(0, names.size()).mapToObj(i -> amounts == null ? effect : effect.formatted(amounts[i])).toList();
    }

    public String name(int stage) {
        return names.get(stage);
    }
}
