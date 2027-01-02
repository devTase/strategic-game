package org.hsh.games.aoe.realm;

/** The orders that take a prize which waits for the player. */
final class Rewards {
    private final Realm realm;
    private final Lord lord;

    Rewards(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
    }

    Reply take(Order.Reward order) {
        return switch (order) {
            case Order.TakeGift o -> gift();
            case Order.Claim o -> errand(o);
            case Order.TakeMedal o -> medal(o);
            case Order.TakeStep o -> step(o);
            case Order.BuyParcel o -> new Parcels(realm, lord).buy(o.parcel());
            case Order.BuyLoad o -> new Parcels(realm, lord).buy(o.stuff(), o.load());
            case Order.Premium o -> new Passes(realm, lord).execute(o);
            case Order.Listen o -> realm.plots.listen(o.talk());
            case Order.Reign o -> realm.thrones.execute(lord, o);
            case Order.Fete o -> new Fairs(realm, lord).execute((FairOrder) o);
        };
    }

    private Reply gift() {
        if (!lord.isGiftReady) return Reply.no("The next gift comes tomorrow.");
        realm.daily.give(lord);
        return Reply.OK;
    }

    private Reply errand(Order.Claim o) {
        if (o.errand() < 0 || o.errand() >= lord.errands.size()) return Reply.no("There is no such task.");
        Errand errand = lord.errands.get(o.errand());
        if (errand.isPaid()) return Reply.no("You have these gems already.");
        if (!Daily.isDone(lord, errand)) return Reply.no("This task is not complete.");
        realm.daily.pay(lord, o.errand());
        return Reply.OK;
    }

    private Reply medal(Order.TakeMedal o) {
        int index = o.medal().ordinal();
        if (lord.medals[index] >= o.medal().level(lord)) return Reply.no("You do not have this medal yet.");
        lord.gems += Medal.GEMS[lord.medals[index]++];
        return Reply.OK;
    }

    private Reply step(Order.TakeStep o) {
        String obstacle = Sagas.obstacle(lord, o.step());
        if (obstacle != null) return Reply.no(obstacle);
        Sagas.take(realm, lord, o.step());
        return Reply.OK;
    }
}
