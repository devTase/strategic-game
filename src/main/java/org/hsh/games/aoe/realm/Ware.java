package org.hsh.games.aoe.realm;

import java.io.Serializable;

/**
 * One offer of the merchant, for gold or for gems. The prices are before the {@code sale}, which is a part of 100. A load
 * has {@code loot}, a thing {@code gear}, and a card {@code hero}.
 */
public record Ware(int id, Goods goods, Price loot, Gear gear, Champion hero, int sale, int fullGold, int fullGems, boolean isSold) implements Serializable {
    public int gold() {
        return (int) Math.ceil(fullGold * (100 - sale) / 100.0);
    }

    public int gems() {
        return (int) Math.ceil(fullGems * (100 - sale) / 100.0);
    }

    Ware sold() {
        return new Ware(id, goods, loot, gear, hero, sale, fullGold, fullGems, true);
    }

    Ware cheaper(int percent) {
        return new Ware(id, goods, loot, gear, hero, percent, fullGold, fullGems, isSold);
    }
}
