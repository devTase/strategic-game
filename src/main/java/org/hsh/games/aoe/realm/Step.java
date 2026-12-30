package org.hsh.games.aoe.realm;

import java.util.List;

/** One step of the road of a {@link Saga}. The first ones are near, so a new road starts fast. */
record Step(Treat treat, int gems) {
    static final List<Step> ALL = List.of(
            of(Treat.CHEST), of(Treat.HARVEST), gems(8), of(Treat.PIECE), of(Treat.EGG),
            of(Treat.PURSE), gems(10), of(Treat.CHEST), of(Treat.CART), of(Treat.ROYAL),
            of(Treat.PIECE), gems(12), of(Treat.PURSE), of(Treat.CHEST), of(Treat.FRIEND),
            of(Treat.HARVEST), gems(12), of(Treat.PIECE), of(Treat.CHEST), of(Treat.ROYAL),
            of(Treat.CART), of(Treat.EGG), gems(15), of(Treat.PURSE), of(Treat.ROYAL),
            of(Treat.HARVEST), gems(20), of(Treat.CHEST), of(Treat.ROYAL_EGG), of(Treat.LAST));
    private static final int NEAR = 5;
    private static final int NEAR_FAME = 50;
    private static final int FAME = 100;
    /** After the end of the road there is a chest each time that the town gets so much more. */
    static final int MORE = 150;

    private static Step of(Treat treat) {
        return new Step(treat, 0);
    }

    private static Step gems(int gems) {
        return new Step(Treat.GEMS, gems);
    }

    /** The fame that a town needs for this step. The first one is 1. */
    static int fame(int step) {
        return step * FAME - Math.min(step, NEAR) * (FAME - NEAR_FAME);
    }

    /** How many steps a town with this fame can take, without the chests after the end. */
    static int reached(int fame) {
        int step = 0;
        while (step < ALL.size() && fame(step + 1) <= fame) step++;
        return step;
    }

    /** The chests after the end of the road. */
    static int chests(int fame) {
        return Math.max(0, fame - fame(ALL.size())) / MORE;
    }
}
