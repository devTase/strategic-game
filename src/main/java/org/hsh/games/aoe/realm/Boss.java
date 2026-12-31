package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;

/**
 * The large enemies. Each one is on the map only one time, and everybody hears where it is. {@code army} is the number
 * of soldiers that a town needs against it, {@code blast} the distance in which a hit hurts everybody, or 0.
 */
public enum Boss {
    GREAT_BEAR(Kind.GREAT_BEAR, Age.DARK, 8, 0, new Price(300, 0, 200, 0), 10, false, null, 0),
    GULPMAW(Kind.GULPMAW, Age.DARK, 9, 0, new Price(350, 0, 200, 0), 10, false, null, 0),
    BANDIT_QUEEN(Kind.BANDIT_QUEEN, Age.FEUDAL, 14, 0, new Price(0, 0, 400, 0), 12, false, Kind.BANDIT_ARCHER, 3),
    BONE_KING(Kind.BONE_KING, Age.GUILDS, 20, 0, new Price(0, 0, 500, 300), 15, true, Kind.SKELETON, 5),
    STONE_GIANT(Kind.STONE_GIANT, Age.CASTLES, 26, 1.4, new Price(0, 0, 600, 600), 20, true, null, 0),
    OGRE_KING(Kind.OGRE_KING, Age.FAITH, 30, 1.3, new Price(600, 0, 700, 0), 25, true, Kind.OGRE, 2),
    DRAGON(Kind.DRAGON, Age.KNIGHTS, 34, 1.6, new Price(0, 0, 1200, 0), 30, true, null, 0),
    GAZER(Kind.GAZER, Age.CROWN, 36, 1.4, new Price(0, 0, 1400, 400), 35, true, null, 0),
    /** The titans come for a short time, and only one of them is on the map. */
    TREANT(Kind.TREANT, Age.FEUDAL, 50, 1.3, new Price(0, 900, 900, 0), 40, true, null, 0),
    HYDRA(Kind.HYDRA, Age.CASTLES, 75, 1.3, new Price(900, 0, 1800, 0), 60, true, null, 0),
    COLOSSUS(Kind.COLOSSUS, Age.CROWN, 80, 1.5, new Price(0, 0, 2800, 1400), 90, true, null, 0),
    SLUDGE(Kind.SLUDGE, Age.POWDER, 75, 1.5, new Price(1500, 0, 3400, 800), 110, true, null, 0),
    /** It never leaves the {@link Throne}. */
    GNASH(Kind.GNASH, Age.KNIGHTS, 65, 1.5, new Price(600, 0, 1500, 400), 50, true, Kind.IMP, 3);

    /** More health for each age after the first one of a titan. */
    private static final double GROWTH = .3;

    public final Kind kind;
    public final Age age;
    public final int army;
    final double blast;
    public final Price loot;
    public final int gems;
    /** The chest that comes with the loot. */
    public final boolean isRoyal;
    /** Who stands around it. Null for nobody. */
    final Kind guard;
    final int guards;

    Boss(Kind kind, Age age, int army, double blast, Price loot, int gems, boolean isRoyal, Kind guard, int guards) {
        this.kind = kind;
        this.age = age;
        this.army = army;
        this.blast = blast;
        this.loot = loot;
        this.gems = gems;
        this.isRoyal = isRoyal;
        this.guard = guard;
        this.guards = guards;
    }

    /** Null if this kind is not a boss. */
    static Boss of(Kind kind) {
        return switch (kind) {
            case GREAT_BEAR -> GREAT_BEAR;
            case BANDIT_QUEEN -> BANDIT_QUEEN;
            case BONE_KING -> BONE_KING;
            case STONE_GIANT -> STONE_GIANT;
            case DRAGON -> DRAGON;
            case TREANT -> TREANT;
            case HYDRA -> HYDRA;
            case COLOSSUS -> COLOSSUS;
            case GULPMAW -> GULPMAW;
            case OGRE_KING -> OGRE_KING;
            case GAZER -> GAZER;
            case SLUDGE -> SLUDGE;
            case GNASH -> GNASH;
            default -> null;
        };
    }

    /** The three strongest ones that a town of this age can expect. */
    static List<Boss> in(Age age) {
        List<Boss> all = Arrays.stream(values()).filter(b -> b.isRoaming() && b.age.compareTo(age) <= 0).toList();
        return all.subList(Math.max(0, all.size() - 3), all.size());
    }

    /** The health of a titan in this age. */
    int health(Age now) {
        return (int) Math.round(kind.hp * (1 + GROWTH * (now.ordinal() - age.ordinal())));
    }

    /** So strong that two towns must fight it together. */
    public boolean isTitan() {
        return compareTo(TREANT) >= 0 && this != GNASH;
    }

    /** It appears somewhere on the map, and a stronger one can take its place. */
    boolean isRoaming() {
        return !isTitan() && this != GNASH;
    }

    /** The strongest titan for this age, or null. */
    static Boss titan(Age age) {
        return Arrays.stream(values()).filter(b -> b.isTitan() && b.age.compareTo(age) <= 0).reduce((a, b) -> b).orElse(null);
    }
}
