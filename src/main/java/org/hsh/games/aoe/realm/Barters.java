package org.hsh.games.aoe.realm;

import java.util.List;

/** The trade with the peoples of the sea, and the trust that grows with it. */
final class Barters {
    static final int TRUST = 10;
    /** What a people asks for, for the first age. */
    static final int AMOUNT = 200;
    static final int PAUSE = 12 * 60 * Realm.TICKS_PER_SECOND;
    /** The gold for 100 pieces of each {@link Stuff}. The peoples of the sea do not know the market of the town. */
    private static final Price VALUE = new Price(100, 90, 100, 120);

    private final Realm realm;
    private final Lord lord;
    private final Atlas atlas;

    Barters(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        atlas = lord.atlas;
    }

    Price asks(Tribe tribe) {
        return Price.only(tribe.asks, Merchant.scaled(lord, AMOUNT));
    }

    /** What they pay now, in tens. */
    Price pays(Tribe tribe) {
        int amount = asks(tribe).sum();
        double pay = atlas.tribes.get(tribe).standing().pay;
        return Price.only(tribe.pays, (int) Math.floor(amount * pay * VALUE.of(tribe.asks) / VALUE.of(tribe.pays) / 10) * 10);
    }

    /** The ship waits at the island of this people. */
    boolean isThere(Tribe tribe) {
        Expedition ship = atlas.expedition;
        if (ship == null || ship.phase != Expedition.Phase.WAITING && ship.phase != Expedition.Phase.EXPLORING) return false;
        Mark mark = atlas.mark(ship.mark);
        return mark != null && mark.land != null && mark.land.tribe == tribe;
    }

    /** Null if a trade is possible now, or the reason why not. */
    String obstacle(Tribe tribe) {
        Kinship kinship = atlas.tribes.get(tribe);
        if (kinship == null) return "You did not meet this people yet.";
        if (kinship.standing() == Standing.STRANGERS && !isThere(tribe)) return "Your ship must be there.";
        if (kinship.left > 0) return tribe.label + " are not ready for the next trade.";
        Price price = asks(tribe);
        return lord.canPay(price) ? null : lord.missing(price);
    }

    Reply trade(Tribe tribe) {
        String obstacle = obstacle(tribe);
        if (obstacle != null) return Reply.no(obstacle);
        Kinship kinship = atlas.tribes.get(tribe);
        Price price = asks(tribe);
        Price gain = pays(tribe);
        int before = kinship.trust;
        lord.pay(price);
        lord.refund(gain);
        kinship.trust = Math.min(Kinship.MOST, before + TRUST);
        kinship.left = PAUSE;
        kinship.trades++;
        atlas.tell(Report.Type.TRADE, tribe.speaker, tribe.thanks, tribe, List.of(Yield.of(tribe.pays, gain.sum())));
        if (before < Standing.FRIENDS.trust && kinship.trust >= Standing.FRIENDS.trust) befriend(tribe);
        if (before < Kinship.MOST && kinship.trust == Kinship.MOST) adopt(tribe);
        return Reply.OK;
    }

    /** Their help stays for ever. */
    private void befriend(Tribe tribe) {
        atlas.tell(Report.Type.FRIEND, tribe.speaker, tribe.friend, tribe, List.of());
        if (tribe != Tribe.CORKKEEPERS) return;
        Charts charts = new Charts(atlas);
        for (Mark mark : List.copyOf(atlas.marks)) if (mark.isOpen()) charts.show(mark);
    }

    private void adopt(Tribe tribe) {
        atlas.tell(Report.Type.FAMILY, tribe.label, "You are family now. Their flag may fly over your colonies.", tribe, List.of(Yield.of(Yield.Type.ROYAL, 1)));
        new Fortune(realm, atlas.luck).open(lord, true, -1, -1);
    }
}
