package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** The mercenaries at the tables of the tavern. They cost only gold, more than a soldier of the town, and are ready at once. */
final class Tavern {
    static final int TABLES = 4;
    /** Ticks until the next one comes to an empty table. */
    static final int TICKS = 450;
    /** The gold, as a part of all that a soldier of the town costs. */
    private static final double WAGE = 1.6;

    private Tavern() {
    }

    /** The best soldier on foot, the best archer and the best rider of this age. */
    static List<Kind> offers(Age age) {
        return Stream.of(Structure.BARRACKS, Structure.ARCHERY_RANGE, Structure.STABLE).map(home -> Arrays.stream(Kind.values())
                .filter(k -> k.home == home && k.age.compareTo(age) <= 0).max(Comparator.comparing(k -> k.age)).orElse(null)).filter(Objects::nonNull).toList();
    }

    static Price price(Kind kind) {
        return new Price(0, 0, (int) Math.round(kind.price.sum() * WAGE), 0);
    }

    static int pause(Site site) {
        return (int) Math.round(TICKS / (1 + Upgrades.bonus(site)));
    }

    /** How many wait at the tables now. */
    static int waiting(Realm realm, Lord lord, Site site) {
        int left = Math.max(0, lord.estate.hiredUntil - realm.ticks());
        return Math.max(0, TABLES - Math.ceilDiv(left, pause(site)));
    }

    /** Ticks until the next one comes, or 0 if all tables are taken. */
    static int next(Realm realm, Lord lord, Site site) {
        int left = Math.max(0, lord.estate.hiredUntil - realm.ticks());
        return left == 0 ? 0 : (left - 1) % pause(site) + 1;
    }

    static Reply hire(Realm realm, Lord lord, Site site, Kind kind) {
        if (site == null || site.structure != Structure.TAVERN || !site.isReady) return Reply.no("You need a tavern.");
        if (!offers(lord.age).contains(kind)) return Reply.no("No such soldier waits in the tavern.");
        if (waiting(realm, lord, site) == 0) return Reply.no("The tables are empty. The next mercenary is on the way.");
        if (realm.people(lord.id) >= realm.room(lord.id)) return Reply.no("Build more houses.");
        Price price = price(kind);
        if (!lord.canPay(price)) return Reply.no(lord.missing(price));
        lord.pay(price);
        lord.estate.hiredUntil = Math.max(realm.ticks(), lord.estate.hiredUntil) + pause(site);
        Works.arrive(realm, site, kind);
        return Reply.OK;
    }
}
