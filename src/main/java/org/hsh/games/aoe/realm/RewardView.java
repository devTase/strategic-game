package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the page gets about the prizes that wait for the player: gifts, tasks, medals and the saga. */
final class RewardView {
    private RewardView() {
    }

    /** What is the same in each game. */
    static Map<String, Object> rules() {
        Map<String, Object> rules = new LinkedHashMap<>();
        rules.put("errand", Duty.GEMS);
        rules.put("pass", Passes.rules());
        rules.put("packs", Parcels.rules());
        rules.put("bundles", Till.rules());
        rules.put("medals", Arrays.stream(Medal.values()).map(m -> Map.of("id", m, "label", m.label, "text", m.text, "amounts", Arrays.stream(m.amounts).boxed().toList())).toList());
        rules.put("medalGems", Arrays.stream(Medal.GEMS).boxed().toList());
        Map<String, Object> sagas = new LinkedHashMap<>();
        for (Saga s : Saga.values()) sagas.put(s.name(), Map.of("label", s.label, "text", s.text, "friend", friend(s.friend, s.animal), "last", friend(s.lastFriend, s.lastAnimal)));
        rules.put("sagas", sagas);
        List<Object> steps = new ArrayList<>();
        for (Step s : Step.ALL) steps.add(Map.of("treat", s.treat(), "label", s.treat().label, "gems", s.gems(), "repeats", s.treat().repeats(), "fame", Step.fame(steps.size() + 1)));
        rules.put("steps", steps);
        rules.put("fame", Map.of("errand", Sagas.ERRAND, "gift", Sagas.GIFT, "more", Step.MORE));
        return rules;
    }

    private static Map<String, Object> friend(Champion hero, Beast beast) {
        return hero == null ? Map.of("beast", beast) : Map.of("hero", hero);
    }

    static Map<String, Object> state(Lord lord) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("daily", daily(lord));
        view.put("pass", Passes.view(lord));
        view.put("medals", Arrays.stream(Medal.values()).map(m -> List.of(lord.medals[m.ordinal()], m.done(lord))).toList());
        view.put("saga", lord.chronicle == null ? null : saga(lord));
        return view;
    }

    private static Map<String, Object> saga(Lord lord) {
        Chronicle now = lord.chronicle;
        Map<String, Object> loot = new LinkedHashMap<>();
        for (Treat t : Treat.values()) if (t.loot != null) loot.put(t.name(), RealmView.price(Merchant.scaled(lord, t.loot)));
        List<Object> taken = new ArrayList<>();
        for (boolean isTaken : now.taken) taken.add(isTaken ? 1 : 0);
        List<Object> ways = Arrays.stream(Duty.values()).map(d -> (Object) List.of(d, d.label, Sagas.share(lord, d), d.fame)).toList();
        return Map.of("id", now.saga, "days", Sagas.daysLeft(lord), "fame", now.fame, "taken", taken, "chests", now.chests, "loot", loot, "ways", ways);
    }

    /** The gifts of these seven days and the tasks of today. */
    private static Map<String, Object> daily(Lord lord) {
        int all = Gift.values().length;
        int taken = !lord.isGiftReady && lord.gifts > 0 && lord.gifts % all == 0 ? all : lord.gifts % all;
        List<Object> gifts = new ArrayList<>();
        for (Gift g : Gift.values()) gifts.add(Map.of("loot", RealmView.price(Merchant.scaled(lord, g.loot)), "gems", g.gems, "chest", g.chest == null ? "" : g.chest.name().toLowerCase()));
        List<Object> errands = new ArrayList<>();
        for (Errand e : lord.errands) errands.add(Map.of("label", e.duty().label, "done", Daily.done(lord, e), "amount", e.amount(), "isPaid", e.isPaid()));
        return Map.of("gifts", gifts, "taken", taken, "isGiftReady", lord.isGiftReady, "errands", errands);
    }
}
