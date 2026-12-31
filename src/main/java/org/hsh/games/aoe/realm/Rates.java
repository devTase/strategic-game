package org.hsh.games.aoe.realm;

/** The prices on the market of one town. Who sells much makes a thing cheap, and after some time it recovers. */
final class Rates {
    static final int AMOUNT = 100;
    private static final double[] START = {100, 90, 0, 120};
    private static final double STEP = 6;
    private static final double LEAST = 30;
    private static final double MOST = 300;
    private static final double RECOVERY = .1;
    /** The part of the price that a seller gets, and the part that a buyer pays. */
    private static final double SALE = .7;
    private static final double PURCHASE = 1.3;

    private Rates() {
    }

    static double[] start() {
        return START.clone();
    }

    static int sale(Lord lord, Stuff stuff) {
        return (int) Math.round(lord.rates[stuff.ordinal()] * SALE * (1 + lord.gain(Research.LEDGERS)));
    }

    static int purchase(Lord lord, Stuff stuff) {
        return (int) Math.round(lord.rates[stuff.ordinal()] * PURCHASE * (1 - lord.gain(Research.LEDGERS)));
    }

    static void move(double[] rates, Stuff stuff, boolean isSale) {
        rates[stuff.ordinal()] = Math.clamp(rates[stuff.ordinal()] + (isSale ? -STEP : STEP), LEAST, MOST);
    }

    /** One second. */
    static void recover(double[] rates) {
        for (int i = 0; i < rates.length; i++) rates[i] += Math.clamp(START[i] - rates[i], -RECOVERY, RECOVERY);
    }
}
