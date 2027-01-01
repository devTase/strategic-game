package org.hsh.games.aoe.realm;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Executes the orders for the battalions, in the town and on the field. */
record WarOrders(Realm realm, Lord lord) {
    /** Before the battle the player puts the battalions in this part of the field. */
    static final double FIRST = 90;
    static final double LAST = 540;
    static final double EDGE = 100;
    private static final double GAP = 215;

    Reply execute(Order.Campaign order) {
        Recruits muster = new Recruits(realm, lord);
        return switch (order) {
            case Order.Raise o -> muster.raise(o.arm());
            case Order.Fill o -> muster.fill(o.battalion());
            case Order.Disband o -> muster.disband(o.battalion());
            case Order.Lead o -> muster.lead(o.battalion(), o.hero());
            case Order.Declare o -> new Campaigns(realm, lord).declare(o.foe(), o.odds());
            case Order.Withdraw o -> new Campaigns(realm, lord).leave();
            case Order.Rule o -> new Conquest(realm, lord).execute(o);
            case Order.Command o -> lord.host.war == null ? Reply.no("Your battalions are at home.") : command(lord.host.war, o);
        };
    }

    private Reply command(War war, Order.Command order) {
        return switch (order) {
            case Order.Deploy o -> deploy(war, o);
            case Order.Begin o -> begin(war);
            case Order.Tempo o -> tempo(war, o.pace());
            case Order.Drive o -> drive(war, own(war, o.corps()), o);
            case Order.Storm o -> storm(war, own(war, o.corps()), o.target());
            case Order.Stance o -> stance(war, own(war, o.corps()), o.will());
            case Order.Array o -> array(war, own(war, o.corps()), o.formation());
            case Order.Inspire o -> inspire(war, war.corps(o.corps(), 0));
        };
    }

    /** The own battalions of an order that still stand. */
    private static List<Corps> own(War war, List<Integer> ids) {
        return ids.stream().distinct().map(id -> war.corps(id, 0)).filter(Objects::nonNull).filter(Corps::isStanding).toList();
    }

    private static Reply deploy(War war, Order.Deploy o) {
        Corps corps = war.corps(o.corps(), 0);
        if (corps == null) return Reply.no("There is no such battalion.");
        if (war.isBegun) return Reply.no("The battle goes on already.");
        Campaigns.set(war, corps, Math.clamp(o.x(), FIRST, LAST), Math.clamp(o.y(), EDGE, Field.HIGH - EDGE));
        return Reply.OK;
    }

    private static Reply begin(War war) {
        if (war.isBegun) return Reply.no("The battle goes on already.");
        war.isBegun = true;
        return Reply.OK;
    }

    private static Reply tempo(War war, int pace) {
        if (pace != 0 && pace != 1 && pace != 2 && pace != 4) return Reply.no("Time in a battle goes 1, 2 or 4 times as fast, or stands still.");
        war.pace = pace;
        return Reply.OK;
    }

    /** Null if these battalions can do something. */
    private static Reply no(War war, List<Corps> group) {
        if (!war.isFight()) return Reply.no(war.isBegun ? "The battle is over." : "The battle did not begin.");
        return group.isEmpty() ? Reply.no("Choose a battalion first.") : null;
    }

    /** Some battalions together stand beside each other at the new place, in the order that they have now. */
    private static Reply drive(War war, List<Corps> group, Order.Drive o) {
        Reply no = no(war, group);
        if (no != null) return no;
        List<Corps> line = group.stream().sorted(Comparator.comparingDouble(c -> c.middleY)).toList();
        double room = Math.min(GAP, (Field.HIGH - 2 * EDGE) / Math.max(1, line.size() - 1));
        double half = room * (line.size() - 1) / 2;
        double y = Math.clamp(o.y(), EDGE + half, Field.HIGH - EDGE - half);
        for (int i = 0; i < line.size(); i++) line.get(i).go(Math.clamp(o.x(), 40, Field.WIDE - 40), y - half + i * room);
        return Reply.OK;
    }

    private static Reply storm(War war, List<Corps> group, int target) {
        Reply no = no(war, group);
        if (no != null) return no;
        Corps enemy = war.corps(target, 1);
        if (enemy == null || !enemy.isStanding()) return Reply.no("This battalion does not fight.");
        group.forEach(c -> c.storm(target));
        return Reply.OK;
    }

    private static Reply stance(War war, List<Corps> group, Will will) {
        Reply no = no(war, group);
        if (no != null) return no;
        if (will != Will.HOLD && will != Will.AUTO) return Reply.no("This needs a place or a target.");
        group.forEach(c -> c.stop(will));
        return Reply.OK;
    }

    private static Reply array(War war, List<Corps> group, Formation formation) {
        if (group.isEmpty()) return Reply.no("Choose a battalion first.");
        if (war.winner >= 0) return Reply.no("The battle is over.");
        for (Corps corps : group) {
            corps.formation = formation;
            if (war.isBegun) new Warfare(war).close(corps);
            else Campaigns.set(war, corps, corps.x, corps.y);
        }
        return Reply.OK;
    }

    private static Reply inspire(War war, Corps corps) {
        if (corps == null) return Reply.no("There is no such battalion.");
        Reply no = no(war, List.of(corps));
        if (no != null) return no;
        Feats feats = new Feats(war);
        String obstacle = feats.obstacle(corps);
        if (obstacle != null) return Reply.no(obstacle);
        feats.start(corps);
        return Reply.OK;
    }
}
