package org.hsh.games.aoe.realm;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the page gets about the towns that the player rules or can rule now. */
final class ConquestView {
    private ConquestView() {
    }

    static Map<String, Object> of(Realm realm, Lord lord) {
        Dominion dominion = lord.host.dominion;
        Conquest conquest = new Conquest(realm, lord);
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("most", conquest.most());
        view.put("next", conquest.next());
        Campaigns campaigns = new Campaigns(realm, lord);
        view.put("isGreat", campaigns.part(campaigns.ready().stream().mapToInt(Battalion::ready).sum()) >= Campaigns.GREAT_PART);
        List<Integer> broken = dominion.resolves.entrySet().stream().filter(e -> e.getValue().left == 0).map(Map.Entry::getKey).toList();
        view.put("broken", broken);
        if (!broken.isEmpty()) view.putAll(Map.of("loot", RealmView.price(conquest.loot()), "gifts", conquest.gifts(null)));
        view.put("towns", dominion.fiefs.stream().map(f -> fief(conquest, f)).toList());
        view.put("assault", dominion.assault == null ? null : assault(realm, lord, conquest, dominion.assault));
        Fate fate = dominion.fate;
        view.put("fate", fate == null ? null : List.of(fate.number(), fate.verdict(), fate.town(), fate.war(), dominion.resistance(fate.town())));
        return view;
    }

    private static Map<String, Object> fief(Conquest conquest, Fief fief) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", fief.town);
        one.put("hero", fief.hero);
        one.put("unrest", fief.unrest);
        one.put("gifts", conquest.gifts(fief.hero));
        one.put("held", fief.held);
        return one;
    }

    private static Map<String, Object> assault(Realm realm, Lord lord, Conquest conquest, Assault assault) {
        Campaigns campaigns = new Campaigns(realm, lord);
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("town", assault.town);
        one.put("foe", assault.foe);
        one.put("menace", assault.menace);
        one.put("name", conquest.foe(assault));
        one.put("isRebellion", assault.isRebellion());
        one.put("left", assault.left);
        one.put("war", assault.war);
        one.put("chance", conquest.chance(lord.host.dominion.fief(assault.town)));
        one.put("soldiers", campaigns.ready().isEmpty() ? 0 : campaigns.strength(assault));
        one.put("prize", campaigns.ready().isEmpty() ? null : WarView.prize(campaigns, Odds.FAIR));
        return one;
    }
}
