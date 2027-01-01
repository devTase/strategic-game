package org.hsh.games.aoe.realm;

/**
 * The road of the saga. What the player does gives fame, and fame opens the steps with their prizes. A saga starts on the
 * day that the player comes, so nobody comes too late. All prizes come from the game: do not add real money or a payment.
 */
final class Sagas {
    /** Real days. */
    static final int DAYS = 28;
    /** Fame for a task of the day and for the gift of the day. */
    static final int ERRAND = 25;
    static final int GIFT = 15;

    private Sagas() {
    }

    /** A new real day. At the end of a saga the town gets all that it did not take. */
    static void dawn(Realm realm, Lord lord, long day) {
        Chronicle now = lord.chronicle;
        if (now == null) {
            begin(lord, Saga.values()[0], day);
            return;
        }
        // The clock of the computer went back.
        if (day < now.from) now.from = day;
        if (day < now.from + DAYS) return;
        count(lord);
        for (int step = 1; step <= Step.ALL.size(); step++) if (now.canTake(step)) take(realm, lord, step);
        while (now.canTake(Step.ALL.size() + 1)) take(realm, lord, Step.ALL.size() + 1);
        begin(lord, now.saga.next(), day);
    }

    private static void begin(Lord lord, Saga saga, long day) {
        lord.chronicle = new Chronicle(saga, day, lord.deeds);
        lord.tell(Notice.Tone.NEWS, "A new saga begins: " + saga.label + ".", -1, -1);
    }

    static int daysLeft(Lord lord) {
        return (int) Math.clamp(lord.chronicle.from + DAYS - lord.day, 1, DAYS);
    }

    /** One time each second. */
    static void check(Lord lord) {
        Chronicle now = lord.chronicle;
        if (now == null) return;
        count(lord);
        int reached = Step.reached(now.fame) + Step.chests(now.fame);
        if (reached > now.told) lord.tell(Notice.Tone.GOOD, "A new prize waits on your road.", -1, -1);
        now.told = reached;
    }

    /** Fame never goes away, also if the next age asks for more. */
    private static void count(Lord lord) {
        Chronicle now = lord.chronicle;
        for (Duty duty : Duty.values()) {
            int share = share(lord, duty);
            int parts = (lord.deeds[duty.ordinal()] - now.counted[duty.ordinal()]) / share;
            now.counted[duty.ordinal()] += parts * share;
            now.fame += parts * duty.fame;
        }
    }

    /** How much of a duty gives its fame one time. */
    static int share(Lord lord, Duty duty) {
        return duty.grows ? Merchant.scaled(lord, duty.share) : duty.share;
    }

    static void earn(Lord lord, int fame) {
        if (lord.chronicle != null) lord.chronicle.fame += fame;
    }

    /** Null if the town can take the prize of this step, or the reason why not. */
    static String obstacle(Lord lord, int step) {
        Chronicle now = lord.chronicle;
        int last = Step.ALL.size();
        if (now == null || step < 1 || step > last + 1) return "There is no such step.";
        if (step <= last && now.taken[step - 1]) return "You have this prize already.";
        int needed = step <= last ? Step.fame(step) : Step.fame(last) + (now.chests + 1) * Step.MORE;
        if (now.fame < needed) return "You need " + (needed - now.fame) + " more fame.";
        boolean isEgg = step <= last && (Step.ALL.get(step - 1).treat() == Treat.EGG || Step.ALL.get(step - 1).treat() == Treat.ROYAL_EGG);
        return isEgg && lord.eggs.size() >= Stable.NESTS ? "All your nests are full." : null;
    }

    static void take(Realm realm, Lord lord, int step) {
        if (step > Step.ALL.size()) {
            lord.chronicle.chests++;
            for (int i = 0; i < Passes.prizes(lord); i++) realm.fortune.open(lord, false, -1, -1);
            return;
        }
        lord.chronicle.taken[step - 1] = true;
        Step prize = Step.ALL.get(step - 1);
        for (int i = 0; i < (prize.treat().repeats() ? Passes.prizes(lord) : 1); i++) give(realm, lord, prize, step);
    }

    static void give(Realm realm, Lord lord, Step step, int number) {
        Saga saga = lord.chronicle.saga;
        switch (step.treat()) {
            case HARVEST, PURSE, CART, GEMS -> goods(realm, lord, step, number);
            case CHEST -> realm.fortune.open(lord, false, -1, -1);
            case ROYAL -> realm.fortune.open(lord, true, -1, -1);
            case EGG -> realm.stable.find(lord, false, -1, -1);
            case ROYAL_EGG -> realm.stable.find(lord, true, -1, -1);
            case PIECE -> realm.treasure.piece(lord, -1, -1);
            case FRIEND -> join(realm, lord, saga.friend, saga.animal);
            case LAST -> join(realm, lord, saga.lastFriend, saga.lastAnimal);
        }
    }

    private static void goods(Realm realm, Lord lord, Step step, int number) {
        Price loot = step.treat().loot == null ? Price.FREE : Merchant.scaled(lord, step.treat().loot);
        lord.refund(loot);
        lord.gems += step.gems();
        realm.fortune.show(lord, "Step " + number, loot, step.gems());
    }

    private static void join(Realm realm, Lord lord, Champion champion, Beast beast) {
        if (champion == null) realm.stable.join(lord, beast);
        else realm.fortune.star(lord, champion);
    }
}
