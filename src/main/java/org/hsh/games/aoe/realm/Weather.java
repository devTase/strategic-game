package org.hsh.games.aoe.realm;

import java.util.Random;

/** The sky. {@code farm}, {@code walk} and {@code sail} are in percent. The last numbers are the parts of 100 in each {@link Season}. */
public enum Weather {
    CLEAR("Clear sky", "", 100, 100, 100, 55, 80, 45, 35),
    RAIN("Rain", "Farms give 20% more food", 120, 100, 100, 45, 5, 35, 0),
    STORM("Storm", "Ships are 25% slower", 110, 100, 75, 0, 15, 20, 0),
    SNOW("Snow", "Everybody on land is 10% slower", 100, 90, 100, 0, 0, 0, 65);

    public final String label;
    public final String effect;
    final int farm;
    final int walk;
    final int sail;
    private final int[] parts;

    Weather(String label, String effect, int farm, int walk, int sail, int... parts) {
        this.label = label;
        this.effect = effect;
        this.farm = farm;
        this.walk = walk;
        this.sail = sail;
        this.parts = parts;
    }

    static Weather roll(Season season, Random luck) {
        int roll = luck.nextInt(100);
        for (Weather weather : values()) {
            roll -= weather.parts[season.ordinal()];
            if (roll < 0) return weather;
        }
        return CLEAR;
    }
}
