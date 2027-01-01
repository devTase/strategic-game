package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.Comparator;

/** The university of the player: which research can start, the work on it, and what the town gets each second from the ones it has. */
final class Academy {
    private static final int SECONDS = 60;

    private final Realm realm;
    private final Lord lord;

    Academy(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
    }

    // --- The building

    /** Null if there is none, or if it is not complete. */
    private Site home() {
        return realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == Structure.UNIVERSITY).findFirst().orElse(null);
    }

    /** True if somebody can work in the university now. */
    boolean isOpen() {
        return home() != null;
    }

    // --- The orders

    Reply execute(Order.Study order) {
        return switch (order) {
            case Order.StartStudy o -> start(o.research());
            case Order.StopStudy o -> stop();
            case Order.AutoStudy o -> automate(o.isOn());
        };
    }

    private Reply start(Research research) {
        String obstacle = obstacle(research);
        if (obstacle != null) return Reply.no(obstacle);
        Price price = next(research);
        if (!lord.canPay(price)) return Reply.no(lord.missing(price));
        lord.pay(price);
        lord.study = new Study(research, price, research.ticks(lord.studies[research.ordinal()] + 1));
        return Reply.OK;
    }

    /** Null if this research can start. The price is not a part of this. */
    String obstacle(Research research) {
        if (!isOpen()) return "You need a university.";
        if (lord.studies[research.ordinal()] >= research.steps) return "This research is complete.";
        if (lord.study != null) return "The university works on " + lord.study.research.label + " now.";
        if (research.age.compareTo(lord.age) > 0) return "You need the " + research.age.label + ".";
        for (Research before : research.needs) {
            int gap = research.needed(before) - lord.studies[before.ordinal()];
            if (gap > 0) return "You need " + gap + (gap == 1 ? " more step of " : " more steps of ") + before.label + ".";
        }
        return null;
    }

    /** The choice stays when the pass ends, and works again after a renewal. */
    private Reply automate(boolean isOn) {
        if (isOn && !Passes.isActive(lord)) return Reply.no(Passes.NEEDED);
        if (isOn && !isOpen()) return Reply.no("You need a university.");
        lord.isAutoStudy = isOn;
        startCheapest();
        return Reply.OK;
    }

    /** Without work, a university that chooses itself takes the cheapest research that the town can pay. */
    private void startCheapest() {
        if (!lord.isAutoStudy || lord.study != null || !Passes.isActive(lord)) return;
        Arrays.stream(Research.values()).filter(r -> obstacle(r) == null && lord.canPay(next(r))).min(Comparator.comparingInt(r -> next(r).sum())).ifPresent(this::start);
    }

    private Price next(Research research) {
        return research.price(lord.studies[research.ordinal()] + 1);
    }

    /** The town gets the full price back. The same research must not start again at once, so the university stops to choose itself. */
    private Reply stop() {
        if (lord.study == null) return Reply.no("There is no research to stop.");
        lord.isAutoStudy = false;
        lord.refund(lord.study.paid);
        lord.study = null;
        return Reply.OK;
    }

    // --- The work

    /** One time each second. */
    void check() {
        lord.stock[Stuff.FOOD.ordinal()] += (double) lord.learned(Research.ORCHARDS) / SECONDS;
        lord.stock[Stuff.GOLD.ordinal()] += (double) lord.learned(Research.TREASURY) / SECONDS;
        work(Realm.TICKS_PER_SECOND);
    }

    /** The research goes on for so many ticks, also while the player is away. Without a university it waits. */
    void work(int ticks) {
        Site home = home();
        if (home == null) return;
        startCheapest();
        double time = ticks;
        while (lord.study != null && time > 0) {
            double needed = lord.study.left / speed(home);
            lord.study.left -= time * speed(home);
            if (lord.study.left > 0) return;
            time -= needed;
            finish(home);
            startCheapest();
        }
    }

    private double speed(Site home) {
        double building = home == null ? 0 : Upgrades.bonus(home);
        return 1 + building + lord.gain(Research.LIBRARIES) + lord.atlas.good(Isle.MUSHROOM) + Passes.speed(lord);
    }

    /** The time that is left if nothing changes. */
    int left() {
        Site home = home();
        return (int) Math.ceil(lord.study.left / (home == null ? 1 : speed(home)));
    }

    /** How fast the university works. Without one it is the speed of a new one. */
    double speed() {
        return speed(home());
    }

    private void finish(Site home) {
        Research research = lord.study.research;
        lord.study = null;
        int step = ++lord.studies[research.ordinal()];
        realm.fortune.show(lord, research.label, Price.FREE, 0);
        lord.tell(Notice.Tone.GOOD, research.label + ": " + research.effect(step) + ".", home.centreX(), home.centreY());
    }

    // --- What a building trains

    /** The part of a tick that a building works more at this item: its level, and what the town learned. */
    static double haste(Lord lord, Site site, Site.Item item) {
        double level = site.structure.perk() == Perk.TOWN || site.structure.perk() == Perk.DRILL ? Upgrades.bonus(site) : 0;
        if (item.age() != null) return level + lord.gain(Research.COURT_SCHOLARS);
        if (item.craft() != null) return level + lord.gain(Research.HOT_FORGES);
        Kind kind = item.kind();
        if (kind == Kind.VILLAGER) return level + lord.gain(Research.NURSERIES);
        boolean isLarge = kind.isShip() || kind.isMachine() || kind == Kind.CART;
        return level + lord.gain(isLarge ? Research.SHIPYARDS : Research.DRILL_BOOKS);
    }
}
