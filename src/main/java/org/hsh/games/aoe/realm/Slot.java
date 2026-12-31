package org.hsh.games.aoe.realm;

/** The places for things on a hero. The names are in the order of {@link Rarity}. */
public enum Slot {
    WEAPON("Weapon", 10, Part.IRON, Part.BONE, "Old Blade", "Steel Blade", "Moonlit Blade", "Kingmaker"),
    ARMOUR("Armour", 12, Part.HIDE, Part.IRON, "Leather Coat", "Chain Coat", "Lion Plate", "Dragonscale"),
    BOOTS("Boots", 6, Part.HIDE, Part.BONE, "Worn Boots", "Rider's Boots", "Boots of the Wind", "Boots of the Stag"),
    CHARM("Charm", 5, Part.BONE, Part.HIDE, "Wooden Charm", "Silver Ring", "Ruby Amulet", "Heart of the Valley");

    public final String label;
    /** What one point of power is worth, beside the {@link Buff}s. */
    final double value;
    /** What the smith needs most for it, and what else. */
    final Part first;
    final Part second;
    private final String[] names;

    Slot(String label, double value, Part first, Part second, String... names) {
        this.label = label;
        this.value = value;
        this.first = first;
        this.second = second;
        this.names = names;
    }

    String name(Rarity rarity) {
        return names[rarity.ordinal()];
    }
}
