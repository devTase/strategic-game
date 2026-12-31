package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the page gets about the inventory and the smith. */
final class BagView {
    private BagView() {
    }

    /** What is the same in each game. */
    static void rules(Map<String, Object> rules) {
        rules.put("slots", Arrays.stream(Slot.values()).map(s -> Map.of("id", s, "label", s.label)).toList());
        rules.put("parts", Arrays.stream(Part.values()).map(p -> Map.of("id", p, "label", p.label, "source", p.source, "gold", p.gold)).toList());
        rules.put("bag", Fortune.BAG);
        rules.put("smithy", Map.of("fuse", Smithy.FUSE, "recycle", list(Smithy.RECYCLE), "reforge", list(Smithy.REFORGE), "forge", forge()));
    }

    /** For each slot the price of a thing of each category. */
    private static Map<String, Object> forge() {
        Map<String, Object> all = new LinkedHashMap<>();
        for (Slot slot : Slot.values()) {
            List<Object> prices = new ArrayList<>();
            for (Rarity rarity : Rarity.values()) {
                if (rarity != Rarity.MYTHIC) prices.add(Map.of("name", slot.name(rarity), "gold", Smithy.gold(rarity), "parts", list(Smithy.parts(slot, rarity)), "buffs", Trait.sure(rarity)));
            }
            all.put(slot.name(), prices);
        }
        return all;
    }

    static void put(Map<String, Object> view, Lord lord) {
        view.put("bag", lord.bag.stream().map(BagView::gear).toList());
        view.put("parts", list(lord.parts));
    }

    private static List<Integer> list(int[] numbers) {
        return Arrays.stream(numbers).boxed().toList();
    }

    static Map<String, Object> gear(Gear g) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", g.id());
        one.put("slot", g.slot());
        one.put("rarity", g.rarity());
        one.put("name", g.name());
        one.put("effect", g.effect());
        one.put("power", g.power());
        one.put("worth", g.worth());
        one.put("gold", g.rarity().gold);
        one.put("traits", g.traits().stream().map(t -> List.of(t.buff(), t.effect())).toList());
        return one;
    }
}
