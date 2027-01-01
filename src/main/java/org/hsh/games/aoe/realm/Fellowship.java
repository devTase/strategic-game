package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** All that a town has and knows about clans. Only the player joins one. {@link Clans} has the rules. */
final class Fellowship implements Serializable {
    private static final long serialVersionUID = 1;

    /** The food or wood that a member asks for, until a tick. */
    record Plea(int town, Stuff stuff, int until) implements Serializable {
    }

    /** The end of a boss, until the player saw it. {@code chest} is null if there was none. The shares are {town, percent, gold}. */
    record Fall(int number, Behemoth boss, boolean isWon, int percent, int gold, int gems, Goods chest, List<List<Integer>> shares) implements Serializable {
    }

    /** The clan of the town, or null, and the other clans that the player knows. */
    Clan clan;
    final List<Clan> others = new ArrayList<>();
    int lastClan;
    /** The last real day, or 0 before the first one, and the first day on which the player can join a clan again. */
    long day;
    long freeDay;
    /** Null while no boss is there. */
    Chase chase;
    int chases;
    /** The attacks that each town of the clan has left today. */
    final Map<Integer, Integer> left = new LinkedHashMap<>();
    /** The next member attacks at this tick. */
    int strikeAt;
    /** The player can ask for help again from this tick on. */
    int askAt;
    Plea plea;
    int pleaAt;
    /** The fight of the player with the boss, or null. */
    Ordeal ordeal;
    int ordeals;
    final List<Fall> falls = new ArrayList<>();
    /** The clan has its own chance, so it changes nothing for the rivals. */
    Random luck;

    int left(int town) {
        return left.getOrDefault(town, 0);
    }
}
