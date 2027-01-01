package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.List;

/** The help between the members of a clan: food and wood for the player, and what a member asks him for. */
final class Alms {
    /** Pieces of one help, and what a member must have before it sends some. */
    static final int GIFT = Envoys.GIFT;
    static final int RICH = 500;
    /** With less than this a member asks for more. */
    private static final int POOR = 100;
    /** The player can ask one time in this time. */
    static final int REST = 6000;
    /** A member waits so long for an answer, and the next one asks after a pause. */
    private static final int PATIENCE = 3000;
    static final int PAUSE = 3000;
    /** Points for the clan. */
    static final int POINTS = 10;
    private static final double TRUST = 14;

    private final Realm realm;
    private final Lord lord;
    private final Fellowship fellowship;
    private final Clans clans;

    Alms(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        this.fellowship = lord.fellowship;
        this.clans = new Clans(realm, lord);
    }

    Reply ask(Stuff stuff) {
        if (fellowship.clan == null) return Reply.no("You are in no clan.");
        if (fellowship.askAt > realm.ticks()) return Reply.no("Your clan helped you a short time ago.");
        List<Lord> givers = clans.others().stream().map(realm.lords::get).filter(l -> !l.isFallen && l.stock[stuff.ordinal()] >= RICH).toList();
        String goods = stuff.label.toLowerCase();
        if (givers.isEmpty()) return Reply.no("No town of your clan has enough " + goods + " now.");
        int sum = GIFT * givers.size();
        for (Lord giver : givers) giver.pay(Price.only(stuff, GIFT));
        lord.refund(Price.only(stuff, sum));
        fellowship.askAt = realm.ticks() + REST;
        clans.earn(POINTS);
        String names = String.join(" and ", givers.stream().map(Lord::name).toList());
        lord.tell(Notice.Tone.GOOD, names + (givers.size() == 1 ? " sends you " : " send you ") + sum + " " + goods + ".", -1, -1);
        return Reply.OK;
    }

    Reply answer(boolean isYes) {
        Fellowship.Plea plea = fellowship.plea;
        if (plea == null) return Reply.no("Nobody asks for help.");
        Price gift = Price.only(plea.stuff(), GIFT);
        if (isYes && !lord.canPay(gift)) return Reply.no(lord.missing(gift));
        end();
        if (!isYes) return Reply.OK;
        lord.pay(gift);
        realm.lords.get(plea.town()).refund(gift);
        realm.bond(lord.id, plea.town()).trust(plea.town(), TRUST);
        clans.earn(POINTS);
        return Reply.OK;
    }

    private void end() {
        fellowship.plea = null;
        fellowship.pleaAt = realm.ticks() + PAUSE;
    }

    /** One time each second. */
    void check() {
        Fellowship.Plea plea = fellowship.plea;
        if (plea == null) {
            if (realm.ticks() >= fellowship.pleaAt) hear();
        } else if (plea.until() <= realm.ticks() || !fellowship.clan.towns.contains(plea.town())) end();
    }

    /** One of the poor members asks, if there is one. */
    private void hear() {
        List<Fellowship.Plea> pleas = pleas();
        if (pleas.isEmpty()) return;
        Fellowship.Plea plea = pleas.get(fellowship.luck.nextInt(pleas.size()));
        fellowship.plea = plea;
        lord.tell(Notice.Tone.NEWS, realm.lords.get(plea.town()).name() + " asks your clan for " + GIFT + " " + plea.stuff().label.toLowerCase() + ".", -1, -1);
    }

    private List<Fellowship.Plea> pleas() {
        List<Fellowship.Plea> pleas = new ArrayList<>();
        for (int town : clans.others()) {
            for (Stuff stuff : List.of(Stuff.FOOD, Stuff.WOOD)) {
                if (realm.lords.get(town).stock[stuff.ordinal()] < POOR) pleas.add(new Fellowship.Plea(town, stuff, realm.ticks() + PATIENCE));
            }
        }
        return pleas;
    }
}
