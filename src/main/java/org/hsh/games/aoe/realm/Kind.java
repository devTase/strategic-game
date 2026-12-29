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

    /** Spears are for animals and riders. */
    int bonusAgainst(Kind enemy) {
        return this == SPEARMAN && (enemy == SCOUT || enemy == WOLF) ? 10 : 0;
    }
}
