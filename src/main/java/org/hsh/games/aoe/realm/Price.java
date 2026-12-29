package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** An amount of each of the four resources. */
public record Price(int food, int wood, int gold, int stone) implements Serializable {
    public static final Price FREE = new Price(0, 0, 0, 0);

    static Price only(Stuff stuff, int amount) {
        return new Price(stuff == Stuff.FOOD ? amount : 0, stuff == Stuff.WOOD ? amount : 0, stuff == Stuff.GOLD ? amount : 0, stuff == Stuff.STONE ? amount : 0);
    }

    Price times(int count) {
        return new Price(food * count, wood * count, gold * count, stone * count);
    }

    int sum() {
        return food + wood + gold + stone;
    }

    public int of(Stuff stuff) {
        return switch (stuff) {
            case FOOD -> food;
            case WOOD -> wood;
            case GOLD -> gold;
            case STONE -> stone;
        };
    }
}
