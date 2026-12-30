package org.hsh.games.aoe.realm;

import java.util.Random;

/** The ground of endless land: rivers, lakes, seas, snow and dry plains. It depends only on the place, so two parts of it fit together. */
record Country(Noise noise) {
    /** Snow and dry plains start this far behind the first map. */
    private static final double CLIMATE = 8;
    private static final double SNOW = .64;
    private static final double DRY = .34;
    /** Seas start this far behind the first map, where the hills of the noise are higher than this. */
    private static final double COAST = 14;
    private static final double SEA = .64;
    private static final double BEACH = .02;

    double ragged(double x, double y) {
        return 3 * noise.at(x / 3 + 20, y / 3);
    }

    /** @param out the distance to a first map with its own rivers */
    Terrain ground(double x, double y, double out) {
        double ragged = ragged(x, y);
        double bentX = x + 34 * (noise.at(x / 37 + 110, y / 37) - .5);
        double bentY = y + 34 * (noise.at(x / 37 + 170, y / 37) - .5);
        double river = Math.abs(noise.at(bentX / 64, bentY / 64) - .5 + .02 * (noise.at(x / 7 + 60, y / 7) - .5));
        boolean isFar = out > 7 + ragged;
        double sea = out < COAST + ragged ? 0 : noise.at(bentX / 58 + 1300, bentY / 58) + .05 * (noise.at(x / 9 + 820, y / 9) - .5);
        if (sea > SEA) return Terrain.SEA;
        if (sea > SEA - BEACH) return Terrain.SAND;
        if (isFar && river < .021) return noise.at(x / 8 + 700, y / 8) > .62 ? Terrain.FORD : Terrain.WATER;
        if (isFar && river < .034) return Terrain.SAND;
        double lake = noise.at(x / 15 + 300, y / 15);
        if (isFar && lake > .84) return Terrain.WATER;
        if (isFar && lake > .8) return Terrain.SAND;
        return dry(x, y, out > CLIMATE + 45 * noise.at(x / 24 + 410, y / 24) ? climate(x, y) : .5);
    }

    /** The same place without rivers, lakes and seas. */
    Terrain meadow(double x, double y) {
        return dry(x, y, climate(x, y));
    }

    private Terrain dry(double x, double y, double climate) {
        if (climate > SNOW) return Terrain.SNOW;
        double dust = noise.at(x / 11 + 200, y / 11);
        if (climate < DRY) return dust > .7 ? Terrain.SAND : Terrain.DRY;
        return dust > .66 ? Terrain.DRY : Terrain.GRASS;
    }

    private double climate(double wx, double wy) {
        double x = wx + 60 * (noise.at(wx / 45 + 230, wy / 45) - .5);
        double y = wy + 60 * (noise.at(wx / 45 + 290, wy / 45) - .5);
        return noise.at(x / 95 + 900, y / 95) + .06 * (noise.at(wx / 9 + 33, wy / 9) - .5);
    }

    boolean isForest(double x, double y, Random random) {
        double thick = .72 * noise.at(x / 9, y / 9) + .28 * noise.at(x / 3.5 + 40, y / 3.5);
        double least = .7 - .2 * noise.at(x / 31 + 500, y / 31) + (climate(x, y) < DRY ? .13 : 0);
        return thick > least || random.nextInt(90) == 0;
    }
}
