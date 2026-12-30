package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;

/** The groups of enemies that appear on the map. The age of the nearest town decides which ones can come. */
enum Pack {
    WOLVES(Kind.WOLF, Age.DARK, Age.CASTLES, 2, 3),
    BOARS(Kind.BOAR, Age.DARK, Age.FAITH, 1, 2),
    BANDITS(Kind.BANDIT, Age.DARK, Age.FAITH, 2, 3),
    BANDIT_ARCHERS(Kind.BANDIT_ARCHER, Age.FEUDAL, Age.KNIGHTS, 2, 3),
    BEARS(Kind.BEAR, Age.FEUDAL, Age.STEEL, 1, 2),
    SKELETONS(Kind.SKELETON, Age.FEUDAL, Age.GOLDEN, 3, 4),
    SKELETON_ARCHERS(Kind.SKELETON_ARCHER, Age.GUILDS, Age.GOLDEN, 2, 3),
    SPIDERS(Kind.SPIDER, Age.GUILDS, Age.GOLDEN, 2, 4),
    TROLLS(Kind.TROLL, Age.CASTLES, Age.GOLDEN, 1, 2),
    TOADS(Kind.TOAD, Age.DARK, Age.KNIGHTS, 1, 2),
    OGRES(Kind.OGRE, Age.GUILDS, Age.GOLDEN, 1, 2),
    CYCLOPES(Kind.CYCLOPS, Age.KNIGHTS, Age.GOLDEN, 1, 1);

    /** One more enemy in a group for this many ages after its first one. */
    private static final int AGES_FOR_ONE_MORE = 3;

    final Kind kind;
    private final Age from;
    private final Age last;
    final int least;
    final int most;

    Pack(Kind kind, Age from, Age last, int least, int most) {
        this.kind = kind;
        this.from = from;
        this.last = last;
        this.least = least;
        this.most = most;
    }

    static List<Pack> in(Age age) {
        return Arrays.stream(values()).filter(p -> p.from.compareTo(age) <= 0 && p.last.compareTo(age) >= 0).toList();
    }

    int more(Age age) {
        return (age.ordinal() - from.ordinal()) / AGES_FOR_ONE_MORE;
    }
}
