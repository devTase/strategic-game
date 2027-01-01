package org.hsh.games.aoe.realm;

import java.util.List;

/**
 * The events of the week. One follows the other, each for seven real days of the player, so nobody comes too late. The
 * work of the event, its toys on the map and the tasks of the day give points, and points open the steps with their
 * prizes. All prizes come from the game: do not add real money or a payment.
 */
final class Fairs {
    /** Real days. */
    static final int DAYS = 7;
    /** The level of the town center that brings the first event. */
    static final int LEVEL = 3;
    /** Points for a task of the day. */
    static final int ERRAND = 20;
    /** What the player gets for a frame or an ornament that is there already. */
    static final int TWICE = 20;
    /** With fewer points there is no prize for the place. */
    static final int LEAST = 50;

    /** The last step also gives the frame and the ornament of the event. */
    static final List<Goal> STEPS = List.of(
            new Goal(50, new Step(Treat.HARVEST, 0)), new Goal(150, new Step(Treat.GEMS, 10)), new Goal(300, new Step(Treat.CHEST, 0)),
            new Goal(500, new Step(Treat.PIECE, 0)), new Goal(750, new Step(Treat.GEMS, 20)), new Goal(1000, new Step(Treat.ROYAL, 0)));
    /** The prizes for the place. */
    static final List<Cup> CUPS = List.of(new Cup(1, 40, true, true), new Cup(3, 25, true, false), new Cup(10, 15, false, false), new Cup(21, 5, false, false));

    record Goal(int points, Step step) {
    }

    /** @param last the last place that gets it */
    record Cup(int last, int gems, boolean hasChest, boolean isRoyal) {
        static final Cup NONE = new Cup(0, 0, false, false);
    }

    private final Realm realm;
    private final Lord lord;
    private final Fair fair;

    Fairs(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        fair = lord.fair;
    }

    /** A new real day. */
    void dawn(long day) {
        if (fair.event == null) return;
        // The clock of the computer went back.
        if (day < fair.from) fair.from = day;
        fair.standings.grow(day - fair.from);
        if (day >= fair.from + DAYS) {
            end();
            begin(fair.event.next(), day);
        }
        if (day != fair.day) fair.isFresh = true;
        fair.day = day;
    }

    /** One time each second. */
    void check() {
        if (fair.event == null && lord.day > 0 && realm.upgrades.town(lord) >= LEVEL) begin(Jubilee.values()[0], lord.day);
        if (fair.event != null) {
            count();
            tell();
            new Toys(realm, lord).check();
        }
        fair.isAsleep = false;
    }

    private void begin(Jubilee event, long day) {
        fair.event = event;
        fair.from = day;
        fair.day = day;
        fair.points = 0;
        fair.told = 0;
        fair.open = new int[Merit.values().length];
        fair.taken = new boolean[STEPS.size()];
        fair.standings = new Standings(realm, lord, fair.luck(seed()));
        fair.toys.clear();
        fair.isFresh = true;
        new Toys(realm, lord).check();
        lord.tell(Notice.Tone.NEWS, "A new event begins: " + event.label + ".", -1, -1);
    }

    private long seed() {
        Site home = realm.centre(lord.id);
        return 31L * realm.ticks() + (home == null ? 0 : home.x * 1013L + home.y);
    }

    /** The player gets all that waits, and the prize for the place. */
    private void end() {
        count();
        for (int step = 1; step <= STEPS.size(); step++) if (canTake(step)) take(step);
        List<Standings.Place> places = fair.standings.places(realm, fair.points);
        int place = fair.standings.place(realm, fair.points);
        Cup cup = cup(place, fair.points);
        lord.gems += cup.gems;
        if (cup.hasChest) realm.fortune.open(lord, cup.isRoyal, -1, -1);
        fair.farewell = fair.points == 0 ? null : new Fair.Farewell(++fair.farewells, fair.event, place, places.size(), fair.points, cup.gems, cup.hasChest, cup.isRoyal);
    }

    static Cup cup(int place, int points) {
        return points < LEAST ? Cup.NONE : CUPS.stream().filter(c -> place <= c.last).findFirst().orElse(Cup.NONE);
    }

    static int daysLeft(Lord lord) {
        return Math.clamp(lord.fair.from + DAYS - lord.day, 1, DAYS);
    }

    /** Points never go away, also if the next age asks for more. */
    private void count() {
        for (Jubilee.Way way : fair.event.ways) {
            int share = way.share(lord);
            int parts = fair.open[way.merit().ordinal()] / share;
            fair.open[way.merit().ordinal()] -= parts * share;
            fair.points += parts * way.points();
        }
    }

    private void tell() {
        int reached = (int) STEPS.stream().filter(s -> s.points <= fair.points).count();
        if (reached > fair.told) lord.tell(Notice.Tone.GOOD, "A new prize waits in the event.", -1, -1);
        fair.told = reached;
    }

    /** {@code owner} hits last. A boss counts also when a friend hits last. */
    static void hunt(Realm realm, int owner, Unit enemy) {
        Lord lord = realm.lords.getFirst();
        if (enemy.owner != Realm.WILD) return;
        if (Boss.of(enemy.kind) != null && enemy.part(lord.id) >= Battle.LEAST_PART) lord.fair.did(Merit.BOSS, 1);
        if (owner == lord.id) lord.fair.did(enemy.kind == Kind.DEER ? Merit.DEER : Merit.WILD, 1);
    }

    static void earn(Lord lord, int points) {
        if (lord.fair.event != null) lord.fair.points += points;
    }

    private boolean canTake(int step) {
        return !fair.taken[step - 1] && STEPS.get(step - 1).points <= fair.points;
    }

    private void take(int step) {
        fair.taken[step - 1] = true;
        Sagas.give(realm, lord, STEPS.get(step - 1).step, step);
        if (step < STEPS.size()) return;
        if (!fair.frames.add(fair.event)) twice(fair.event.frame);
        giveOrnament(fair.event);
    }

    private void giveOrnament(Jubilee event) {
        if (!Ornaments.give(realm, lord, event.ornament)) twice(event.ornament.label);
    }

    private void twice(String label) {
        lord.gems += TWICE;
        realm.fortune.show(lord, label, Price.FREE, TWICE);
    }

    // --- The orders

    Reply execute(FairOrder order) {
        return switch (order) {
            case FairOrder.TakePrize o -> prize(o.step());
            case FairOrder.Touch o -> fair.event == null ? Reply.no(early()) : new Toys(realm, lord).touch(o.toy(), o.part());
            case FairOrder.Wear o -> wear(o.frame());
            case FairOrder.Close o -> close();
        };
    }

    static String early() {
        return "Events begin with a town center of level " + LEVEL + ".";
    }

    private Reply prize(int step) {
        if (fair.event == null) return Reply.no(early());
        if (step < 1 || step > STEPS.size()) return Reply.no("There is no such step.");
        if (fair.taken[step - 1]) return Reply.no("You have this prize already.");
        int needed = STEPS.get(step - 1).points;
        if (fair.points < needed) return Reply.no("You need " + (needed - fair.points) + " more points.");
        take(step);
        return Reply.OK;
    }

    private Reply wear(Jubilee frame) {
        if (frame != null && !fair.frames.contains(frame)) return Reply.no("You do not have this frame yet.");
        fair.frame = frame;
        return Reply.OK;
    }

    private Reply close() {
        fair.farewell = null;
        return Reply.OK;
    }

    // --- The town goes to a different land, or the player starts again

    /** The points stay. The toys and the other towns are the ones of the new land. */
    void move() {
        fair.toys.clear();
        fair.played.clear();
        fair.nextAt = 0;
        if (fair.event == null) return;
        fair.isFresh = true;
        fair.standings = new Standings(realm, lord, fair.luck(seed()));
        fair.standings.grow(fair.day - fair.from);
    }

    /** The frames belong to the player, and all else to the town. */
    static void keep(Lord from, Lord to) {
        to.fair.frames = from.fair.frames;
        to.fair.frame = from.fair.frame;
    }
}
