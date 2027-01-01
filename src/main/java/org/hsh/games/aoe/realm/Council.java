package org.hsh.games.aoe.realm;

import java.util.List;

/** What a computer player thinks about the other towns: whom it trusts, what it answers, and what it asks. */
final class Council {
    /** Nobody answers at once. */
    private static final int THINKING = 40;
    private static final int FIRST_ENVOY = 6000;
    private static final int ENVOY_TICKS = 900;
    /** What it must feel to say yes. */
    private static final double FOR_TRUCE = 8;
    private static final double FOR_PAID_TRUCE = -12;
    private static final double FOR_ALLIANCE = 45;
    private static final double FOR_TRIBUTE = 28;
    /** Below this it breaks its word. */
    private static final double HATE = -40;
    /** What a difference in strength is worth. */
    private static final double FEAR = 22;
    private static final double MOST_FEAR = 1.5;
    /** The other town is weak or strong enough for a different tone. */
    private static final double WEAK = -.6;
    private static final double STRONG = .6;
    /** A friend shares what it has too much of. */
    private static final double RICH = 900;
    private static final double POOR = 120;
    private static final int HELP = 100;

    private final Realm realm;
    private final Lord lord;
    private final Level level;

    Council(Realm realm, Lord lord, Level level) {
        this.realm = realm;
        this.lord = lord;
        this.level = level;
    }

    private Reply give(Order order) {
        return realm.execute(lord.id, order);
    }

    /** Trust, and respect for a strong town. */
    double feels(Lord other) {
        return realm.bond(lord.id, other.id).trust(lord.id) + level.temper + FEAR * Math.clamp(realm.envoys.strength(lord, other), -MOST_FEAR, MOST_FEAR);
    }

    private double trusts(Lord other) {
        return realm.bond(lord.id, other.id).trust(lord.id) + level.temper;
    }

    void think() {
        List<Lord> others = realm.lords.stream().filter(l -> l != lord && !l.isFallen).toList();
        for (Lord other : others) {
            Bond.Proposal offer = realm.bond(lord.id, other.id).proposal;
            if (offer != null && offer.from() == other.id && realm.ticks() - offer.since() >= THINKING) answer(other, offer);
        }
        // Each town sends its envoys at a different time.
        int turn = (realm.ticks() + lord.id * ENVOY_TICKS / 4) / level.pause * level.pause;
        if (realm.ticks() < FIRST_ENVOY || turn % ENVOY_TICKS >= level.pause) return;
        for (Lord other : others) if (ask(other)) return;
    }

    private void answer(Lord other, Bond.Proposal offer) {
        boolean isYes = lord.canPay(offer.price()) && switch (offer.wish()) {
            case TRUCE -> feels(other) >= (offer.price().sum() > 0 ? FOR_PAID_TRUCE : FOR_TRUCE) && (offer.price().sum() == 0 || realm.envoys.strength(lord, other) > 0);
            case ALLIANCE -> trusts(other) >= FOR_ALLIANCE;
            case TRIBUTE -> feels(other) >= FOR_TRIBUTE;
        };
        if (!give(new Order.Answer(other.id, isYes)).ok()) give(new Order.Answer(other.id, false));
        if (!isYes) realm.bond(lord.id, other.id).refusal = reason(other, offer);
    }

    /** So the other town knows what helps. */
    private String reason(Lord other, Bond.Proposal offer) {
        if (!lord.canPay(offer.price())) return "They cannot pay this.";
        if (offer.wish() != Wish.TRUCE || trusts(other) < 0) return "They do not trust you enough. Gifts and trade help.";
        return "They do not fear you. A stronger town or a gift helps.";
    }

    /** One wish for this town. False if there is none. */
    private boolean ask(Lord other) {
        Bond bond = realm.bond(lord.id, other.id);
        if (bond.pact == Pact.RULED || bond.proposal != null || bond.quietUntil(lord.id) > realm.ticks() || !hasMet(other)) return false;
        double strength = realm.envoys.strength(lord, other);
        if (!bond.isWar()) {
            if (bond.isEnding || bond.clanUntil != 0 || bond.isClan && bond.pact != Pact.ALLIANCE) return false;
            if (trusts(other) < HATE) return give(new Order.EndPeace(other.id)).ok();
            if (bond.pact == Pact.TRUCE && trusts(other) >= FOR_ALLIANCE && realm.envoys.canAlly(lord.id, other.id)) return propose(other, Wish.ALLIANCE, Price.FREE);
            if (bond.pact == Pact.TRUCE && bond.until - realm.ticks() < 2 * ENVOY_TICKS && feels(other) >= FOR_TRUCE) return propose(other, Wish.TRUCE, Price.FREE);
            return help(other, bond);
        }
        if (strength > STRONG && trusts(other) > HATE) return propose(other, Wish.TRUCE, Price.FREE);
        // A strong town sells the peace, but only one time in some minutes.
        if (strength < WEAK && lord.age != Age.DARK) {
            boolean isAsked = propose(other, Wish.TRUCE, Envoys.demand(other));
            if (isAsked) bond.quiet(lord.id, realm.ticks() + Envoys.TRUCE_TICKS / 2);
            return isAsked;
        }
        return feels(other) >= FOR_TRUCE && propose(other, Wish.TRUCE, Price.FREE);
    }

    private boolean propose(Lord other, Wish wish, Price price) {
        return give(new Order.Propose(other.id, wish, price)).ok();
    }

    /** Between friends: a gift for an ally, or a wish for something that is missing. */
    private boolean help(Lord other, Bond bond) {
        for (Stuff stuff : Stuff.values()) {
            if (bond.pact == Pact.ALLIANCE && lord.stock[stuff.ordinal()] > RICH) return give(new Order.Give(other.id, stuff)).ok();
        }
        for (Stuff stuff : List.of(Stuff.FOOD, Stuff.WOOD)) {
            if (lord.stock[stuff.ordinal()] >= POOR || lord.age == Age.DARK) continue;
            boolean isAsked = propose(other, Wish.TRIBUTE, Price.only(stuff, HELP));
            if (isAsked) bond.quiet(lord.id, realm.ticks() + Envoys.TRUCE_TICKS / 2);
            return isAsked;
        }
        return false;
    }

    /** It saw a building of this town, or the town spoke to it first. */
    private boolean hasMet(Lord other) {
        return realm.bond(lord.id, other.id).trust(lord.id) != 0 || realm.census.sites(other.id).stream().anyMatch(s -> realm.knows(lord, s));
    }
}
