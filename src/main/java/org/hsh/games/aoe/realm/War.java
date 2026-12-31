package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * One great battle. It has its own field, clock and chance, so it does not change the map. {@link Warfare} moves it, and
 * {@link Campaigns} begins and ends it.
 */
final class War implements Serializable {
    private static final long serialVersionUID = 1;
    private static final int BLOCKS = 40;
    static final int LEAST = 100;
    private static final int MOST = 500;

    final int number;
    final String foe;
    /** The number of the other town, or -1. The war changes nothing in that town. */
    final int owner;
    /** Null for a town. */
    final Menace menace;
    final Odds odds;
    /** Soldiers of a full block, and the blocks of a full battalion. */
    final int men;
    final int full;
    /** A battalion with few blocks has larger ones, so each army needs the same place. */
    final double size;
    final Field field;
    final Random luck;
    final List<Corps> corps = new ArrayList<>();
    /** The blocks of the own side come first. */
    final List<Block> blocks = new ArrayList<>();
    /** The battle counts its own ticks from the moment when the player begins it. */
    int tick;
    boolean isBegun;
    /** 0 for a pause, 1, 2 or 4. */
    int pace = 1;
    /** The side that won, or -1. The others then run for some moments, until {@code closesAt}. */
    int winner = -1;
    int closesAt;
    boolean isRetreat;
    /** What the town gets, and its losses, when the battle is over. */
    boolean isPaid;
    Price loot = Price.FREE;
    int gems;
    int chests;
    int royals;
    int fallen;
    int beaten;
    /** Wounded soldiers who come home. */
    int saved;
    boolean isNewGlory;

    War(int number, String foe, int owner, Menace menace, Odds odds, int most, long seed) {
        this.number = number;
        this.foe = foe;
        this.owner = owner;
        this.menace = menace;
        this.odds = odds;
        this.men = Math.clamp(most / BLOCKS, LEAST, MOST);
        this.full = Math.max(1, most / men);
        this.size = Math.sqrt((double) BLOCKS / full);
        this.luck = new Random(seed);
        this.field = new Field(luck);
    }

    Corps corps(Block block) {
        return corps.get(block.corps);
    }

    boolean isFight() {
        return isBegun && winner < 0;
    }

    /** Null if there is no such battalion on this side. */
    Corps corps(int id, int side) {
        return id >= 0 && id < corps.size() && corps.get(id).side == side ? corps.get(id) : null;
    }

    /** Soldiers of a side at the start. */
    int start(int side) {
        return corps.stream().filter(c -> c.side == side).mapToInt(c -> c.start).sum();
    }

    /** Soldiers of a side who still fight. */
    double standing(int side) {
        return corps.stream().filter(c -> c.side == side).mapToDouble(c -> c.standing).sum();
    }

    /** Who still lives, also if they ran away. */
    double alive(int side) {
        return corps.stream().filter(c -> c.side == side).mapToDouble(c -> c.men).sum();
    }
}
