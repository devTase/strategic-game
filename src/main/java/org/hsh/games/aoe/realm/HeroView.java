package org.hsh.games.aoe.realm;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the page gets about heroes and their powers. */
final class HeroView {
    private HeroView() {
    }

    /** What is the same in each game. */
    static Map<String, Object> rules() {
        Map<String, Object> heroes = new LinkedHashMap<>();
        for (Champion c : Champion.values()) {
            heroes.put(c.name(), Map.of("label", c.label, "title", c.title, "rarity", c.rarity, "talent", c.talent.effect, "reach", c.reach, "power", power(c.power),
                "isFromStory", c.isFromStory()));
        }
        return heroes;
    }

    private static Map<String, Object> power(Power p) {
        return Map.of("id", p, "label", p.label, "effect", p.effect, "rest", p.rest, "range", p.range);
    }

    /** The heroes of a town, and the runes for the next mythic one. */
    static void put(Map<String, Object> view, Realm realm, Lord lord) {
        view.put("heroes", lord.heroes.stream().map(h -> hero(realm, h)).toList());
        view.put("runes", lord.runes);
    }

    private static Map<String, Object> hero(Realm realm, Hero h) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", h.champion);
        one.put("level", h.level);
        one.put("experience", RealmView.round((double) h.experience / h.needed()));
        one.put("stars", h.stars);
        one.put("cards", h.cards);
        one.put("allCards", h.allCards());
        one.put("cardsNeeded", h.cardsNeeded());
        one.put("hp", h.hp());
        one.put("attack", h.attack());
        one.put("armour", h.armour());
        one.put("unit", h.unit);
        one.put("rest", h.unit != 0 ? 0 : Math.max(0, h.readyAt - realm.ticks()));
        one.put("wait", Math.max(0, h.powerAt - realm.ticks()));
        one.put("isWorth", realm.powers.isWorth(h));
        one.put("gear", h.gear.values().stream().map(BagView::gear).toList());
        return one;
    }

    /** A power that goes on now. The page draws it. */
    static Map<String, Object> spell(Realm realm, Spell s) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", s.at + "-" + s.hero);
        one.put("power", s.power);
        one.put("owner", s.owner);
        one.put("hero", s.hero);
        one.put("x", RealmView.round(s.x));
        one.put("y", RealmView.round(s.y));
        one.put("range", s.power == Power.VOLLEY || s.power == Power.METEOR ? Powers.VOLLEY_RANGE : s.power.range);
        one.put("time", List.of(realm.ticks() - s.at, s.power.shown()));
        one.put("hits", s.hits.stream().map(RealmView::round).toList());
        one.put("held", s.held.stream().map(realm.units::get).filter(u -> u != null && realm.powers.isHeld(u)).map(u -> u.id).toList());
        return one;
    }
}
