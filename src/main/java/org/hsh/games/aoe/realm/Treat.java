package org.hsh.games.aoe.realm;

/** What waits at one step of a {@link Saga}. */
public enum Treat {
    HARVEST("Food and wood", new Price(350, 350, 0, 0)),
    PURSE("Gold", new Price(0, 0, 350, 0)),
    CART("Gold and stone", new Price(0, 0, 200, 250)),
    GEMS("Gems", null),
    CHEST("A chest", null),
    ROYAL("A royal chest", null),
    EGG("An egg", null),
    ROYAL_EGG("A rare egg", null),
    PIECE("A piece of a treasure map", null),
    FRIEND("A friend", null),
    LAST("The end of the road", null);

    public final String label;
    /** For the first age, or null. */
    final Price loot;

    Treat(String label, Price loot) {
        this.label = label;
        this.loot = loot;
    }

    /** True if the Crown Pass gives it more than one time. An egg needs a nest, and a friend comes one time. */
    boolean repeats() {
        return this != EGG && this != ROYAL_EGG && this != FRIEND && this != LAST;
    }
}
