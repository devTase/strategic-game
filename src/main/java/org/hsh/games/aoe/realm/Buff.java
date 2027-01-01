package org.hsh.games.aoe.realm;

import java.util.EnumSet;
import java.util.Set;

/**
 * What a thing gives a hero besides its own power. {@code base} is the amount of a common thing in percent, or in points
 * for armour, and {@code value} what one of them is worth beside one attack, which counts 10. New ones go to the end.
 */
public enum Buff {
    ATTACK("Fierce", "attack", 3, 4),
    HEALTH("Sturdy", "health", 3, 4),
    ARMOUR("Hard", "armour", 1, 15),
    SPEED("Swift", "speed", 3, 3),
    HASTE("Wise", "faster power", 5, 2),
    LUCK("Lucky", "materials from enemies", 10, .5),
    BEASTS("Hunter's", "against animals", 8, 1),
    UNDEAD("Holy", "against the dead and demons", 8, 1),
    GIANTS("Giant", "against trolls, ogres and giants", 8, 1),
    OUTLAWS("Sheriff's", "against bandits and pirates", 8, 1),
    BOSSES("Heroic", "against bosses and titans", 5, 1.5),
    SOLDIERS("War", "against other towns", 6, 1.5);

    private static final Set<Kind> DEAD = EnumSet.of(Kind.SKELETON, Kind.SKELETON_ARCHER, Kind.GHOUL, Kind.REAVER, Kind.BONE_KING);
    private static final Set<Kind> LARGE = EnumSet.of(Kind.TROLL, Kind.OGRE, Kind.CYCLOPS, Kind.OGRE_KING, Kind.STONE_GIANT, Kind.COLOSSUS, Kind.GRABB);
    private static final Set<Kind> THIEVES = EnumSet.of(Kind.BANDIT, Kind.BANDIT_ARCHER, Kind.BANDIT_QUEEN, Kind.PIRATE, Kind.WAX_THIEF, Kind.WAX_GUARD, Kind.WAX_HOUSE, Kind.RUSK);
    /** The amount grows by these factors with the {@link Rarity} of the thing. */
    private static final double[] GROWTH = {1, 1.5, 2.2, 3};

    /** The first word in the name of a thing. */
    final String word;
    private final String text;
    private final int base;
    final double value;

    Buff(String word, String text, int base, double value) {
        this.word = word;
        this.text = text;
        this.base = base;
        this.value = value;
    }

    /** {@code luck} is between 0 and 1. */
    int amount(Rarity rarity, double luck) {
        // Each point stops a part of all hits, so more of them would make a hero safe from soldiers.
        if (this == ARMOUR) return rarity.compareTo(Rarity.LEGENDARY) < 0 ? 1 : 2;
        return Math.max(1, (int) Math.round(base * GROWTH[rarity.ordinal()] * (.8 + .4 * luck)));
    }

    /** True if this one makes a hit on such an enemy harder. */
    boolean isAgainst(Kind enemy) {
        return switch (this) {
            case BEASTS -> enemy.isBeast();
            case UNDEAD -> DEAD.contains(enemy) || enemy.isDemon();
            case GIANTS -> LARGE.contains(enemy);
            case OUTLAWS -> THIEVES.contains(enemy);
            case BOSSES -> Boss.of(enemy) != null;
            case SOLDIERS -> enemy.home != null || enemy == Kind.HERO;
            default -> false;
        };
    }

    String effect(int amount) {
        return "+" + amount + (this == ARMOUR ? " " : "% ") + text;
    }
}
