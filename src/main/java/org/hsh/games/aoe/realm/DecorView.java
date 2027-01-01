package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the page shows about ornaments, the beauty of the town and the clothes of the heroes. */
final class DecorView {
    private DecorView() {
    }

    /** What is the same in each game. */
    static Map<String, Object> rules() {
        Map<String, Object> rules = new LinkedHashMap<>();
        rules.put("groups", Arrays.stream(Ornament.Group.values()).map(g -> Map.of("id", g, "label", g.label)).toList());
        rules.put("ornaments", Arrays.stream(Ornament.values()).map(DecorView::ornament).toList());
        rules.put("beauty", Arrays.stream(Beauty.values()).map(b -> Map.of("label", b.label, "least", b.least, "gems", b.gems)).toList());
        rules.put("attires", Arrays.stream(Attire.values()).map(DecorView::attire).toList());
        rules.putAll(Map.of("most", Ornaments.MOST, "reach", Ornaments.REACH, "longest", Ornaments.LONGEST));
        return rules;
    }

    private static Map<String, Object> ornament(Ornament o) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", o);
        one.put("label", o.label);
        one.put("group", o.group);
        one.put("size", o.size);
        one.put("beauty", o.beauty);
        one.put("price", RealmView.price(o.price));
        one.put("gems", o.gems);
        one.put("isRare", o.origin != null);
        one.put("counted", o.counted());
        one.put("isLine", o.isLine());
        one.put("isWay", o.isWay());
        return one;
    }

    private static Map<String, Object> attire(Attire a) {
        return Map.of("id", a, "label", a.label, "tone", a.tone == null ? "" : a.tone, "gems", a.gems);
    }

    /** Puts all of it into the state, but only after a change. */
    static void put(Map<String, Object> state, Realm realm, Lord lord, long since) {
        if (Math.max(lord.decor.revision, realm.stretched) > since || since == 0) state.put("decor", of(lord));
    }

    private static Map<String, Object> of(Lord lord) {
        Decor decor = lord.decor;
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("pieces", decor.pieces.stream().map(p -> List.of(p.id(), p.what().ordinal(), p.x(), p.y())).toList());
        one.put("store", decor.store);
        one.put("beauty", decor.beauty());
        one.put("level", decor.reached);
        one.put("clothes", Arrays.stream(Attire.values()).filter(a -> a.isFromStart() || decor.clothes.contains(a)).toList());
        one.put("worn", decor.worn);
        one.put("origins", origins(lord));
        one.put("joys", decor.joys.stream().map(DecorView::joy).toList());
        return one;
    }

    /** How the town gets the rare things that it does not have yet. */
    private static Map<String, String> origins(Lord lord) {
        Map<String, String> words = new LinkedHashMap<>();
        for (Ornament o : Ornament.values()) if (o.origin != null && !lord.decor.earned.contains(o)) words.put(o.name(), o.origin.words(lord));
        for (Attire a : Attire.values()) if (a.origin != null && !lord.decor.clothes.contains(a)) words.put(a.name(), a.origin.words(lord));
        return words;
    }

    private static Map<String, Object> joy(Joy joy) {
        return Map.of("number", joy.number(), "ornaments", joy.ornaments(), "clothes", joy.clothes(), "beauty", joy.beauty() == null ? "" : joy.beauty().label, "gems", joy.gems());
    }
}
