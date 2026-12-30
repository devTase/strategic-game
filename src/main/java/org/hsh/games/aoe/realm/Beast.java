package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;

/** The animals that hatch from eggs. {@link Kind} has their numbers for level 1. {@code minutes} is the time in the egg. */
public enum Beast {
    WOLF(Kind.TAME_WOLF, Rarity.COMMON, "Fast and brave", "Wolf Cub", "Grey Wolf", "Dire Wolf"),
    FALCON(Kind.FALCON, Rarity.COMMON, "Sees far and hits often", "Fledgling", "Falcon", "Storm Falcon"),
    BEAR(Kind.TAME_BEAR, Rarity.RARE, "Takes many hits", "Bear Cub", "Brown Bear", "Armoured Bear"),
    STAG(Kind.WHITE_STAG, Rarity.RARE, "Heals everybody near it", "White Fawn", "White Stag", "Crowned Stag"),
    GRIFFIN(Kind.GRIFFIN, Rarity.EPIC, "Strong and very fast", "Griffin Chick", "Griffin", "Royal Griffin"),
    DRAKE(Kind.DRAKE, Rarity.LEGENDARY, "Its fire burns everybody around the target", "Baby Dragon", "Young Dragon", "Dragon");

    public final Kind kind;
    public final Rarity rarity;
    public final String effect;
    /** Its name in each of the three stages of its life. */
    final List<String> names;

    Beast(Kind kind, Rarity rarity, String effect, String... names) {
        this.kind = kind;
        this.rarity = rarity;
        this.effect = effect;
        this.names = List.of(names);
    }

    static List<Beast> of(Rarity rarity) {
        return Arrays.stream(values()).filter(b -> b.rarity == rarity).toList();
    }

    public String name(int stage) {
        return names.get(stage);
    }
}
