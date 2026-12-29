package org.hsh.games.aoe.realm;

/**
 * All units. {@code speed} is in tiles for each tick, {@code reach} is the range in tiles (0 for a fight hand to hand),
 * and {@code pause} the ticks between two hits.
 */
public enum Kind {
    VILLAGER("Villager", Structure.TOWN_CENTER, Age.DARK, new Price(50, 0, 0, 0), 200, 30, 3, 0, 0, 20, .10, 5),
    MILITIA("Militia", Structure.BARRACKS, Age.DARK, new Price(60, 0, 20, 0), 210, 50, 6, 1, 0, 18, .10, 6),
    SPEARMAN("Spearman", Structure.BARRACKS, Age.FEUDAL, new Price(35, 25, 0, 0), 220, 50, 4, 0, 0, 24, .105, 6),
    ARCHER("Archer", Structure.ARCHERY_RANGE, Age.FEUDAL, new Price(0, 25, 45, 0), 280, 32, 5, 0, 5, 20, .10, 7),
    SCOUT("Scout", Structure.STABLE, Age.FEUDAL, new Price(80, 0, 0, 0), 260, 50, 4, 0, 0, 20, .19, 8),
    SWORDSMAN("Swordsman", Structure.BARRACKS, Age.GUILDS, new Price(60, 0, 30, 0), 220, 70, 9, 1, 0, 18, .10, 6),
    HALBERDIER("Halberdier", Structure.BARRACKS, Age.STEEL, new Price(65, 40, 0, 0), 240, 90, 10, 2, 0, 20, .105, 6),
    CROSSBOWMAN("Crossbowman", Structure.ARCHERY_RANGE, Age.CASTLES, new Price(0, 35, 50, 0), 290, 42, 8, 0, 5.5, 23, .10, 7),
    GUNNER("Hand Gunner", Structure.ARCHERY_RANGE, Age.POWDER, new Price(50, 0, 65, 0), 310, 52, 17, 0, 6, 34, .10, 7),
    KNIGHT("Knight", Structure.STABLE, Age.KNIGHTS, new Price(70, 0, 65, 0), 310, 110, 11, 3, 0, 18, .16, 6),
    ROYAL_KNIGHT("Royal Knight", Structure.STABLE, Age.GOLDEN, new Price(90, 0, 90, 0), 330, 150, 15, 4, 0, 17, .17, 7),
    ROYAL_GUARD("Royal Guard", Structure.CASTLE, Age.CROWN, new Price(80, 0, 60, 0), 290, 105, 13, 4, 0, 18, .105, 6),
    MONK("Monk", Structure.CHURCH, Age.FAITH, new Price(0, 0, 80, 0), 320, 40, 0, 0, 0, 20, .095, 7),
    RAM("Ram", Structure.SIEGE_WORKSHOP, Age.KNIGHTS, new Price(0, 160, 50, 0), 400, 190, 4, 4, 0, 32, .07, 5),
    CATAPULT("Catapult", Structure.SIEGE_WORKSHOP, Age.CROWN, new Price(0, 180, 120, 0), 450, 70, 20, 0, 7.5, 52, .065, 8),
    CANNON("Cannon", Structure.SIEGE_WORKSHOP, Age.POWDER, new Price(0, 180, 200, 0), 500, 100, 38, 1, 8.5, 60, .06, 9),
    /** Only {@link Champion} has the real numbers. */
    HERO("Hero", null, null, Price.FREE, 0, 150, 10, 1, 0, 18, .115, 8),
    DEER("Deer", null, null, Price.FREE, 0, 6, 0, 0, 0, 20, .06, 0),
    WOLF("Wolf", null, null, Price.FREE, 0, 22, 3, 0, 0, 18, .115, 4),
    BANDIT("Bandit", null, null, Price.FREE, 0, 40, 5, 0, 0, 20, .10, 6),
    BANDIT_ARCHER("Bandit Archer", null, null, Price.FREE, 0, 28, 4, 0, 4, 24, .10, 6);

    public final String label;
    /** The building that trains it. Null if nobody can train it. */
    public final Structure home;
    public final Age age;
    public final Price price;
    public final int ticks;
    public final int hp;
    public final int attack;
    public final int armour;
    public final double reach;
    public final int pause;
    public final double speed;
    public final int sight;

    Kind(String label, Structure home, Age age, Price price, int ticks, int hp, int attack, int armour, double reach,
         int pause, double speed, int sight) {
        this.label = label;
        this.home = home;
        this.age = age;
        this.price = price;
        this.ticks = ticks;
        this.hp = hp;
        this.attack = attack;
        this.armour = armour;
        this.reach = reach;
        this.pause = pause;
        this.speed = speed;
        this.sight = sight;
    }

    public boolean isSoldier() {
        return attack > 0 && this != VILLAGER;
    }

    public boolean isRider() {
        return this == SCOUT || this == KNIGHT || this == ROYAL_KNIGHT;
    }

    boolean isMachine() {
        return this == RAM || this == CATAPULT || this == CANNON;
    }

    /** Looks for enemies without an order. A ram is only for buildings. */
    boolean isAlert() {
        return isSoldier() && this != RAM;
    }

    /** Spears are for animals and riders. */
    int bonusAgainst(Kind enemy) {
        boolean isTarget = enemy.isRider() || enemy == WOLF;
        return !isTarget ? 0 : this == SPEARMAN ? 10 : this == HALBERDIER ? 20 : 0;
    }

    /** More damage to a building. */
    int bonusAgainstWalls() {
        return this == RAM ? 45 : this == CATAPULT ? 25 : this == CANNON ? 45 : 0;
    }

    /** What a hero learns when this unit falls. */
    int lesson() {
        return switch (this) {
            case DEER -> 0;
            case WOLF -> 8;
            case BANDIT, BANDIT_ARCHER -> 14;
            case HERO -> 80;
            default -> price.sum() / 6;
        };
    }
}
