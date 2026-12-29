package org.hsh.games.aoe.web;

import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.Intel;
import org.hsh.games.aoe.engine.LogEntry;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.ResourceType;
import org.hsh.games.aoe.engine.Rules;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The data of the city page. It comes from a {@link PlayerView}, so the page shows only what that player can see. */
final class CityView {
    private static final int NEWS = 5;

    private CityView() {
    }

    static Map<String, Object> of(PlayerView view) {
        Faction me = view.me();
        Map<String, Object> page = new LinkedHashMap<>();
        page.put("tick", view.tick());
        page.put("me", object("id", me.id(), "name", me.name(), "phase", me.phase().level(), "phaseName", me.phase().label,
                "defence", view.defence(), "shield", Math.max(0, me.shieldUntil() - view.tick())));
        page.put("resources", resources(view));
        page.put("players", view.ranking().stream().map(p -> object("id", p.id(), "name", p.name(), "phase", p.phase().level(),
                "score", p.score(), "online", p.online(), "away", p.awayTicks(), "stars", p.stars(), "districts", p.districts(), "ally", p.ally(), "cell", p.cell(), "style", p.origin().label + ", " + p.origin().effect,
                "truce", p.truceTicks(), "shield", p.shieldTicks(), "weak", p.weakTicks(), "bounty", p.bounty(),
                "defence", p.id() == me.id() ? view.defence() : view.expectedDefence(p), "report", report(view, p.id()))).toList());
        page.put("districts", view.places().stream().map(p -> object("id", p.district().id(), "name", p.district().name(),
                "owner", p.district().owner(), "resource", p.district().resource().code,
                "perMinute", Math.round(60 * p.district().perTick()), "defence", p.defence(), "walls", p.district().fort(),
                "peace", p.peace(), "mine", p.mine(),
                "wallCost", p.mine() && p.district().fort() < Rules.MAX_FORT ? BaseView.cost(me, Rules.fortCost(me, p.district())) : null)).toList());
        page.put("armies", armies(view));
        page.put("news", view.news().stream().filter(n -> n.kind() != LogEntry.Kind.INFO).limit(NEWS)
                .map(n -> object("tick", n.tick(), "kind", n.kind(), "text", n.text())).toList());
        page.put("event", view.event() == null ? null : object("name", view.event().label, "effect", view.event().effect,
                "ticks", view.eventTicksLeft()));
        page.put("dominator", view.dominator());
        page.put("dominationTicks", view.dominationTicksLeft());
        page.put("peaceTicks", Math.max(0, view.mode().peace - view.tick()));
        page.put("endTick", view.endTick());
        page.put("winner", view.victory() == null ? null : view.nameOf(view.victory().winner()) + " " + view.victory().kind().label);
        return page;
    }

    /** What the last spy saw, or null. */
    private static Map<String, Object> report(PlayerView view, int id) {
        Intel intel = id == view.me().id() ? null : view.intelOn(id);
        if (intel == null) return null;
        List<Object> units = new ArrayList<>();
        intel.unitsHome().forEach((unit, count) -> units.add(object("name", unit.label, "count", count)));
        return object("age", view.tick() - intel.tick(), "units", units,
                "stock", intel.stock().entrySet().stream().filter(e -> e.getValue() > 0)
                        .map(e -> object("code", e.getKey().code, "amount", e.getValue())).toList());
    }

    private static List<Object> resources(PlayerView view) {
        List<Object> all = new ArrayList<>();
        int cap = Rules.storageCap(view.me());
        for (ResourceType type : ResourceType.values()) {
            all.add(object("code", type.code, "name", type.label, "amount", view.me().amount(type), "cap", cap,
                    "perMinute", Math.round(60 * (view.netPerTick(type) + view.gatherPerTick(type))),
                    "unlockPhase", type.unlockPhase > view.me().phase().level() ? type.unlockPhase : 0));
        }
        return all;
    }

    /** My armies, and the armies that come for me. The view does not show the other ones. */
    private static List<Object> armies(PlayerView view) {
        List<Object> all = new ArrayList<>();
        for (var raid : view.myRaids()) {
            all.add(object("from", view.me().id(), "player", raid.targetFaction(), "district", raid.targetDistrict(),
                    "boss", raid.isAgainstBoss(), "ticks", raid.remaining(), "progress", raid.progress(), "returning", raid.isReturning()));
        }
        for (var threat : view.threats()) {
            int from = view.rivals().stream().filter(r -> r.name().equals(threat.attacker())).mapToInt(PlayerView.Rival::id).findFirst().orElse(-1);
            int district = threat.againstBase() ? -1 : view.places().stream().filter(p -> p.district().name().equals(threat.place()))
                    .mapToInt(p -> p.district().id()).findFirst().orElse(-1);
            all.add(object("from", from, "attacker", threat.attacker(), "player", threat.againstBase() ? view.me().id() : -1,
                    "district", district, "ticks", threat.ticks(), "power", threat.power(), "progress", null, "returning", false));
        }
        return all;
    }

    static Map<String, Object> object(Object... namesAndValues) {
        Map<String, Object> object = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) object.put((String) namesAndValues[i], namesAndValues[i + 1]);
        return object;
    }
}
