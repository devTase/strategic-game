package org.hsh.games.aoe.realm;

/** What the blacksmith can make better. Each craft has three levels, and each level needs a later age. */
public enum Craft {
    BLADES("Sharp Blades", "+1 attack for soldiers who fight hand to hand", new Price(100, 0, 80, 0)),
    POINTS("Hard Points", "+1 attack for soldiers with a range", new Price(0, 100, 80, 0)),
    MAIL("Strong Mail", "+1 armour for all soldiers", new Price(150, 0, 60, 0)),
    TOOLS("Better Tools", "Villagers gather 10% faster", new Price(120, 80, 0, 0)),
    CARTS("Hand Carts", "Villagers carry 4 more", new Price(80, 120, 0, 0)),
    WALLS("Thick Walls", "+1 armour and +2 attack for buildings", new Price(0, 80, 0, 80));

    private static final Age[] AGES = {Age.GUILDS, Age.KNIGHTS, Age.STEEL};
    public static final int LEVELS = AGES.length;

    public final String label;
    /** The effect of one level. */
    public final String effect;
    private final Price price;

    Craft(String label, String effect, Price price) {
        this.label = label;
        this.effect = effect;
        this.price = price;
    }

    /** Levels start at 1. */
    public Price price(int level) {
        return new Price(price.food() * level * 2 - price.food(), price.wood() * level * 2 - price.wood(), price.gold() * level * 2 - price.gold(), price.stone() * level * 2 - price.stone());
    }

    public int ticks(int level) {
        return 300 + 200 * level;
    }

    public static Age age(int level) {
        return AGES[level - 1];
    }
}
