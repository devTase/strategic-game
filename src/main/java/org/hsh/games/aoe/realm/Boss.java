package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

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
    GNASH(Kind.GNASH, Age.KNIGHTS, 65, 1.5, new Price(600, 0, 1500, 400), 50, true, Kind.IMP, 3),
    /** The bosses of the story. Each one waits at his place, and {@link Chapter} has his prize. */
    RUSK(Kind.RUSK, Age.DARK, 6, 0, Price.FREE, 20, false, null, 0),
    DRIPSNOUT(Kind.DRIPSNOUT, Age.FEUDAL, 12, 0, Price.FREE, 25, true, null, 0),
    GRABB(Kind.GRABB, Age.GUILDS, 18, .8, Price.FREE, 30, false, null, 0),
    TALLOW(Kind.TALLOW, Age.CASTLES, 24, 0, Price.FREE, 35, true, null, 0),
    LAMPBLACK(Kind.LAMPBLACK, Age.FAITH, 28, .8, Price.FREE, 40, false, null, 0),
    REGENT(Kind.REGENT, Age.KNIGHTS, 32, .8, Price.FREE, 45, true, Kind.WAX_GUARD, 2),
    LONG_THREAD(Kind.LONG_THREAD, Age.STEEL, 36, .8, Price.FREE, 50, true, null, 0),
    TALLOW_LAST(Kind.TALLOW_LAST, Age.GOLDEN, 40, .8, Price.FREE, 60, false, null, 0);

    /** More health for each age after the first one of a titan. */
    private static final double GROWTH = .3;
    private static final Map<Kind, Boss> BY_KIND = new EnumMap<>(Kind.class);

    static {
        for (Boss boss : values()) BY_KIND.put(boss.kind, boss);
    }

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
        return BY_KIND.get(kind);
    }

    /** The three strongest ones that a town of this age can expect. A rare one is not in this list. */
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
        return compareTo(TREANT) >= 0 && compareTo(GNASH) < 0;
    }

    /** It appears somewhere on the map, and a stronger one can take its place. */
    boolean isRoaming() {
        return compareTo(TREANT) < 0 && !isRare();
    }

    /** Many games end before it comes. It stays for a short time, and nobody takes its place. */
    public boolean isRare() {
        return this == DRAGON;
    }

    /** The strongest titan for this age, or null. */
    static Boss titan(Age age) {
        return Arrays.stream(values()).filter(b -> b.isTitan() && b.age.compareTo(age) <= 0).reduce((a, b) -> b).orElse(null);
    }
}
