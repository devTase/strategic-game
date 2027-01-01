package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Crown Pass: the player buys it with gems for some real days. Gems come only from the game, so there is no real money here.
 * Only the player has a pass, so it does not change the rivals.
 */
final class Passes {
    /** Gems. */
    static final int PRICE = 400;
    /** Real days. */
    static final int DAYS = 30;
    /** In these last days the player can renew the pass. */
    static final int EARLY = 7;
    /** For each real day. */
    static final int GEMS = 5;
    /** So many hours the villagers work while the player is away. */
    static final int HOURS = 16;
    /** Levels of buildings and researches are so much faster. */
    static final double SPEED = .2;
    static final double WORK = .1;
    /** Each prize on the road of the saga counts so many times. */
    static final int PRIZES = 2;
    static final String NEEDED = "You need the Crown Pass.";
    private static final long SECONDS_PER_DAY = 86_400;

    private final Realm realm;
    private final Lord lord;
    private final CrownPass pass;

    Passes(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        pass = lord.pass;
    }

    // --- What it gives

    static boolean isActive(Lord lord) {
        return lord.pass.until > lord.day;
    }

    static double speed(Lord lord) {
        return isActive(lord) ? SPEED : 0;
    }

    static double work(Lord lord) {
        return isActive(lord) ? WORK : 0;
    }

    static int prizes(Lord lord) {
        return isActive(lord) ? PRIZES : 1;
    }

    /** A pass that was active when the player went away counts for the complete time. */
    static boolean wasActive(Lord lord, long seconds) {
        return lord.pass.until > 0 && lord.pass.until > lord.day - Math.ceilDiv(seconds, SECONDS_PER_DAY);
    }

    static int percent(double part) {
        return (int) Math.round(100 * part);
    }

    // --- The orders

    Reply execute(Order.Premium order) {
        return switch (order) {
            case Order.BuyPass o -> buy();
            case Order.TakePassGems o -> takeGems();
            case Order.AutoRaise o -> automate(o.isOn());
        };
    }

    /** Null if the player can buy or renew the pass now. The price is not a part of this. */
    private String obstacle() {
        long left = pass.until - lord.day;
        return left > EARLY ? "You can renew the Crown Pass in its last " + EARLY + " days." : null;
    }

    private Reply buy() {
        String obstacle = obstacle();
        if (obstacle != null) return Reply.no(obstacle);
        if (lord.gems < PRICE) return Reply.no("You need " + (PRICE - lord.gems) + " more gems.");
        lord.gems -= PRICE;
        if (!isActive(lord)) {
            pass.until = lord.day;
            pass.seen = lord.day;
            pass.gems += GEMS;
        }
        pass.until += DAYS;
        pass.isEndTold = false;
        lord.tell(Notice.Tone.GOOD, "Your Crown Pass is active.", -1, -1);
        return Reply.OK;
    }

    private Reply takeGems() {
        if (pass.gems == 0) return Reply.no(isActive(lord) ? "The next gems come tomorrow." : NEEDED);
        lord.gems += pass.gems;
        pass.gems = 0;
        return Reply.OK;
    }

    private Reply automate(boolean isOn) {
        if (isOn && !isActive(lord)) return Reply.no(NEEDED);
        pass.isAutoRaise = isOn;
        raiseCheapest();
        return Reply.OK;
    }

    // --- The time

    /** A new real day. Days that the player missed give their gems too. */
    void dawn() {
        long day = lord.day;
        // The clock of the computer was wrong when the player bought the pass.
        if (pass.until > day + DAYS + EARLY) {
            pass.until = day + DAYS;
            pass.seen = day;
        }
        long last = Math.min(day, pass.until - 1);
        if (last > pass.seen) {
            pass.gems += (int) (last - pass.seen) * GEMS;
            pass.seen = last;
        }
        if (pass.until == 0 || isActive(lord) || pass.isEndTold) return;
        pass.isEndTold = true;
        lord.tell(Notice.Tone.NEWS, "Your Crown Pass has ended.", -1, -1);
    }

    /** One time each second. */
    void check() {
        raiseCheapest();
    }

    /** One building each time. The next age stays a decision of the player. */
    private void raiseCheapest() {
        if (!pass.isAutoRaise || !isActive(lord)) return;
        realm.census.sites(lord.id).stream().filter(this::canRaise).min(Comparator.comparingInt(s -> Upgrades.price(s, lord.age).sum()))
                .ifPresent(s -> realm.execute(lord.id, new Order.Improve(List.of(s.id))));
    }

    private boolean canRaise(Site site) {
        return site.owner == lord.id && realm.upgrades.obstacle(lord, site) == null && lord.canPay(Upgrades.price(site, lord.age));
    }

    // --- For the page

    static Map<String, Object> rules() {
        List<Object> all = Arrays.stream(Privilege.values()).map(p -> (Object) Map.of("id", p, "label", p.label)).toList();
        return Map.of("price", PRICE, "days", DAYS, "early", EARLY, "prizes", PRIZES, "gives", all);
    }

    static Map<String, Object> view(Lord lord) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("days", Math.max(0, lord.pass.until - lord.day));
        view.put("gems", lord.pass.gems);
        view.put("isAutoRaise", lord.pass.isAutoRaise && isActive(lord));
        return view;
    }
}
