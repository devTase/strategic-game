package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.List;

/** An offer in the shop. The normal price is what the same things cost in the permanent part of the shop. */
public record Deal(String name, List<Prize> prizes, int normalPrice, int price, boolean sold) implements Serializable {
    public int discount() {
        return Math.round(100 - 100f * price / normalPrice);
    }

    Deal asSold() {
        return new Deal(name, prizes, normalPrice, price, true);
    }
}
