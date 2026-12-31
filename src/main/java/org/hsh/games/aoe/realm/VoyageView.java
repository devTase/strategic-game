package org.hsh.games.aoe.realm;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** What the page gets about the people on ships. */
final class VoyageView {
    private VoyageView() {
    }

    /** For each own ship with people: number, kind, health, most health and hero of everybody. */
    static Map<String, Object> crews(Realm realm, Lord lord) {
        Map<String, Object> crews = new LinkedHashMap<>();
        for (Unit ship : realm.voyages.ships(lord.id)) crews.put(String.valueOf(ship.id), ship.crew.people.stream().map(VoyageView::person).toList());
        return crews;
    }

    private static List<Object> person(Unit u) {
        return List.of(u.id, u.kind, u.hp, u.maxHp(), u.hero == null ? "" : u.hero.champion.name());
    }

    /** The units of a squad on the map, and the ships that carry the others. Thus a click on the squad finds everybody. */
    static List<Integer> places(Realm realm, Lord lord, List<Unit> units, int squad) {
        Stream<Unit> ships = realm.voyages.ships(lord.id).stream().filter(s -> s.crew.people.stream().anyMatch(u -> u.squad == squad));
        return Stream.concat(units.stream(), ships).map(u -> u.id).toList();
    }
}
