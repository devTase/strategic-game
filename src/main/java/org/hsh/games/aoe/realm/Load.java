package org.hsh.games.aoe.realm;

/** An amount of one resource in the shop. A larger one gives more for each gem. {@link Parcels} has the rules. */
public enum Load {
    CART("Cart", 10, 300),
    WAGON("Wagon", 28, 900),
    CONVOY("Convoy", 70, 2500);

    final String label;
    /** Gems. */
    final int price;
    /** For the first age. */
    final int amount;

    Load(String label, int price, int amount) {
        this.label = label;
        this.price = price;
        this.amount = amount;
    }
}
