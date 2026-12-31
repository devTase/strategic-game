package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** One {@link Buff} of a thing, and how much it gives. */
public record Trait(Buff buff, int amount) implements Serializable {
    /** A common thing has one of them in so many parts of 100. All others have as many as their number in {@link Rarity}. */
    private static final int COMMON = 45;

    /** Two things with the same name can have different ones, but no thing has the same one two times. */
    static List<Trait> roll(Rarity rarity, Random luck) {
        int count = rarity == Rarity.COMMON ? luck.nextInt(100) < COMMON ? 1 : 0 : sure(rarity);
        List<Buff> all = new ArrayList<>(List.of(Buff.values()));
        Collections.shuffle(all, luck);
        return all.stream().limit(count).map(b -> new Trait(b, b.amount(rarity, luck.nextDouble()))).toList();
    }

    /** So many each thing of this category has. */
    static int sure(Rarity rarity) {
        return rarity.ordinal();
    }

    public String effect() {
        return buff.effect(amount);
    }
}
