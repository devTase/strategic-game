package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The ground of a great battle. A half turn gives the same field, so it is fair for both sides. */
final class Field implements Serializable {
    private static final long serialVersionUID = 1;
    static final double WIDE = 1500;
    static final double HIGH = 1200;
    /** Half of the river, and of a ford along the river. */
    static final double RIVER = 24;
    static final double FORD = 75;
    /** One wave of the river has this length, divided by 2 pi. */
    static final double WAVE = 170;
    /** The river slows everybody down, and the wood stops riders. */
    private static final double WET = .35;
    private static final double SHALLOW = .75;
    private static final double WOOD = .75;
    private static final double WOOD_RIDER = .45;
    private static final double CLIMB = .8;

    /** A hill or a wood: an oval with its middle and half of its size. */
    record Patch(double x, double y, double wide, double high) implements Serializable {
        /** 1 in the middle, 0 at the edge and less outside. */
        double depth(double px, double py) {
            double dx = (px - x) / wide;
            double dy = (py - y) / high;
            return 1 - dx * dx - dy * dy;
        }

        Patch turned() {
            return new Patch(WIDE - x, HIGH - y, wide, high);
        }
    }

    final List<Patch> hills = new ArrayList<>();
    final List<Patch> woods = new ArrayList<>();
    final boolean hasRiver;
    /** How far the river goes to the left and to the right. */
    final double bend;
    /** The fords are so far above and below the middle. */
    final double ford;

    Field(Random luck) {
        hasRiver = luck.nextInt(3) == 0;
        bend = between(luck, 30, 60);
        ford = between(luck, 170, 160);
        pair(hills, between(luck, 440, 150), between(luck, 230, 740), between(luck, 130, 60), between(luck, 110, 60));
        if (!hasRiver && luck.nextBoolean()) hills.add(new Patch(WIDE / 2, HIGH / 2, between(luck, 140, 60), between(luck, 110, 60)));
        pair(woods, between(luck, 520, 130), between(luck, 140, 920), between(luck, 90, 50), between(luck, 100, 70));
        if (luck.nextBoolean()) pair(woods, between(luck, 160, 400), luck.nextBoolean() ? 60 : HIGH - 60, between(luck, 120, 60), between(luck, 60, 40));
    }

    private static double between(Random luck, double least, int more) {
        return least + luck.nextInt(more);
    }

    private static void pair(List<Patch> list, double x, double y, double wide, double high) {
        Patch patch = new Patch(x, y, wide, high);
        list.add(patch);
        list.add(patch.turned());
    }

    /** From 0 on the plain to 1 on top of a hill. */
    double height(double x, double y) {
        double height = 0;
        for (Patch hill : hills) height = Math.max(height, hill.depth(x, y) * 1.6);
        return Math.min(1, height);
    }

    boolean isWood(double x, double y) {
        for (Patch wood : woods) if (wood.depth(x, y) > 0) return true;
        return false;
    }

    /** The middle of the river at this height of the field. */
    double river(double y) {
        return WIDE / 2 + bend * Math.sin((y - HIGH / 2) / WAVE);
    }

    boolean isRiver(double x, double y) {
        return hasRiver && Math.abs(x - river(y)) < RIVER;
    }

    boolean isFord(double y) {
        return Math.abs(Math.abs(y - HIGH / 2) - ford) < FORD;
    }

    /** True in deep water, where nobody fights well. */
    boolean isDeep(double x, double y) {
        return isRiver(x, y) && !isFord(y);
    }

    /** The part of the normal speed here. */
    double pace(Arm arm, double x, double y) {
        if (isRiver(x, y)) return isFord(y) ? SHALLOW : WET;
        if (isWood(x, y)) return arm == Arm.RIDERS || arm == Arm.MACHINES ? WOOD_RIDER : WOOD;
        return height(x, y) > .1 ? CLIMB : 1;
    }
}
