package org.hsh.games.aoe.realm;

/** Random hills without steps. The same seed gives the same ones at each place, also outside the first map. */
record Noise(long seed) {
    /** Smooth noise from 0 to 1. */
    double at(double x, double y) {
        int cx = (int) Math.floor(x);
        int cy = (int) Math.floor(y);
        double fx = x - cx;
        double fy = y - cy;
        double u = fx * fx * (3 - 2 * fx);
        double v = fy * fy * (3 - 2 * fy);
        double top = corner(cx, cy) * (1 - u) + corner(cx + 1, cy) * u;
        double bottom = corner(cx, cy + 1) * (1 - u) + corner(cx + 1, cy + 1) * u;
        return top * (1 - v) + bottom * v;
    }

    private double corner(int x, int y) {
        long h = seed + x * 0x9E3779B97F4A7C15L + y * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) / (double) (1L << 53);
    }
}
