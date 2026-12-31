package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** What a trader of the player does now, and what it brought home since its start. */
final class Venture implements Serializable {
    private static final long serialVersionUID = 1;

    /** The {@link Deal} that it goes to, or 0. */
    int deal;
    /** It stands at the deal and loads its cart. */
    boolean isTrading;
    /** It found no way the last time. */
    boolean isStuck;
    /** Gems that it carries together with its load. */
    int gems;

    final int[] earned = new int[Stuff.values().length];
    int earnedGems;
    int trips;
    /** The last load that it brought home. */
    Stuff lastLoad;
    int lastAmount;
    int lastGems;

    /** The one of this trader. A new one if it has none. */
    static Venture of(Unit unit) {
        if (unit.venture == null) unit.venture = new Venture();
        return unit.venture;
    }

    /** The town moved to a different map. The deals stayed behind, so the cart looks for new ones. */
    static void move(Unit from, Unit to) {
        to.venture = from.venture;
        if (from.venture == null) return;
        to.venture.forget();
        if (from.task == Task.ROVE) to.task = Task.ROVE;
    }

    void forget() {
        deal = 0;
        isTrading = false;
    }

    /** The load of the trader is in the market. */
    void count(Stuff load, int amount) {
        trips++;
        earned[load.ordinal()] += amount;
        earnedGems += gems;
        lastLoad = load;
        lastAmount = amount;
        lastGems = gems;
        gems = 0;
    }
}
