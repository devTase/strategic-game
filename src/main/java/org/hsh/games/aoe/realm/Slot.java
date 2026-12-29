package org.hsh.games.aoe.realm;

/** The places for things on a hero. The names are in the order of {@link Rarity}. */
public enum Slot {
    WEAPON("Weapon", "Old Blade", "Steel Blade", "Moonlit Blade", "Kingmaker"),
    ARMOUR("Armour", "Leather Coat", "Chain Coat", "Lion Plate", "Dragonscale"),
    BOOTS("Boots", "Worn Boots", "Rider's Boots", "Boots of the Wind", "Boots of the Stag"),
    CHARM("Charm", "Wooden Charm", "Silver Ring", "Ruby Amulet", "Heart of the Valley");

    public final String label;
    private final String[] names;

    Slot(String label, String... names) {
        this.label = label;
        this.names = names;
    }

    String name(Rarity rarity) {
        return names[rarity.ordinal()];
    }
}
