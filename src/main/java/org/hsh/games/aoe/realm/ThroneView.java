package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The black tower for the page. Everybody knows its place and who is on its throne, but not who stands there. */
final class ThroneView {
    private ThroneView() {
    }

    static Map<String, Object> rules() {
        Map<String, Object> rules = new LinkedHashMap<>(Map.of("range", Thrones.RANGE, "village", Hollow.RADIUS));
        rules.putAll(Map.of("seconds", Thrones.SECONDS, "steps", Thrones.STEPS, "stepTicks", Thrones.STEP_TICKS, "prizeTicks", Thrones.PRIZE_TICKS, "gems", Thrones.GEMS, "safe", Upgrades.SAFE, "least", gains(0), "most", gains(Thrones.STEPS),
                "boons", Arrays.stream(Boon.values()).map(b -> Map.of("id", b, "label", b.label, "effect", b.effect, "rest", b.rest)).toList()));
        return rules;
    }

    /** The bonus in percent, and the gold for each second. */
    private static List<Object> gains(int step) {
        return List.of((int) Math.round(100 * Thrones.bonus(step)), RealmView.round(Thrones.gold(step)));
    }

    /** Null on a map without the tower. */
    static Map<String, Object> state(Realm realm) {
        Throne throne = realm.throne;
        if (throne == null) return null;
        Map<String, Object> view = new LinkedHashMap<>();
        boolean isMine = throne.holder == Realm.PLAYER;
        boolean isSeen = isMine || realm.isVisible(Realm.PLAYER, throne.x, throne.doorY());
        view.put("site", throne.site);
        view.put("place", List.of(throne.x, throne.y));
        view.put("holder", throne.holder);
        view.put("held", throne.holder < 0 ? 0 : realm.ticks() - throne.since);
        view.put("best", best(throne));
        view.put("step", realm.thrones.step());
        view.putAll(Map.of("bonus", gains(realm.thrones.step()).get(0), "gold", gains(realm.thrones.step()).get(1)));
        view.put("hasBoss", throne.holder < 0 && realm.thrones.boss() != null);
        view.putAll(Map.of("taker", isSeen ? throne.taker : Realm.WILD, "seconds", isSeen ? throne.seconds : 0, "isContested", isSeen && throne.isContested));
        view.put("boon", throne.boon);
        view.put("canTake", realm.thrones.canTake(Realm.PLAYER));
        if (isMine) mine(realm, view);
        return view;
    }

    private static void mine(Realm realm, Map<String, Object> view) {
        Throne throne = realm.throne;
        view.put("wait", Math.max(0, throne.boonAt - realm.ticks()));
        view.put("prize", Math.max(0, throne.prizeAt - realm.ticks()));
        view.put("prizes", throne.prizes);
        view.put("blessed", Math.max(0, throne.blessedUntil - realm.ticks()));
        view.put("called", Math.max(0, throne.calledUntil - realm.ticks()));
    }

    /** The towns with the longest time on the throne: the town and the time. */
    private static List<Object> best(Throne throne) {
        List<Integer> towns = new ArrayList<>();
        for (int i = 0; i < throne.longest.length; i++) if (throne.longest[i] > 0) towns.add(i);
        towns.sort((a, b) -> Integer.compare(throne.longest[b], throne.longest[a]));
        return towns.stream().limit(3).map(i -> (Object) List.of(i, throne.longest[i])).toList();
    }
}
