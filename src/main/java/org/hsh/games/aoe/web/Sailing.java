package org.hsh.games.aoe.web;

import org.hsh.games.aoe.realm.Helm;
import org.hsh.games.aoe.realm.Hut;
import org.hsh.games.aoe.realm.Order;
import org.hsh.games.aoe.realm.SeaOrder;
import org.hsh.games.aoe.realm.Tribe;

import java.util.List;

/** The orders of the page for the unknown sea. All of them begin with {@code sea}. */
final class Sailing {
    private Sailing() {
    }

    static Order order(List<String> parts) {
        return switch (RealmGame.part(parts, 1)) {
            case "depart" -> new SeaOrder.Depart(RealmGame.number(parts, 2), RealmGame.number(parts, 3), RealmGame.number(parts, 4), RealmGame.part(parts, 5).equals("rent"));
            case "steer" -> new SeaOrder.Steer(RealmGame.number(parts, 2));
            case "choose" -> new SeaOrder.Choose(RealmGame.number(parts, 2));
            case "explore" -> new SeaOrder.Explore(RealmGame.number(parts, 2));
            case "engage" -> new SeaOrder.Engage();
            case "act" -> new SeaOrder.Act(Helm.valueOf(RealmGame.part(parts, 2)));
            case "back" -> new SeaOrder.TurnBack();
            case "home" -> new SeaOrder.GoHome();
            case "trade" -> new SeaOrder.Barter(Tribe.valueOf(RealmGame.part(parts, 2)));
            case "settle" -> new SeaOrder.Settle();
            case "raise" -> new SeaOrder.Raise(RealmGame.number(parts, 2), Hut.valueOf(RealmGame.part(parts, 3)));
            case "giveup" -> new SeaOrder.GiveUp(RealmGame.number(parts, 2));
            default -> throw new IllegalArgumentException("Unknown order: sea " + parts.get(1));
        };
    }
}
