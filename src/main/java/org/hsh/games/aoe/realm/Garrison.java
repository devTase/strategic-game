package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The soldiers who stand on a building: the guards of the watch towers, and the soldiers on walls of stone, gates and the castle. The last ones fight with their own weapons. */
final class Garrison {
    /** From up there, arrows fly so many tiles farther. */
    static final double HIGH = 2;
    /** Who has no bow hits only the enemies so near to the wall. */
    static final double FOOT = 1.6;
    /** A group takes the pieces of the wall in this distance from the one that the player chose. */
    static final int ALONG = 16;
    /** Ticks between two looks for an enemy. */
    private static final int LOOK = 5;
    /** The number for everybody on all walls and gates, instead of the number of a soldier. */
    static final int ALL_WALLS = -1;

    private final Realm realm;

    Garrison(Realm realm) {
        this.realm = realm;
    }

    /** So many soldiers have a place on this building now. Nobody can stand on a wall of wood. */
    static int room(Realm realm, Site site) {
        Structure structure = site.structure;
        if (structure.isBarrier() && (site.owner < 0 || Material.of(realm.lords.get(site.owner).age).compareTo(Material.STONE) < 0)) return 0;
        return structure.guards() + structure.posts();
    }

    /** What the page must know about a building. */
    static Map<String, Object> rules(Structure structure) {
        return Map.of("guards", structure.guards(), "posts", structure.posts());
    }

    /** Who stands up there sees farther than the building alone. */
    static int sight(Site site) {
        if (!site.isReady) return 2;
        return site.structure.posts() == 0 ? site.structure.sight : site.guards.stream().mapToInt(u -> u.kind.sight + 1).reduce(site.structure.sight, Math::max);
    }

    /** All soldiers of a town who fight with their own weapons from a building. */
    static List<Unit> all(Realm realm, int owner) {
        return realm.census.sites(owner).stream().filter(s -> s.owner == owner && s.structure.posts() > 0).flatMap(s -> s.guards.stream()).toList();
    }

    // --- Orders

    Reply enter(Site site, List<Unit> people) {
        String obstacle = obstacle(site);
        if (obstacle != null) return Reply.no(obstacle);
        List<Unit> group = people.stream().filter(u -> u.kind.canGuard()).toList();
        if (group.isEmpty()) return Reply.no("Only soldiers on foot can guard a tower.");
        int sent = share(site, group);
        return sent > 0 ? Reply.OK : Reply.no(full(site));
    }

    static String full(Site site) {
        return site.structure.guards() > 0 ? "This tower has all its guards." : "All places up there are taken.";
    }

    /** Why nobody can go up there, or null. */
    String obstacle(Site site) {
        if (site == null || site.structure.guards() + site.structure.posts() == 0) return "Nobody can guard this building.";
        if (!site.isReady) return "This building is not complete.";
        return room(realm, site) == 0 ? "Nobody can stand on a wall of wood." : null;
    }

    /** The places that a group finds from this building on. Who is on the way has a place already. */
    int free(Site chosen) {
        return taken(chosen, List.of()).entrySet().stream().mapToInt(e -> Math.max(0, room(realm, realm.sites.get(e.getKey())) - e.getValue())).sum();
    }

    /** How many soldiers each piece of the wall has, or only the building itself if it is no wall. The nearest piece is the first. */
    private Map<Integer, Integer> taken(Site chosen, List<Unit> group) {
        Map<Integer, Integer> taken = new LinkedHashMap<>();
        for (Site site : chosen.structure.isBarrier() ? along(chosen) : List.of(chosen)) taken.put(site.id, site.guards.size());
        for (Unit unit : realm.census.units(chosen.owner)) if (unit.task == Task.ENTER && !group.contains(unit)) taken.computeIfPresent(unit.target, (id, n) -> n + 1);
        return taken;
    }

    /** First each piece of the wall gets one soldier, and then the next one. The nearest soldiers go first. */
    private int share(Site chosen, List<Unit> group) {
        Map<Integer, Integer> taken = taken(chosen, group);
        List<Site> sites = taken.keySet().stream().map(realm.sites::get).toList();
        List<Unit> left = new ArrayList<>(group);
        for (int round = 1; round <= chosen.structure.guards() + Structure.CASTLE.posts() && !left.isEmpty(); round++) {
            for (Site site : sites) {
                if (left.isEmpty() || taken.get(site.id) >= Math.min(round, room(realm, site))) continue;
                Unit unit = left.stream().min(Comparator.comparingDouble(u -> gap(u, site))).orElseThrow();
                left.remove(unit);
                taken.merge(site.id, 1, Integer::sum);
                unit.rest();
                unit.task = Task.ENTER;
                unit.target = site.id;
            }
        }
        return group.size() - left.size();
    }

    private List<Site> along(Site chosen) {
        return realm.census.sites(chosen.owner).stream().filter(s -> s.owner == chosen.owner && s.isReady && s.structure.isBarrier() && gap(chosen, s) <= ALONG)
                .sorted(Comparator.comparingDouble((Site s) -> gap(chosen, s)).thenComparingInt(s -> s.id)).toList();
    }

    private static double gap(Unit unit, Site site) {
        return Math.hypot(unit.x - site.centreX(), unit.y - site.centreY());
    }

    private static double gap(Site one, Site two) {
        return Math.hypot(one.centreX() - two.centreX(), one.centreY() - two.centreY());
    }

    /** @param number of one soldier, 0 for everybody on this building, or {@link #ALL_WALLS} */
    Reply leave(Site site, int number) {
        if (site != null && number == ALL_WALLS) return leaveWalls(site.owner);
        List<Unit> group = site == null ? List.of() : site.guards.stream().filter(u -> number == 0 || u.id == number).toList();
        if (group.isEmpty()) return Reply.no(site != null && site.structure.posts() > 0 ? "Nobody is up there." : "Nobody is on this tower.");
        dismiss(site, group);
        return Reply.OK;
    }

    /** They come down, and who came from the castle goes back into it. */
    private void dismiss(Site site, List<Unit> group) {
        leave(site, group);
        new Keep(realm, realm.lords.get(site.owner)).dismiss(group);
    }

    private Reply leaveWalls(int owner) {
        List<Site> walls = realm.census.sites(owner).stream().filter(s -> s.owner == owner && s.structure.isBarrier() && !s.guards.isEmpty()).toList();
        if (walls.isEmpty()) return Reply.no("Nobody is up there.");
        for (Site wall : walls) dismiss(wall, List.copyOf(wall.guards));
        return Reply.OK;
    }

    // --- The way up and down

    /** Who is beside the building goes up. */
    void climb(Unit unit, Site site) {
        unit.rest();
        if (unit.squad != 0) realm.lords.get(unit.owner).squad(unit.squad).want(unit.kind, -1);
        unit.squad = 0;
        realm.units.remove(unit.id);
        realm.census.remove(unit);
        if (site.structure.posts() > 0) {
            unit.x = site.centreX();
            unit.y = site.centreY();
        }
        site.guards.add(unit);
    }

    /** These soldiers come down. From a wall they go to the side of their town. */
    void leave(Site site, List<Unit> group) {
        site.guards.removeAll(group);
        Site heart = site.structure.isBarrier() ? realm.centre(site.owner) : null;
        int tile = heart == null ? realm.doorTo(site, site.centreX(), (double) site.y + site.structure.size + 1) : realm.doorTo(site, heart.centreX(), heart.centreY());
        int column = tile % realm.size;
        int row = Math.floorDiv(tile, realm.size);
        double x = column + .5;
        double y = row + .5;
        for (Unit unit : group) {
            unit.x = x;
            unit.y = y;
            realm.enlist(unit);
        }
        realm.send(group, x, heart == null ? y + 1 : y);
    }

    // --- The fight

    /** One tick of a building that is complete. */
    void advance(Site site) {
        if (site.canShoot()) realm.battle().guard(site);
        if (site.guards.isEmpty() || site.structure.posts() == 0) return;
        double most = 0;
        for (Unit unit : site.guards) {
            if (unit.wait > 0) unit.wait--;
            else most = Math.max(most, reach(unit));
        }
        if (most == 0) return;
        double half = site.structure.size / 2.0;
        Unit enemy = realm.battle().nearestEnemy(site.owner, site.centreX(), site.centreY(), most + half, u -> !Foes.areApart(site.owner, null, u));
        if (enemy == null) {
            for (Unit unit : site.guards) unit.wait = Math.max(unit.wait, LOOK);
            return;
        }
        double far = Math.hypot(enemy.x - site.centreX(), enemy.y - site.centreY()) - half;
        for (Unit unit : List.copyOf(site.guards)) if (unit.wait == 0 && enemy.hp > 0 && far <= reach(unit)) strike(site, unit, enemy);
    }

    static double reach(Unit unit) {
        return unit.reach() >= 3 ? unit.reach() + HIGH : FOOT;
    }

    private void strike(Site site, Unit unit, Unit enemy) {
        unit.wait = unit.kind.pause;
        if (unit.reach() >= 3) realm.shots.add(new Realm.Shot(realm.ticks(), unit.x, unit.y, enemy.x, enemy.y, unit.kind));
        realm.battle().hit(enemy, realm.might.damage(unit, enemy), null, site.owner, site.id);
    }
}
