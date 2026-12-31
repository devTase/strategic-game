package org.hsh.games.aoe.realm;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Why buildings of one town cannot go up now, for the list of all buildings. The rules and the texts are those of the
 * engine, so the page does not examine them again.
 */
public final class LevelView {
    private LevelView() {
    }

    /** The same view with {@code holds}: for each building that must wait, if its rules stop it, and why. */
    public static Map<String, Object> with(Map<String, Object> view, Realm realm, int player) {
        view.put("holds", holds(realm, realm.lords.get(player)));
        return view;
    }

    /** 1 is for a rule, and 0 is for a price that the town cannot pay. A building that can go up has no entry. */
    private static Map<Integer, List<Object>> holds(Realm realm, Lord lord) {
        Map<Integer, List<Object>> holds = new LinkedHashMap<>();
        for (Site site : realm.census.sites(lord.id)) {
            if (site.owner != lord.id || !site.isReady || site.structure.perk() == null) continue;
            String obstacle = realm.upgrades.obstacle(lord, site);
            if (obstacle != null) holds.put(site.id, List.of(1, obstacle));
            else if (!lord.canPay(Upgrades.price(site, lord.age))) holds.put(site.id, List.of(0, lord.missing(Upgrades.price(site, lord.age))));
        }
        return holds;
    }
}
