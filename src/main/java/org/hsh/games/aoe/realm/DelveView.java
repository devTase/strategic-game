package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the page gets about the group in a dungeon. */
final class DelveView {
    private DelveView() {
    }

    static Map<String, Object> of(Realm realm, Lord lord) {
        Delve d = lord.delve;
        int time = d.time(realm);
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", d.number);
        one.put("tick", time);
        one.put("pace", Math.max(1, lord.pace));
        room(one, d, time);
        group(one, d);
        loot(one, d);
        one.put("strength", realm.depths.strength(d.people));
        return one;
    }

    private static void room(Map<String, Object> one, Delve d, int time) {
        one.put("den", d.den);
        one.put("level", d.level);
        one.put("room", d.room);
        one.put("chamber", d.chamber);
        one.put("isSecret", d.isSecret);
        one.put("walk", Math.max(0, d.readyAt - time));
        one.put("isFight", d.isFight());
        one.put("isWon", d.isWon);
        one.put("doors", d.doors);
        one.put("place", List.of(d.x, d.y));
        one.put("cries", d.cries);
        one.put("cry", Math.max(0, d.cryUntil - time));
    }

    private static void group(Map<String, Object> one, Delve d) {
        one.put("people", d.people.stream().map(u -> List.of(u.id, u.kind, u.hp, u.maxHp(), u.hero == null ? "" : u.hero.champion.name(), u.reach())).toList());
        one.put("foes", d.foes.stream().map(f -> List.of(f.id, f.kind, f.hp, f.most, f.isBoss ? 1 : 0)).toList());
        one.put("hits", d.hits.stream().map(h -> List.of(h.tick(), h.from(), h.to(), h.amount())).toList());
        one.put("fallen", d.fallen);
    }

    private static void loot(Map<String, Object> one, Delve d) {
        List<Integer> loot = new ArrayList<>(List.of(0, 0, 0, 0));
        loot.set(Stuff.GOLD.ordinal(), (int) d.gold);
        loot.set(d.den.stuff.ordinal(), (int) d.stuff);
        one.put("loot", loot);
        one.put("gems", d.gems);
        one.put("chests", d.chests);
    }
}
