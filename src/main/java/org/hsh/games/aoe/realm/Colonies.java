package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;

/** The colonies of the player: how they start and grow, what they send, and their storms. */
final class Colonies {
    static final Price PRICE = new Price(800, 1000, 0, 500);
    /** Each next colony costs so many times as much as the one before. */
    private static final double NEXT = 1.5;
    /** The levels of the town center for each number of colonies. */
    static final int[] LEVELS = {1, 25, 28, 32};
    private static final int MINUTE = 60 * Realm.TICKS_PER_SECOND;
    private static final int CALM = 40 * MINUTE;
    private static final int MORE_CALM = 20 * MINUTE;

    private final Realm realm;
    private final Lord lord;
    private final Atlas atlas;

    Colonies(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        atlas = lord.atlas;
    }

    // --- A new colony

    int most() {
        int level = realm.upgrades.town(lord);
        return (int) Arrays.stream(LEVELS).filter(l -> level >= l).count();
    }

    Price price() {
        return PRICE.scaled(Math.pow(NEXT, atlas.colonies.size()));
    }

    Colony at(Mark mark) {
        return atlas.colonies.stream().filter(c -> c.mark == mark.id).findFirst().orElse(null);
    }

    /** Null if the ship can make a colony where it is, or the reason why not. The price is a part of this. */
    String obstacle() {
        Expedition ship = atlas.expedition;
        Mark mark = ship == null ? null : atlas.mark(ship.mark);
        if (mark == null || mark.land == null || ship.phase != Expedition.Phase.WAITING) return "Your ship must be at an island.";
        if (mark.land.tribe != null) return mark.land.tribe.label + " live here already.";
        if (at(mark) != null) return "Your colony is here already.";
        if (mark.land.count() < Land.PLACES) return "Explore all places of the island first.";
        int most = most();
        if (atlas.colonies.size() >= most) return tooMany(most);
        return lord.canPay(price()) ? null : lord.missing(price());
    }

    private static String tooMany(int most) {
        String next = most < LEVELS.length ? " One more at level " + LEVELS[most] + "." : "";
        return "Your town can have only " + most + (most == 1 ? " colony." : " colonies.") + next;
    }

    Reply settle() {
        String obstacle = obstacle();
        if (obstacle != null) return Reply.no(obstacle);
        lord.pay(price());
        Mark mark = atlas.mark(atlas.expedition.mark);
        atlas.colonies.add(new Colony(++atlas.lastColony, mark, untilStorm()));
        return Reply.OK;
    }

    /** Ticks until the next storm. */
    private int untilStorm() {
        return CALM + atlas.luck.nextInt(MORE_CALM + 1);
    }

    private Colony colony(int number) {
        return atlas.colonies.stream().filter(c -> c.number == number).findFirst().orElse(null);
    }

    /** Null if the next level can start, or the reason why not. */
    String obstacle(Colony colony, Hut hut) {
        if (colony.left > 0) return "The colony is not ready.";
        if (colony.work != null) return "The colony works on a building already.";
        if (colony.level(hut) >= Hut.MOST) return "This is the best level.";
        Price price = Hut.price(colony.level(hut) + 1);
        return lord.canPay(price) ? null : lord.missing(price);
    }

    Reply raise(int number, Hut hut) {
        Colony colony = colony(number);
        if (colony == null) return Reply.no("You have no such colony.");
        String obstacle = obstacle(colony, hut);
        if (obstacle != null) return Reply.no(obstacle);
        int level = colony.level(hut) + 1;
        lord.pay(Hut.price(level));
        colony.work = hut;
        colony.workLeft = Hut.ticks(level);
        return Reply.OK;
    }

    Reply giveUp(int number) {
        Colony colony = colony(number);
        if (colony == null) return Reply.no("You have no such colony.");
        atlas.colonies.remove(colony);
        harden();
        return Reply.OK;
    }

    // --- The time

    /** One time each second. */
    void check() {
        for (Colony colony : atlas.colonies) {
            if (colony.works()) for (Stuff stuff : Stuff.values()) lord.stock[stuff.ordinal()] += colony.perSecond(stuff);
            boolean isReady = colony.left == 0;
            pass(colony, Realm.TICKS_PER_SECOND);
            if (!isReady || colony.stormLeft > 0) continue;
            colony.stormIn -= Realm.TICKS_PER_SECOND;
            if (colony.stormIn <= 0) blow(colony);
        }
        harden();
    }

    /** First the colony gets ready. In the time after that a storm and the work go on. */
    private void pass(Colony colony, int ticks) {
        int left = Math.max(0, ticks - colony.left);
        if (colony.left > 0) prepare(colony, ticks);
        if (colony.stormLeft > 0) calm(colony, left);
        if (colony.work != null) build(colony, left);
    }

    private void prepare(Colony colony, int ticks) {
        colony.left = Math.max(0, colony.left - ticks);
        if (colony.left == 0) atlas.tell(Report.Type.COLONY, colony.name, "Your colony is ready. The first flag is a shirt.", colony.kind, List.of());
    }

    private void calm(Colony colony, int ticks) {
        colony.stormLeft = Math.max(0, colony.stormLeft - ticks);
        if (colony.stormLeft == 0) lord.tell(Notice.Tone.NEWS, "The storm on " + colony.name + " is over.", -1, -1);
    }

    private void build(Colony colony, int ticks) {
        colony.workLeft = Math.max(0, colony.workLeft - ticks);
        if (colony.workLeft > 0) return;
        int level = ++colony.levels[colony.work.ordinal()];
        lord.tell(Notice.Tone.GOOD, colony.name + ": " + colony.work.label.toLowerCase() + " level " + level + " is ready.", -1, -1);
        colony.work = null;
    }

    private void blow(Colony colony) {
        colony.stormLeft = Colony.storm(colony.level(Hut.WALL));
        colony.stormIn = untilStorm();
        lord.tell(Notice.Tone.ALARM, "A storm stops the work on " + colony.name + " for " + Colony.words(colony.stormLeft) + ".", -1, -1);
    }

    /** Old bronze: all buildings of the town get the health that the colonies give now. */
    private void harden() {
        double bronze = atlas.good(Isle.DROWNED);
        for (Site site : realm.census.sites(lord.id)) {
            if (site.bronze == bronze) continue;
            site.bronze = bronze;
            site.improve(lord.age);
        }
    }

    // --- The time without the player

    /** What the colonies send of this in so many seconds. A storm that goes on and a new colony cost a part of them. */
    double sent(Stuff stuff, long seconds) {
        double sum = 0;
        for (Colony colony : atlas.colonies) sum += colony.perSecond(stuff) * Math.max(0, seconds - (colony.left + colony.stormLeft) / Realm.TICKS_PER_SECOND);
        return sum;
    }

    /** No new storm comes, and the next one waits as long as before. */
    void rest(int ticks) {
        for (Colony colony : atlas.colonies) pass(colony, ticks);
        harden();
    }
}
