package org.hsh.games.aoe.engine;

/** A box with random contents. */
public enum Cache {
    STREET("Street cache", Rarity.COMMON, 0.3, 3, 0.35, 0), CHROME("Chrome case", Rarity.RARE, 1, 10, 1, 0.25),
    GOLD("Black gold vault", Rarity.EPIC, 3, 30, 2, 1), PRISM("Prism core", Rarity.LEGENDARY, 8, 100, 3, 3);

    public final String label;
    public final Rarity rarity;
    /** Goods, measured in hours of the income of the player. */
    final double hours;
    final int diamonds;
    /** Pieces of equipment and tickets. A fraction is a chance. */
    final double gear;
    final double tickets;

    Cache(String label, Rarity rarity, double hours, int diamonds, double gear, double tickets) {
        this.label = label;
        this.rarity = rarity;
        this.hours = hours;
        this.diamonds = diamonds;
        this.gear = gear;
        this.tickets = tickets;
    }
}
