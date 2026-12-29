package org.hsh.games.aoe.realm;

import java.util.EnumSet;
import java.util.Set;

/** All buildings. {@code size} is the length of one side in tiles, and {@code work} the ticks that one builder needs. */
public enum Structure {
    TOWN_CENTER("Town Center", Age.FEUDAL, 4, 1200, 1500, new Price(0, 275, 0, 100), 5, 11, "Trains villagers, takes all resources"),
    HOUSE("House", Age.DARK, 2, 300, 200, new Price(0, 25, 0, 0), 5, 4, "Room for 5 people"),
    MILL("Mill", Age.DARK, 2, 400, 300, new Price(0, 100, 0, 0), 0, 5, "Takes food"),
    LUMBER_CAMP("Lumber Camp", Age.DARK, 2, 400, 300, new Price(0, 100, 0, 0), 0, 5, "Takes wood"),
    MINING_CAMP("Mining Camp", Age.DARK, 2, 400, 300, new Price(0, 100, 0, 0), 0, 5, "Takes gold and stone"),
    FARM("Farm", Age.DARK, 3, 200, 150, new Price(0, 60, 0, 0), 0, 2, "Food without end for one villager"),
    BARRACKS("Barracks", Age.DARK, 3, 800, 450, new Price(0, 175, 0, 0), 0, 6, "Trains foot soldiers"),
    ARCHERY_RANGE("Archery Range", Age.FEUDAL, 3, 800, 450, new Price(0, 175, 0, 0), 0, 6, "Trains archers"),
    STABLE("Stable", Age.FEUDAL, 3, 800, 450, new Price(0, 175, 0, 0), 0, 6, "Trains riders"),
    WATCH_TOWER("Watch Tower", Age.FEUDAL, 1, 600, 500, new Price(0, 25, 0, 125), 0, 10, "Shoots at enemies, sees far"),
    /** Only the bandits have it. */
    TENT("Bandit Tent", null, 2, 180, 1, Price.FREE, 0, 5, "");

    public final String label;
    /** Null if a player cannot build it. */
    public final Age age;
    public final int size;
    public final int hp;
    public final int work;
    public final Price price;
    public final int room;
    public final int sight;
    public final String effect;

    Structure(String label, Age age, int size, int hp, int work, Price price, int room, int sight, String effect) {
        this.label = label;
        this.age = age;
        this.size = size;
        this.hp = hp;
        this.work = work;
        this.price = price;
        this.room = room;
        this.sight = sight;
        this.effect = effect;
    }

    /** What villagers can bring here. */
    public Set<Stuff> takes() {
        return switch (this) {
            case TOWN_CENTER -> EnumSet.allOf(Stuff.class);
            case MILL -> EnumSet.of(Stuff.FOOD);
            case LUMBER_CAMP -> EnumSet.of(Stuff.WOOD);
            case MINING_CAMP -> EnumSet.of(Stuff.GOLD, Stuff.STONE);
            default -> EnumSet.noneOf(Stuff.class);
        };
    }

    /** Takes this much from each hit of a weapon. Cloth has none. */
    int armour() {
        return this == TENT ? 0 : this == TOWN_CENTER ? 4 : 2;
    }

    /** Damage of the arrows of this building. 0 if it does not shoot. */
    public int arrows() {
        return this == WATCH_TOWER ? 8 : this == TOWN_CENTER ? 7 : 0;
    }
}
