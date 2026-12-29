package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;

/**
 * The large enemies. Each one is on the map only one time, and everybody hears where it is. {@code army} is the number
 * of soldiers that a town needs against it, {@code blast} the distance in which a hit hurts everybody, or 0.
 */
public enum Boss {
    GREAT_BEAR(Kind.GREAT_BEAR, Age.DARK, 8, 0, new Price(300, 0, 200, 0), 10, false, null, 0),
    BANDIT_QUEEN(Kind.BANDIT_QUEEN, Age.FEUDAL, 14, 0, new Price(0, 0, 400, 0), 12, false, Kind.BANDIT_ARCHER, 3),
    BONE_KING(Kind.BONE_KING, Age.GUILDS, 20, 0, new Price(0, 0, 500, 300), 15, true, Kind.SKELETON, 5),
    STONE_GIANT(Kind.STONE_GIANT, Age.CASTLES, 26, 1.4, new Price(0, 0, 600, 600), 20, true, null, 0),
    DRAGON(Kind.DRAGON, Age.KNIGHTS, 34, 1.6, new Price(0, 0, 1200, 0), 30, true, null, 0);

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
            default -> null;
        };
    }

    /** The two strongest ones that a town of this age can expect. */
    static List<Boss> in(Age age) {
        List<Boss> all = Arrays.stream(values()).filter(b -> b.age.compareTo(age) <= 0).toList();
        return all.subList(Math.max(0, all.size() - 2), all.size());
    }
}
