package org.hsh.games.aoe.web;

import org.hsh.games.aoe.realm.Attire;
import org.hsh.games.aoe.realm.Champion;
import org.hsh.games.aoe.realm.DecorOrder;
import org.hsh.games.aoe.realm.Order;
import org.hsh.games.aoe.realm.Ornament;

import java.util.List;

/** The orders of the page for ornaments and clothes. In the ones with a place, the tiles begin with the third part. */
final class Adornment {
    /** The part with the first tile. */
    static final int PLACE = 2;

    private Adornment() {
    }

    static Order order(List<String> parts) {
        return switch (parts.getFirst()) {
            case "plant" -> new DecorOrder.Place(ornament(parts), tile(parts, 0), tile(parts, 1));
            case "pave" -> new DecorOrder.Lay(ornament(parts), tile(parts, 0), tile(parts, 1), tile(parts, 2), tile(parts, 3));
            case "sweep" -> new DecorOrder.Sweep(tile(parts, 0), tile(parts, 1), tile(parts, 2), tile(parts, 3));
            case "shift" -> new DecorOrder.Shift(RealmGame.number(parts, 1), tile(parts, 0), tile(parts, 1));
            case "putaway" -> new DecorOrder.PutAway(RealmGame.number(parts, 1));
            case "tailor" -> new DecorOrder.BuyAttire(Attire.valueOf(RealmGame.part(parts, 1)));
            default -> new DecorOrder.Wear(Champion.valueOf(RealmGame.part(parts, 1)), parts.size() > 2 ? Attire.valueOf(parts.get(2)) : null);
        };
    }

    private static Ornament ornament(List<String> parts) {
        return Ornament.valueOf(RealmGame.part(parts, 1));
    }

    private static int tile(List<String> parts, int index) {
        return RealmGame.number(parts, PLACE + index);
    }
}
