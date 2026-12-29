package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** An amount of each of the four resources. */
public record Price(int food, int wood, int gold, int stone) implements Serializable {
    public static final Price FREE = new Price(0, 0, 0, 0);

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
