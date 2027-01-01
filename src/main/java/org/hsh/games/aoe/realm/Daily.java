package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.List;

/** The gift and the three tasks of each real day. */
final class Daily {
    /** With less room than this the town does not get a task to train soldiers. */
    private static final int ROOM = 10;

    private final Realm realm;

    Daily(Realm realm) {
        this.realm = realm;
    }

    /** A new day starts. Nobody loses the gems of a task that was complete. */
    void dawn(Lord lord, long day) {
        if (day == lord.day) return;
        boolean isLater = day > lord.day;
        lord.day = day;
        // The clock of the computer went back.
        if (!isLater) return;
        for (int i = 0; i < lord.errands.size(); i++) if (isDone(lord, lord.errands.get(i)) && !lord.errands.get(i).isPaid()) pay(lord, i);
        lord.isGiftReady = true;
        lord.errands.clear();
        boolean hasHall = realm.quests.hall(lord) != null;
        List<Duty> war = new ArrayList<>(List.of(Duty.BUILD));
        if (lord.age.people - realm.people(lord.id) >= ROOM) war.add(Duty.SOLDIERS);
        if (realm.rivalsLeft(lord) > 0) war.add(Duty.FIGHT);
        add(lord, List.of(Duty.FOOD, Duty.WOOD, Duty.GOLD, Duty.STONE));
        add(lord, war);
        List<Duty> brave = new ArrayList<>(hasHall ? List.of(Duty.CHEST, Duty.MISSION, Duty.BUY, Duty.DUNGEON) : List.of(Duty.BUY));
        if (hasHall && realm.lords.stream().anyMatch(l -> l != lord && !l.isFallen && Arena.champion(l) != null)) brave.add(Duty.DUEL);
        if (lord.host.ready() > 0) brave.add(Duty.WAR);
        add(lord, brave);
    }

    private void add(Lord lord, List<Duty> all) {
        Duty duty = all.get(lord.luck(realm.ticks()).nextInt(all.size()));
        lord.errands.add(new Errand(duty, lord.deeds[duty.ordinal()], duty.grows ? Merchant.scaled(lord, duty.amount) : duty.amount, false));
    }

    static int done(Lord lord, Errand errand) {
        return Math.min(errand.amount(), lord.deeds[errand.duty().ordinal()] - errand.from());
    }

    static boolean isDone(Lord lord, Errand errand) {
        return done(lord, errand) >= errand.amount();
    }

    /** The last of the three also brings a chest. */
    void pay(Lord lord, int index) {
        Errand errand = lord.errands.get(index);
        lord.errands.set(index, new Errand(errand.duty(), errand.from(), errand.amount(), true));
        lord.gems += Duty.GEMS;
        Sagas.earn(lord, Sagas.ERRAND);
        Fairs.earn(lord, Fairs.ERRAND);
        if (lord.errands.stream().allMatch(Errand::isPaid)) realm.fortune.open(lord, false, -1, -1);
    }

    static Gift next(Lord lord) {
        return Gift.values()[lord.gifts % Gift.values().length];
    }

    void give(Lord lord) {
        Gift gift = next(lord);
        lord.isGiftReady = false;
        lord.gifts++;
        Sagas.earn(lord, Sagas.GIFT);
        if (gift.chest != null) {
            realm.fortune.open(lord, gift.chest == Goods.ROYAL, -1, -1);
            return;
        }
        Price loot = Merchant.scaled(lord, gift.loot);
        lord.refund(loot);
        lord.gems += gift.gems;
        realm.fortune.show(lord, "Gift of day " + (gift.ordinal() + 1), loot, gift.gems);
    }
}
