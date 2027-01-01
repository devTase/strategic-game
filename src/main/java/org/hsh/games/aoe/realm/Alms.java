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
    private final Fellowship all;
    private final Clans clans;

    Alms(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        this.all = lord.fellowship;
        this.clans = new Clans(realm, lord);
    }

    Reply ask(Stuff stuff) {
        if (all.clan == null) return Reply.no("You are in no clan.");
        if (all.askAt > realm.ticks()) return Reply.no("Your clan helped you a short time ago.");
        List<Lord> rich = clans.others().stream().map(realm.lords::get).filter(l -> !l.isFallen && l.stock[stuff.ordinal()] >= RICH).toList();
        if (rich.isEmpty()) return Reply.no("No town of your clan has enough " + stuff.label.toLowerCase() + " now.");
        Price gift = Price.only(stuff, GIFT);
        for (Lord other : rich) other.pay(gift);
        lord.refund(Price.only(stuff, GIFT * rich.size()));
        all.askAt = realm.ticks() + REST;
        clans.earn(POINTS);
        lord.tell(Notice.Tone.GOOD, String.join(" and ", rich.stream().map(Lord::name).toList()) + (rich.size() == 1 ? " sends you " : " send you ") + GIFT * rich.size() + " " + stuff.label.toLowerCase() + ".", -1, -1);
        return Reply.OK;
    }

    Reply answer(boolean isYes) {
        Fellowship.Plea plea = all.plea;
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
        all.plea = null;
        all.pleaAt = realm.ticks() + PAUSE;
    }

    /** One time each second. */
    void check() {
        if (all.plea != null) {
            if (all.plea.until() <= realm.ticks() || !all.clan.towns.contains(all.plea.town())) end();
            return;
        }
        if (realm.ticks() < all.pleaAt) return;
        List<Fellowship.Plea> pleas = new ArrayList<>();
        for (int town : clans.others()) {
            for (Stuff stuff : List.of(Stuff.FOOD, Stuff.WOOD)) {
                if (realm.lords.get(town).stock[stuff.ordinal()] < POOR) pleas.add(new Fellowship.Plea(town, stuff, realm.ticks() + PATIENCE));
            }
        }
        if (pleas.isEmpty()) return;
        all.plea = pleas.get(all.luck.nextInt(pleas.size()));
        lord.tell(Notice.Tone.NEWS, realm.lords.get(all.plea.town()).name() + " asks your clan for " + GIFT + " " + all.plea.stuff().label.toLowerCase() + ".", -1, -1);
    }
}
