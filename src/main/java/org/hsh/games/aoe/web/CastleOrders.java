package org.hsh.games.aoe.web;

import org.hsh.games.aoe.realm.CastleOrder;
import org.hsh.games.aoe.realm.Kind;
import org.hsh.games.aoe.realm.Order;

import java.util.List;

/** The orders for the soldiers in the castle, from their parts. */
final class CastleOrders {
    private CastleOrders() {
    }

    static Order read(List<String> parts) {
        return switch (parts.getFirst()) {
            case "drill" -> new CastleOrder.Drill(RealmGame.number(parts, 1), Kind.valueOf(RealmGame.part(parts, 2)), RealmGame.number(parts, 3));
            case "callout" -> new CastleOrder.CallOut(RealmGame.number(parts, 1));
            case "goin" -> new CastleOrder.GoIn(RealmGame.units(parts, 1));
            default -> new CastleOrder.ManWalls(RealmGame.number(parts, 1), RealmGame.number(parts, 2));
        };
    }
}
