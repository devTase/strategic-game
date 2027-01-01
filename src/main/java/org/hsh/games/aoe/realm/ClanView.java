package org.hsh.games.aoe.realm;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the page shows about the clan of the player. */
public final class ClanView {
    private ClanView() {
    }

    /** Puts the data of the clan into the state of the page. */
    public static Map<String, Object> add(Map<String, Object> state, Realm realm) {
        Lord lord = realm.lords.getFirst();
        Fellowship fellowship = lord.fellowship;
        Clans clans = new Clans(realm, lord);
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("hold", clans.obstacle());
        one.put("clan", fellowship.clan == null ? null : clan(realm, fellowship));
        one.put("offers", fellowship.clan != null ? List.of() : fellowship.others.stream().map(c -> offer(realm, c)).toList());
        one.put("chase", fellowship.chase == null ? null : chase(fellowship.chase));
        one.put("left", fellowship.left.entrySet().stream().map(e -> List.of(e.getKey(), e.getValue())).toList());
        one.put("askIn", Math.max(0, fellowship.askAt - realm.ticks()));
        one.put("plea", fellowship.plea == null ? null : Map.of("town", fellowship.plea.town(), "stuff", fellowship.plea.stuff().ordinal(), "left", fellowship.plea.until() - realm.ticks()));
        one.put("falls", fellowship.falls.stream().map(ClanView::fall).toList());
        one.put("fight", fellowship.ordeal == null ? null : fight(realm, fellowship));
        state.put("clan", one);
        return state;
    }

    private static List<Object> banner(Banner b) {
        return List.of(b.weave(), b.emblem(), b.cloth(), b.ink());
    }

    /** The player can read about towns that he never met, so the names are here. */
    private static List<Object> towns(Realm realm, Clan clan) {
        return clan.towns.stream().map(realm.lords::get).map(l -> (Object) List.of(l.id, l.name(), l.age.ordinal(), realm.upgrades.town(l))).toList();
    }

    private static Map<String, Object> offer(Realm realm, Clan c) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", c.number);
        one.put("name", c.name);
        one.put("banner", banner(c.banner));
        one.put("level", c.level());
        one.put("towns", towns(realm, c));
        return one;
    }

    private static Map<String, Object> clan(Realm realm, Fellowship fellowship) {
        Clan c = fellowship.clan;
        Map<String, Object> one = offer(realm, c);
        one.put("points", c.points);
        one.put("from", Clan.points(c.level()));
        one.put("next", c.level() == Clan.LEVELS ? 0 : Clan.points(c.level() + 1));
        one.put("waits", c.waiting());
        return one;
    }

    private static Map<String, Object> chase(Chase c) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("boss", c.boss);
        one.put("health", c.health);
        one.put("most", c.most);
        one.put("days", c.days);
        one.put("gold", c.gold);
        one.put("gems", c.gems);
        one.put("done", c.done.entrySet().stream().map(e -> List.of(e.getKey(), e.getValue())).toList());
        return one;
    }

    private static Map<String, Object> fall(Fellowship.Fall f) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", f.number());
        one.put("boss", f.boss());
        one.put("isWon", f.isWon());
        one.put("percent", f.percent());
        one.put("gold", f.gold());
        one.put("gems", f.gems());
        one.put("chest", f.chest());
        one.put("shares", f.shares());
        return one;
    }

    private static Map<String, Object> fight(Realm realm, Fellowship fellowship) {
        Ordeal o = fellowship.ordeal;
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", o.number);
        one.put("boss", o.boss);
        one.put("damage", (int) Math.round(o.damage));
        one.put("health", fellowship.chase == null ? 0 : fellowship.chase.health);
        one.put("most", fellowship.chase == null ? 0 : fellowship.chase.most);
        one.put("fury", (int) o.fury);
        one.put("blocks", o.blocks);
        one.put("blows", o.blows);
        one.put("isOver", o.isOver);
        one.put("dealt", o.dealt);
        one.put("isStanding", o.isStanding());
        one.put("people", o.people.stream().map(u -> List.of(u.id, u.kind, u.hp, u.maxHp(), u.hero == null ? "" : u.hero.champion.name(), u.reach())).toList());
        one.put("hits", o.hits.stream().map(h -> List.of(h.tick(), h.from(), h.to(), h.amount(), h.isGreat() ? 1 : 0, h.isBlocked() ? 1 : 0)).toList());
        addTimes(one, o, realm.ticks());
        return one;
    }

    /** How long each thing in the fight still goes on. */
    private static void addTimes(Map<String, Object> one, Ordeal o, int tick) {
        boolean isLifted = o.landAt != 0;
        one.put("start", Math.max(0, o.startsAt - tick));
        one.put("left", Math.max(0, o.endsAt - tick));
        one.put("guard", Math.max(0, o.guardUntil - tick));
        one.put("tired", Math.max(0, o.guardReadyAt - tick));
        one.put("dazed", Math.max(0, o.dazedUntil - tick));
        one.put("open", Math.max(0, o.openUntil - tick));
        // The page gets the time only when the blow is certain, so nobody knows the end of a long one before.
        one.put("lift", isLifted ? Math.clamp((long) o.landAt - tick, 1, o.boss.lift) : 0);
        one.put("isSure", isLifted && o.landAt - tick <= Ordeals.SIGN);
        one.put("hitsLeft", isLifted ? o.hitsLeft : 0);
    }

    /** What never changes. */
    public static Map<String, Object> rules() {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("bosses", bosses());
        one.put("weaves", List.of(Weave.values()));
        one.put("emblems", List.of(Emblem.values()));
        one.put("most", Clans.MOST);
        one.put("level", Clans.LEVEL);
        one.put("trust", Clans.TRUST);
        one.put("attacks", Chases.ATTACKS);
        one.put("others", Chases.OTHERS);
        one.put("parts", Map.of("chest", Math.round(100 * Chases.CHEST_PART), "royal", Math.round(100 * Chases.ROYAL_PART)));
        one.put("gift", Alms.GIFT);
        one.put("rich", Alms.RICH);
        one.put("heroes", Ordeals.HEROES);
        one.put("levels", Clan.LEVELS);
        one.put("royal", Clans.ROYAL);
        one.put("gems", Clans.GEMS);
        one.put("longest", Heraldry.LONGEST);
        return one;
    }

    private static Map<String, Object> bosses() {
        Map<String, Object> bosses = new LinkedHashMap<>();
        for (Behemoth b : Behemoth.values()) bosses.put(b.name(), Map.of("label", b.label, "title", b.title, "blow", b.blow, "effect", b.effect, "lift", b.lift, "hits", b.hits, "beat", b.beat));
        return bosses;
    }
}
