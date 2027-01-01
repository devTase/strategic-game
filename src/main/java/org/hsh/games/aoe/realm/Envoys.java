package org.hsh.games.aoe.realm;

import java.util.List;

/** Truces, alliances and tributes between the towns. */
final class Envoys {
    static final int TRUCE_TICKS = 6000;
    /** Who ends a pact gives the other town this time. */
    static final int WARNING = 600;
    /** A proposal waits this long for its answer. */
    static final int PATIENCE = 900;
    /** After a no, a town waits this long before it asks again. */
    static final int QUIET = 600;
    /** Pieces of one gift. */
    static final int GIFT = 100;
    /** The trust for a gift of gold, and for one of something else. */
    private static final double GOLD_TRUST = 12;
    private static final double GIFT_TRUST = 8;
    /** The trust that each second of peace brings, up to a limit, and what each second of war takes from love and hate. */
    private static final double PEACE_TRUST = .02;
    private static final double PEACE_LIMIT = 40;
    private static final double FORGET = .03;
    /** Who breaks its word loses this trust in the other town, and a part of it everywhere. */
    private static final double BROKEN = 45;
    private static final double GOSSIP = 15;
    /** War does not take the trust below this. Only a broken word does. */
    private static final double WAR_LIMIT = -45;
    private static final double TRIBUTE_TRUST = 14;
    private static final double REFUSAL_TRUST = 4;

    private final Realm realm;

    Envoys(Realm realm) {
        this.realm = realm;
    }

    /** True if the player rules this town: see {@link Conquest}. */
    boolean isRuled(int town) {
        return town > Realm.PLAYER && realm.bond(Realm.PLAYER, town).pact == Pact.RULED;
    }

    /** An ally, or a town that the player rules: it is no rival, and it shows what it sees. */
    boolean standsWith(int town, int lord) {
        return realm.isAlly(town, lord) || lord == Realm.PLAYER && isRuled(town);
    }

    // --- Orders

    Reply propose(Lord lord, int other, Wish wish, Price price) {
        String obstacle = obstacle(lord, other);
        if (obstacle != null) return Reply.no(obstacle);
        Bond bond = realm.bond(lord.id, other);
        String name = realm.lords.get(other).name();
        if (bond.pact == Pact.RULED) return Reply.no("You rule " + name + ".");
        for (Stuff stuff : Stuff.values()) if (price.of(stuff) < 0) return Reply.no("This is not a price.");
        if (bond.proposal != null) return Reply.no(bond.proposal.from() == lord.id ? name + " still thinks about your last offer." : "Answer the offer of " + name + " first.");
        if (bond.quietUntil(lord.id) > realm.ticks()) return Reply.no(name + " wants to rest from your envoys. Wait a minute.");
        String reason = switch (wish) {
            case TRUCE -> bond.pact == Pact.ALLIANCE ? name + " is your ally." : bond.pact == Pact.TRUCE && !bond.isEnding && bond.until - realm.ticks() > TRUCE_TICKS / 2 ? "You have a truce with " + name + "." : null;
            case ALLIANCE -> noAlliance(bond, lord, realm.lords.get(other));
            case TRIBUTE -> price.sum() == 0 ? "This is not a price." : null;
        };
        if (reason != null) return Reply.no(reason);
        bond.refusal = null;
        bond.proposal = new Bond.Proposal(lord.id, wish, price, realm.ticks(), realm.ticks() + PATIENCE);
        realm.lords.get(other).tell(Notice.Tone.NEWS, words(lord, wish, price), -1, -1);
        return Reply.OK;
    }

    private static String words(Lord from, Wish wish, Price price) {
        String cost = price.sum() == 0 ? "" : " for " + price.words();
        return switch (wish) {
            case TRUCE -> from.name() + " offers a truce" + cost + ".";
            case ALLIANCE -> from.name() + " offers an alliance.";
            case TRIBUTE -> from.name() + " asks for " + price.words() + ".";
        };
    }

    /** Null if these two can be allies, or the reason why not. */
    private String noAlliance(Bond bond, Lord lord, Lord other) {
        if (bond.pact == Pact.ALLIANCE) return other.name() + " is your ally.";
        if (bond.pact == Pact.RULED) return "You rule " + other.name() + ".";
        if (bond.isWar() || bond.isEnding || bond.clanUntil != 0) return "Make a truce with " + other.name() + " first.";
        if (ally(lord.id) != null || ally(other.id) != null) return "A town can have only one ally.";
        if (realm.lords.stream().noneMatch(l -> l != lord && l != other && !l.isFallen)) return "An alliance needs a common enemy.";
        return null;
    }

    boolean canAlly(int one, int two) {
        return noAlliance(realm.bond(one, two), realm.lords.get(one), realm.lords.get(two)) == null;
    }

    /** The ally of a town, or null. */
    Lord ally(int lord) {
        return realm.lords.stream().filter(l -> l.id != lord && !l.isFallen && realm.bond(lord, l.id).pact == Pact.ALLIANCE).findFirst().orElse(null);
    }

    private String obstacle(Lord lord, int other) {
        if (other < 0 || other >= realm.lords.size() || other == lord.id) return "There is no such town.";
        return realm.lords.get(other).isFallen ? "This town has fallen." : null;
    }

    Reply answer(Lord lord, int other, boolean isYes) {
        String obstacle = obstacle(lord, other);
        if (obstacle != null) return Reply.no(obstacle);
        Bond bond = realm.bond(lord.id, other);
        Bond.Proposal offer = bond.proposal;
        if (offer == null || offer.from() == lord.id) return Reply.no("This offer is not there any more.");
        Lord from = realm.lords.get(other);
        if (!isYes) {
            bond.proposal = null;
            refuse(bond, offer);
            from.tell(Notice.Tone.NEWS, lord.name() + " says no.", -1, -1);
            return Reply.OK;
        }
        if (!lord.canPay(offer.price())) return Reply.no(lord.missing(offer.price()));
        String reason = offer.wish() == Wish.ALLIANCE ? noAlliance(bond, lord, from) : null;
        if (reason != null) return Reply.no(reason);
        bond.proposal = null;
        lord.pay(offer.price());
        from.refund(offer.price());
        if (offer.wish() == Wish.TRIBUTE) {
            bond.trust(from.id, TRIBUTE_TRUST);
            bond.quiet(from.id, realm.ticks() + TRUCE_TICKS / 2);
            from.tell(Notice.Tone.GOOD, lord.name() + " sends you " + offer.price().words() + ".", -1, -1);
            return Reply.OK;
        }
        bond.pact = offer.wish() == Wish.ALLIANCE ? Pact.ALLIANCE : Pact.TRUCE;
        bond.until = offer.wish() == Wish.ALLIANCE ? 0 : realm.ticks() + TRUCE_TICKS;
        bond.isEnding = false;
        String what = bond.pact == Pact.ALLIANCE ? " are allies now." : " have a truce now.";
        tellAll(lord, from, what);
        return Reply.OK;
    }

    private void refuse(Bond bond, Bond.Proposal offer) {
        bond.quiet(offer.from(), realm.ticks() + QUIET);
        if (offer.wish() == Wish.TRIBUTE) bond.trust(offer.from(), -REFUSAL_TRUST);
    }

    /** The two towns hear it as good news, and the others as news. */
    private void tellAll(Lord one, Lord two, String what) {
        for (Lord lord : realm.lords) {
            Lord first = lord == two ? two : one;
            Lord second = first == two ? one : two;
            boolean isPart = lord == one || lord == two;
            if (!World.hears(realm, lord.id, one.id) && !World.hears(realm, lord.id, two.id)) continue;
            String names = isPart ? "You and " + second.name() : first.name() + " and " + second.name();
            lord.tell(isPart ? Notice.Tone.GOOD : Notice.Tone.NEWS, names + what, -1, -1);
        }
    }

    /** Ends a truce or an alliance. The other town still has one minute of peace. */
    Reply end(Lord lord, int other) {
        String obstacle = obstacle(lord, other);
        if (obstacle != null) return Reply.no(obstacle);
        Bond bond = realm.bond(lord.id, other);
        Lord victim = realm.lords.get(other);
        if (bond.isWar()) return Reply.no("You are at war with " + victim.name() + " already.");
        if (bond.pact == Pact.RULED) return Reply.no("You rule " + victim.name() + ". Set it free first.");
        if (bond.isClan) return Reply.no(victim.name() + " is in your clan. Only who leaves it can end this peace.");
        if (bond.isEnding || bond.clanUntil != 0) return Reply.no("This peace ends already.");
        bond.until = bond.pact == Pact.TRUCE ? Math.min(bond.until, realm.ticks() + WARNING) : realm.ticks() + WARNING;
        bond.pact = Pact.TRUCE;
        bond.isEnding = true;
        bond.proposal = null;
        bond.trust(other, -BROKEN);
        for (Lord third : realm.lords) if (third != lord && third != victim && World.hears(realm, third.id, lord.id)) realm.bond(third.id, lord.id).trust(third.id, -GOSSIP);
        victim.tell(Notice.Tone.ALARM, lord.name() + " breaks its word. War begins in one minute.", -1, -1);
        for (Lord third : realm.lords) if (third != lord && third != victim && World.hears(realm, third.id, lord.id)) third.tell(Notice.Tone.NEWS, lord.name() + " breaks its word to " + victim.name() + ".", -1, -1);
        return Reply.OK;
    }

    Reply give(Lord lord, int other, Stuff stuff) {
        String obstacle = obstacle(lord, other);
        if (obstacle != null) return Reply.no(obstacle);
        Price gift = Price.only(stuff, GIFT);
        if (!lord.canPay(gift)) return Reply.no(lord.missing(gift));
        lord.pay(gift);
        realm.lords.get(other).refund(gift);
        realm.bond(lord.id, other).trust(other, stuff == Stuff.GOLD ? GOLD_TRUST : GIFT_TRUST);
        realm.lords.get(other).tell(Notice.Tone.GOOD, lord.name() + " sends you a gift of " + gift.words() + ".", -1, -1);
        return Reply.OK;
    }

    // --- Help against a boss

    Reply call(Lord lord, int other, Unit boss) {
        String obstacle = obstacle(lord, other);
        if (obstacle != null) return Reply.no(obstacle);
        if (boss == null || boss.kind.isStory() || Boss.of(boss.kind) == null) return Reply.no("This boss is not there any more.");
        String name = realm.lords.get(other).name();
        Bond bond = realm.bond(lord.id, other);
        if (bond.isWar()) return Reply.no("Make a truce with " + name + " first.");
        Bond.Call last = bond.call;
        if (last != null && last.isYes() == null) return Reply.no(name + " still thinks about it.");
        if (last != null && last.isYes()) return Reply.no("The army of " + name + " helps already.");
        if (last != null && realm.ticks() - last.since() < QUIET) return Reply.no(name + " does not come. " + last.reason());
        bond.call = new Bond.Call(lord.id, boss.id, realm.ticks(), null, null, false);
        realm.lords.get(other).tell(Notice.Tone.NEWS, lord.name() + " asks for help against " + boss.kind.label + ".", boss.homeX, boss.homeY);
        return Reply.OK;
    }

    Reply answerCall(Lord lord, int other, boolean isYes, String reason) {
        String obstacle = obstacle(lord, other);
        if (obstacle != null) return Reply.no(obstacle);
        Bond bond = realm.bond(lord.id, other);
        if (bond.call == null || bond.call.from() == lord.id || bond.call.isYes() != null) return Reply.no("Nobody asks for help.");
        bond.call = new Bond.Call(other, bond.call.boss(), realm.ticks(), isYes, reason, false);
        realm.lords.get(other).tell(isYes ? Notice.Tone.GOOD : Notice.Tone.NEWS, lord.name() + (isYes ? " sends its army to help you." : " does not come. " + reason), -1, -1);
        return Reply.OK;
    }

    /** The army of a friend waits near the boss. */
    void arrive(Lord lord, int other) {
        Bond bond = realm.bond(lord.id, other);
        Unit boss = bond.call == null ? null : realm.units.get(bond.call.boss());
        if (boss == null || bond.call.isThere()) return;
        bond.call = new Bond.Call(other, boss.id, bond.call.since(), true, null, true);
        realm.lords.get(other).tell(Notice.Tone.GOOD, "The army of " + lord.name() + " is near " + boss.kind.label + " and waits for your attack.", boss.homeX, boss.homeY);
    }

    // --- Time

    /** One time each second. */
    void advance() {
        for (Bond bond : bonds()) {
            Lord one = realm.lords.get(bond.one);
            Lord two = realm.lords.get(bond.two);
            if (bond.call != null && (bond.isWar() || !realm.units.containsKey(bond.call.boss()))) bond.call = null;
            if (one.isFallen || two.isFallen) {
                bond.pact = Pact.WAR;
                bond.isClan = false;
                bond.clanUntil = 0;
                bond.proposal = null;
                continue;
            }
            for (int id : new int[]{bond.one, bond.two}) {
                double trust = bond.trust(id);
                if (bond.isWar()) bond.trust(id, Math.clamp(-trust, -FORGET, FORGET));
                else if (trust < PEACE_LIMIT) bond.trust(id, PEACE_TRUST);
            }
            Bond.Proposal offer = bond.proposal;
            if (offer != null && offer.until() <= realm.ticks()) {
                bond.proposal = null;
                refuse(bond, offer);
                realm.lords.get(offer.from()).tell(Notice.Tone.NEWS, realm.lords.get(bond.other(offer.from())).name() + " does not answer.", -1, -1);
            }
            endClanPeace(bond, one, two);
            if (bond.pact != Pact.TRUCE) continue;
            if (!bond.isEnding && !bond.isClan && bond.until - realm.ticks() == WARNING) {
                one.tell(Notice.Tone.NEWS, "The truce with " + two.name() + " ends in one minute.", -1, -1);
                two.tell(Notice.Tone.NEWS, "The truce with " + one.name() + " ends in one minute.", -1, -1);
            }
            if (bond.until > realm.ticks()) continue;
            bond.pact = Pact.WAR;
            bond.isEnding = false;
            if (bond.isWar()) begin(one, two);
        }
    }

    /** After the peace of a clan the pact below it counts again, and without one the war begins. */
    private void endClanPeace(Bond bond, Lord one, Lord two) {
        if (bond.clanUntil == 0 || bond.clanUntil > realm.ticks()) return;
        bond.clanUntil = 0;
        if (bond.isWar()) begin(one, two);
    }

    private static void begin(Lord one, Lord two) {
        one.tell(Notice.Tone.ALARM, "You are at war with " + two.name() + ".", -1, -1);
        two.tell(Notice.Tone.ALARM, "You are at war with " + one.name() + ".", -1, -1);
    }

    /** One for each two towns. */
    List<Bond> bonds() {
        return realm.lords.stream().flatMap(a -> realm.lords.stream().filter(b -> b.id > a.id).map(b -> realm.bond(a.id, b.id))).toList();
    }

    /** A town that lost somebody trusts the other one less. */
    void hurt(int victim, int by, double much) {
        if (victim < 0 || by < 0 || victim == by) return;
        Bond bond = realm.bond(victim, by);
        if (bond.trust(victim) > WAR_LIMIT) bond.trust(victim, -Math.min(much, bond.trust(victim) - WAR_LIMIT));
    }

    /** What this town can ask of another one: more in a later age. */
    static Price demand(Lord other) {
        return new Price(0, 0, 100 + 50 * other.age.ordinal(), 0);
    }

    /** How much stronger the other town is: 0 for the same, 1 for two times as strong, -1 for half as strong. */
    double strength(Lord lord, Lord other) {
        return Math.log((realm.score(other) + 60.0) / (realm.score(lord) + 60.0)) / Math.log(2);
    }
}
