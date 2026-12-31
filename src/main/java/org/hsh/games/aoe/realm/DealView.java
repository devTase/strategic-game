package org.hsh.games.aoe.realm;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the page gets about the deals on the map and about the traders of the player. */
final class DealView {
    private DealView() {
    }

    static Map<String, Object> rules() {
        Map<String, Object> stalls = new LinkedHashMap<>();
        for (Stall s : Stall.values()) stalls.put(s.name(), Map.of("label", s.label, "stuff", s.stuff.ordinal()));
        return Map.of("stalls", stalls);
    }

    /** The town also hears about a deal in unknown land when one of its carts goes there. */
    static Map<String, Object> state(Realm realm, Lord lord) {
        boolean isPlayer = lord.id == Realm.PLAYER;
        return Map.of("deals", realm.bargains.deals.stream().filter(d -> isPlayer && (d.cart != 0 || lord.known.has(d.x, d.y))).map(d -> deal(realm, d)).toList(),
                "ventures", realm.census.units(lord.id).stream().filter(u -> u.venture != null).map(DealView::venture).toList());
    }

    private static Map<String, Object> deal(Realm realm, Deal d) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", d.id);
        one.put("stall", d.stall);
        one.put("x", d.x);
        one.put("y", d.y);
        one.put("amount", d.amount);
        one.put("gems", d.stall.gems);
        one.put("isDangerous", d.isDangerous);
        one.put("left", Math.max(0, d.until - realm.ticks()));
        one.put("cart", Peddlers.cart(realm, d) == null ? 0 : d.cart);
        return one;
    }

    private static Map<String, Object> venture(Unit u) {
        Venture v = u.venture;
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("unit", u.id);
        one.put("deal", u.task == Task.ROVE ? v.deal : 0);
        one.put("isTrading", v.isTrading);
        one.put("isStuck", v.isStuck);
        one.put("gems", v.gems);
        one.put("trips", v.trips);
        one.put("earned", List.of(v.earned[0], v.earned[1], v.earned[2], v.earned[3], v.earnedGems));
        if (v.lastLoad != null) one.put("last", List.of(v.lastLoad.ordinal(), v.lastAmount, v.lastGems));
        return one;
    }
}
