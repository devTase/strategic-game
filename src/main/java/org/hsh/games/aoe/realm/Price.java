package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.Arrays;
import java.util.stream.Collectors;

/** An amount of each of the four resources. */
public record Price(int food, int wood, int gold, int stone) implements Serializable {
    public static final Price FREE = new Price(0, 0, 0, 0);

    public static Price only(Stuff stuff, int amount) {
        return new Price(stuff == Stuff.FOOD ? amount : 0, stuff == Stuff.WOOD ? amount : 0, stuff == Stuff.GOLD ? amount : 0, stuff == Stuff.STONE ? amount : 0);
    }

    Price times(int count) {
        return new Price(food * count, wood * count, gold * count, stone * count);
    }

    /** A part from 0 to 1, in tens. */
    Price part(double part) {
        return part >= .999 ? this : scaled(part);
    }

    /** Any part, in tens. */
    Price scaled(double part) {
        return new Price(tens(food * part), tens(wood * part), tens(gold * part), tens(stone * part));
    }

    private static int tens(double amount) {
        return (int) Math.round(amount / 10) * 10;
    }

    int sum() {
        return food + wood + gold + stone;
    }

    /** As in "100 gold and 50 wood". */
    String words() {
        return Arrays.stream(Stuff.values()).filter(s -> of(s) > 0).map(s -> of(s) + " " + s.label.toLowerCase()).collect(Collectors.joining(" and "));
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
