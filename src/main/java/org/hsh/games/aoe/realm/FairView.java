package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the page shows about the event of the week. */
public final class FairView {
    private FairView() {
    }

    /** What is the same in each game. */
    public static Map<String, Object> rules() {
        Map<String, Object> events = new LinkedHashMap<>();
        for (Jubilee j : Jubilee.values()) events.put(j.name(), Map.of("label", j.label, "text", j.text, "toy", j.toy, "frame", j.frame, "ornament", j.ornament.label, "stuff", j.stuff.ordinal()));
        return Map.of("events", events, "early", Fairs.early(),
                "steps", Fairs.STEPS.stream().map(s -> Map.of("points", s.points(), "treat", s.step().treat(), "label", s.step().treat().label, "gems", s.step().gems())).toList(),
                "cups", Fairs.CUPS.stream().map(c -> Map.of("last", c.last(), "gems", c.gems(), "hasChest", c.hasChest(), "isRoyal", c.isRoyal())).toList(),
                "errand", Fairs.ERRAND, "toy", Map.of("points", Toys.POINTS, "bonus", Toys.BONUS, "middle", Toys.MIDDLE, "swing", Toys.SWING, "hold", Toys.HOLD, "late", Toys.LATE, "look", Toys.LOOK));
    }

    /** Puts the data of the event into the state of the page. A town that has fallen has no event and no toys any more. */
    public static Map<String, Object> add(Map<String, Object> state, Realm realm) {
        Lord lord = realm.lords.getFirst();
        Fair fair = lord.fair;
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("event", lord.isFallen ? null : fair.event);
        one.put("frames", List.copyOf(fair.frames));
        one.put("frame", fair.frame);
        one.put("farewell", fair.farewell == null || lord.isFallen ? null : farewell(fair.farewell));
        one.put("toys", lord.isFallen ? List.of() : fair.toys.stream().map(FairView::toy).toList());
        one.put("played", lord.isFallen ? List.of() : fair.played.stream().map(FairView::played).toList());
        if (fair.event != null && !lord.isFallen) event(one, realm, lord);
        state.put("fair", one);
        return state;
    }

    private static void event(Map<String, Object> one, Realm realm, Lord lord) {
        Fair fair = lord.fair;
        one.put("days", Fairs.daysLeft(lord));
        one.put("points", fair.points);
        List<Object> taken = new ArrayList<>();
        for (boolean isTaken : fair.taken) taken.add(isTaken ? 1 : 0);
        one.put("taken", taken);
        one.put("harvest", RealmView.price(Merchant.scaled(lord, Treat.HARVEST.loot)));
        one.put("loot", Merchant.scaled(lord, Toys.LOOT));
        one.put("ways", fair.event.ways.stream().map(w -> List.of(w.merit(), w.merit().label, w.share(lord), w.points())).toList());
        one.put("places", fair.standings.places(realm, fair.points).stream().map(p -> List.of(p.town(), realm.lords.get(p.town()).name(), p.points())).toList());
    }

    private static Map<String, Object> toy(Toy t) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", t.id);
        one.put("event", t.event);
        one.put("x", t.x);
        one.put("y", t.y);
        one.put("isLucky", t.isLucky);
        one.put("step", t.step);
        one.put("turn", t.turn);
        one.put("at", t.at);
        one.put("moves", List.copyOf(t.moves));
        one.put("trail", List.copyOf(t.trail));
        return one;
    }

    private static List<Object> played(Toy.Played p) {
        return List.of(p.number(), p.toy(), p.event(), p.x(), p.y(), p.isFine(), p.spot(), p.points(), p.loot());
    }

    private static List<Object> farewell(Fair.Farewell f) {
        return List.of(f.number(), f.event(), f.place(), f.towns(), f.points(), f.gems(), f.hasChest(), f.isRoyal());
    }
}
