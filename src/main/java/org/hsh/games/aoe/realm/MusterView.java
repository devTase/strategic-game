package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the page gets for the window of the squads. */
final class MusterView {
    private MusterView() {
    }

    static Map<String, Object> of(Realm realm, Lord lord) {
        Muster muster = new Muster(realm, lord);
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("largest", Muster.LARGEST);
        view.put("most", Muster.MOST);
        view.put("castle", new Keep(realm, lord).view());
        view.put("kinds", kinds(muster, lord));
        view.put("squads", lord.squads.stream().map(s -> squad(realm, muster, lord, s)).toList());
        return view;
    }

    /** Each kind that the town can train, has free or wants: its number of free soldiers, 1 if the town can train it, and its number in the castle. */
    private static Map<String, Object> kinds(Muster muster, Lord lord) {
        List<Unit> free = muster.free();
        Map<String, Object> kinds = new LinkedHashMap<>();
        for (Kind kind : Kind.values()) {
            int count = (int) free.stream().filter(u -> u.kind == kind).count();
            boolean isWanted = lord.squads.stream().anyMatch(s -> s.wish.containsKey(kind));
            if (count > 0 || lord.quarters.count(kind) > 0 || isWanted || muster.canTrain(kind)) kinds.put(kind.name(), List.of(count, muster.canTrain(kind) ? 1 : 0, lord.quarters.count(kind)));
        }
        return kinds;
    }

    private static Map<String, Object> squad(Realm realm, Muster muster, Lord lord, Squad squad) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("busy", muster.away(squad));
        one.put("heroes", lord.heroes.stream().filter(h -> muster.squadOf(h) == squad.number).map(h -> h.champion).toList());
        one.put("lines", lines(realm, lord, squad));
        return one;
    }

    /** Who belongs to the squad now: on the map, on a mission or in a dungeon. */
    private static List<Unit> people(Realm realm, Lord lord, Squad squad) {
        if (squad.journey != null) return squad.journey.people();
        List<Unit> below = lord.delve == null ? List.of() : lord.delve.people.stream().filter(u -> u.squad == squad.number).toList();
        return below.isEmpty() ? realm.quests.units(lord, squad.number) : below;
    }

    /** For each kind of the squad: how many it wants, has, gets from training and misses. */
    private static Map<String, Object> lines(Realm realm, Lord lord, Squad squad) {
        List<Unit> here = people(realm, lord, squad);
        Map<Kind, Integer> missing = realm.missing(lord, squad);
        Map<String, Object> lines = new LinkedHashMap<>();
        for (Kind kind : Kind.values()) {
            int has = (int) here.stream().filter(u -> u.kind == kind && u.hero == null).count();
            int training = (int) realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id).flatMap(s -> s.queue.stream()).filter(i -> i.squad() == squad.number && i.kind() == kind).count();
            int wish = squad.wish.getOrDefault(kind, 0);
            if (wish > 0 || has > 0 || training > 0) lines.put(kind.name(), Arrays.asList(wish, has, training, missing.getOrDefault(kind, 0)));
        }
        return lines;
    }
}
