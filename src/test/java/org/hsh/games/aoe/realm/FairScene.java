package org.hsh.games.aoe.realm;

import java.util.List;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A town without rivals that is ready for the events of the week. */
abstract class FairScene {
    static final int P = Realm.PLAYER;
    static final int SECOND = Realm.TICKS_PER_SECOND;
    static final long DAY = 20_000;

    final Realm realm = new Realm(7, Realm.SIZE, 0, Level.NORMAL);
    final Lord lord = realm.lords.getFirst();
    final Site home = realm.centre(P);

    Fair fair() {
        return lord.fair;
    }

    void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    /** The town can go to larger places for all toys. */
    void know() {
        realm.lookout.explore(lord, (int) home.centreX(), (int) home.centreY(), 50);
    }

    /** The first day of this event. */
    void begin(Jubilee event) {
        know();
        home.level = Math.max(home.level, Fairs.LEVEL);
        realm.dawn(DAY);
        fair().event = Jubilee.values()[(event.ordinal() + Jubilee.values().length - 1) % Jubilee.values().length];
        fair().from = DAY - Fairs.DAYS;
        fair().standings = new Standings(realm, lord, fair().luck(1));
        realm.dawn(DAY);
        assertEquals(event, fair().event);
        assertEquals(3, fair().toys.size());
    }

    Reply order(FairOrder order) {
        return realm.execute(P, order);
    }

    Reply take(int step) {
        return order(new FairOrder.TakePrize(step));
    }

    void touch(Toy toy, int part) {
        assertTrue(order(new FairOrder.Touch(toy.id, part)).ok());
    }

    Toy toy() {
        return fair().toys.getFirst();
    }

    Toy.Played last() {
        return fair().played.getLast();
    }

    double stock(Stuff stuff) {
        return lord.stock[stuff.ordinal()];
    }

    /** Ticks without a toy that comes or goes, until this is true. */
    void waitFor(BooleanSupplier end) {
        for (int i = 0; i < 2000 && !end.getAsBoolean(); i++) realm.advance();
        assertTrue(end.getAsBoolean());
    }

    List<String> news() {
        return lord.notices.stream().map(Notice::text).toList();
    }
}
