package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The castle as the home of the soldiers, only for the player. While it stands, new soldiers go into it and not to the
 * map. They need no house there. The player calls them out, and not too many of them are on the map at one time.
 */
record Keep(Realm realm, Lord lord) {
    /** So many soldiers from the castle can be on the map at one time. They need no house there either. */
    static final int MOST_OUT = 100;
    /** So many soldiers can train together. */
    static final List<Integer> GROUPS = List.of(1, 10, 100, 1000);
    /** A large group counts as so many for the tasks of the day. */
    private static final int WORK = 10;

    Site castle() {
        if (lord.id != Realm.PLAYER) return null;
        return realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == Structure.CASTLE).findFirst().orElse(null);
    }

    /** More soldiers from the castle can still go to the map. */
    int left() {
        return Math.max(0, MOST_OUT - out());
    }

    int out() {
        return (int) realm.census.units(lord.id).stream().filter(u -> u.owner == lord.id && u.isCalled).count();
    }

    static boolean livesHere(Kind kind) {
        return kind.home != null && kind.canJoin();
    }

    // --- Training

    /** True if these soldiers go into the castle. A squad and the flag of a building call them to the map. */
    boolean takes(Site site, Site.Item item) {
        if (item.kind() == null || !livesHere(item.kind())) return false;
        return item.size() > 1 || item.squad() == 0 && site.rallyX < 0 && castle() != null;
    }

    void receive(Site.Item item) {
        lord.quarters.add(item.kind(), item.size(), 0);
        lord.did(Duty.SOLDIERS, Math.min(WORK, item.size()));
        if (item.size() > 1) lord.tell(Notice.Tone.GOOD, "The castle has " + item.size() + " more soldiers.", -1, -1);
    }

    // --- Orders

    Reply execute(CastleOrder order) {
        return switch (order) {
            case CastleOrder.Drill o -> drill(o);
            case CastleOrder.CallOut o -> callOut(o.squad());
            case CastleOrder.GoIn o -> goIn(o.units());
            case CastleOrder.ManWalls o -> man(realm.sites.get(o.site()), o.count());
        };
    }

    private Reply drill(CastleOrder.Drill o) {
        Kind kind = o.kind();
        Site site = realm.sites.get(o.site());
        if (site == null || site.owner != lord.id || !site.isReady || kind.home != site.structure) return Reply.no("This building does not train that unit.");
        if (!GROUPS.contains(o.count()) || !livesHere(kind)) return Reply.no("Only soldiers can train in groups of 10 or more.");
        if (castle() == null) return Reply.no("You need a castle for so many soldiers.");
        if (kind.age.compareTo(lord.age) > 0) return Reply.no("You need the " + kind.age.label + ".");
        return Orders.enqueue(lord, site, Site.Item.group(kind, o.count()));
    }

    /** Everybody who is missing in this squad and lives in the castle. */
    private Reply callOut(int number) {
        Squad squad = lord.squad(number);
        if (squad == null) return Reply.no("There is no such squad.");
        String away = new Muster(realm, lord).away(squad);
        if (away != null) return Reply.no(away);
        int called = 0;
        for (Map.Entry<Kind, Integer> missing : realm.missing(lord, squad).entrySet()) called += call(missing.getKey(), missing.getValue(), number);
        if (called > 0) return Reply.OK;
        return Reply.no(left() == 0 ? "So many soldiers are out already." : "The castle has nobody for this squad.");
    }

    /** They come out of the castle and go to their squad. Returns how many came. */
    int call(Kind kind, int count, int squad) {
        List<Unit> group = bring(kind, Math.min(count, left()));
        if (group.isEmpty()) return 0;
        Unit friend = realm.quests.units(lord, squad).stream().findFirst().orElse(null);
        for (Unit unit : group) unit.squad = squad;
        if (friend != null) realm.send(group, friend.x, friend.y);
        return group.size();
    }

    private List<Unit> bring(Kind kind, int count) {
        Site home = castle() == null ? realm.centre(lord.id) : castle();
        int many = Math.min(count, lord.quarters.count(kind));
        if (many <= 0 || home == null) return List.of();
        double health = lord.quarters.take(kind, many);
        List<Unit> group = Levy.stand(realm, home, kind, many);
        for (Unit unit : group) {
            unit.isCalled = true;
            unit.hp = Math.max(1, (int) Math.round(unit.maxHp() * health));
        }
        return group;
    }

    /** They walk to the castle and live there. Their squad remembers them, so the player can call them again. */
    private Reply goIn(List<Integer> units) {
        List<Unit> group = units.stream().distinct().map(realm.units::get).filter(u -> u != null && u.owner == lord.id && u.hero == null && livesHere(u.kind)).toList();
        if (group.isEmpty()) return Reply.no("Only soldiers can go into the castle.");
        Site castle = castle();
        if (castle == null) return Reply.no("You have no castle.");
        for (Unit unit : group) retire(unit, castle);
        return Reply.OK;
    }

    private static void retire(Unit unit, Site castle) {
        unit.rest();
        unit.task = Task.RETIRE;
        unit.target = castle.id;
    }

    // --- Walls

    /** Soldiers from the castle go to the walls, archers first. */
    private Reply man(Site site, int count) {
        Garrison garrison = new Garrison(realm);
        Site own = site != null && site.owner == lord.id ? site : null;
        String obstacle = garrison.obstacle(own);
        if (obstacle != null) return Reply.no(obstacle);
        int places = Math.min(count, garrison.free(own));
        if (places <= 0) return Reply.no(Garrison.full(own));
        List<Unit> group = new ArrayList<>();
        for (Kind kind : guards()) group.addAll(bring(kind, places - group.size()));
        return group.isEmpty() ? Reply.no("The castle has no soldier on foot.") : garrison.enter(own, group);
    }

    private List<Kind> guards() {
        Comparator<Kind> best = Comparator.<Kind, Boolean>comparing(k -> k.reach < 3).thenComparing(k -> -k.price.sum()).thenComparing(k -> k);
        return lord.quarters.counts.keySet().stream().filter(Kind::canGuard).sorted(best).toList();
    }

    /** Who came from the castle goes back when the player calls these soldiers down from a wall. */
    void dismiss(List<Unit> group) {
        Site castle = castle();
        if (castle != null) group.stream().filter(u -> u.isCalled).forEach(u -> retire(u, castle));
    }

    /** One tick of the way into the castle. */
    void walk(Unit unit) {
        Site castle = realm.sites.get(unit.target);
        if (castle == null || !castle.isReady) {
            unit.rest();
            return;
        }
        if (Realm.gap(unit, castle.x, castle.y, castle.structure.size) > 1) {
            if (unit.way == null && !realm.route(unit, castle.x, castle.y, castle.structure.size, 1)) unit.rest();
            else realm.walk(unit);
            return;
        }
        lord.quarters.add(unit.kind, 1, 1 - (double) unit.hp / unit.maxHp());
        realm.units.remove(unit.id);
        realm.census.remove(unit);
    }

    // --- The page

    Map<String, Object> view() {
        Map<String, Object> view = new HashMap<>();
        view.put("isOpen", castle() != null);
        view.put("counts", lord.quarters.counts);
        view.put("total", lord.quarters.total());
        view.put("out", out());
        view.put("most", MOST_OUT);
        return view;
    }

    /** What a building trains now, for the page. */
    static Map<String, Object> queue(Site site) {
        Map<String, Object> view = new HashMap<>();
        view.put("queue", site.queue.stream().map(Site.Item::name).toList());
        view.put("groups", site.queue.stream().map(Site.Item::size).toList());
        return view;
    }
}
