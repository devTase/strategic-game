package org.hsh.games.aoe.web;

import org.hsh.games.aoe.realm.FairOrder;
import org.hsh.games.aoe.realm.Jubilee;
import org.hsh.games.aoe.realm.Order;

import java.util.List;

/** The orders of the page for the event of the week. All of them begin with {@code fair}. */
final class Fairground {
    private Fairground() {
    }

    static Order order(List<String> parts) {
        return switch (RealmGame.part(parts, 1)) {
            case "prize" -> new FairOrder.TakePrize(RealmGame.number(parts, 2));
            case "touch" -> new FairOrder.Touch(RealmGame.number(parts, 2), parts.size() > 3 ? RealmGame.number(parts, 3) : 0);
            case "wear" -> new FairOrder.Wear(parts.size() > 2 ? Jubilee.valueOf(parts.get(2)) : null);
            case "close" -> new FairOrder.Close();
            default -> throw new IllegalArgumentException("Unknown order: fair " + parts.get(1));
        };
    }
}
