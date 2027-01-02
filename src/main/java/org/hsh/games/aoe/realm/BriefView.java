package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

/** The town of the player in a few lines with names, for an agent that plays without the page. It tells only what the player can see. */
public final class BriefView {
    private BriefView() {
    }

    public static Map<String, Object> of(Realm realm) {
        Lord lord = realm.lords.get(Realm.PLAYER);
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("seconds", realm.ticks() / Realm.TICKS_PER_SECOND);
        view.put("season", realm.season);
        view.put("age", lord.age);
        view.put("level", realm.upgrades.town(lord));
        view.put("stock", stock(lord));
        view.put("gems", lord.gems);
        view.put("people", realm.people(lord.id));
        if (lord.quarters.total() > 0) view.put("inCastle", lord.quarters.counts);
        view.put("room", realm.room(lord.id));
        putUnits(view, realm, lord);
        view.put("buildings", sites(realm).filter(s -> !s.structure.isBarrier()).map(BriefView::site).toList());
        view.put("barriers", sites(realm).filter(s -> s.structure.isBarrier()).count());
        view.put("dangers", Surveyor.dangers(realm));
        view.put("goal", PlotView.goal(realm, lord));
        view.put("isFallen", lord.isFallen);
        return view;
    }

    private static void putUnits(Map<String, Object> view, Realm realm, Lord lord) {
        view.put("villagers", idsBy(BriefView::work, units(realm).filter(u -> u.kind == Kind.VILLAGER)));
        view.put("units", idsBy(u -> u.kind, units(realm).filter(BriefView::isTroop)));
        view.put("heroes", lord.heroes.stream().map(BriefView::hero).toList());
    }

    private static Map<String, Object> stock(Lord lord) {
        Map<String, Object> stock = new LinkedHashMap<>();
        for (Stuff stuff : Stuff.values()) stock.put(stuff.name(), (int) lord.stock[stuff.ordinal()]);
        return stock;
    }

    private static Stream<Unit> units(Realm realm) {
        return realm.census.units(Realm.PLAYER).stream();
    }

    private static Stream<Site> sites(Realm realm) {
        return realm.census.sites(Realm.PLAYER).stream();
    }

    /** Villagers and heroes have their own lists. The lurker and tame animals do not take the orders for units. */
    private static boolean isTroop(Unit unit) {
        return unit.kind != Kind.VILLAGER && unit.kind != Kind.LURKER && !unit.kind.isTame() && unit.hero == null;
    }

    private static Map<Object, List<Integer>> idsBy(Function<Unit, Object> name, Stream<Unit> units) {
        Map<Object, List<Integer>> groups = new LinkedHashMap<>();
        units.forEach(u -> groups.computeIfAbsent(name.apply(u), n -> new ArrayList<>()).add(u.id));
        return groups;
    }

    /** What a villager gathers, or the other thing that the villager does. A farm is food. */
    private static Object work(Unit villager) {
        if (villager.job == 0) return villager.task;
        return villager.jobGrowth == null ? Stuff.FOOD : villager.jobGrowth.stuff;
    }

    private static Map<String, Object> hero(Hero hero) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("hero", hero.champion);
        one.put("level", hero.level);
        one.put("place", hero.unit == 0 ? "HALL" : hero.unit == Hero.AWAY ? "AWAY" : "MAP");
        if (hero.unit > 0) one.put("unit", hero.unit);
        return one;
    }

    private static Map<String, Object> site(Site site) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", site.id);
        one.put("structure", site.structure);
        one.put("x", site.x);
        one.put("y", site.y);
        if (site.level > 0) one.put("level", site.level);
        if (!site.isReady) one.put("built", RealmView.round(site.work / site.structure.work));
        else if (site.hp() < site.most) one.put("health", RealmView.round(site.hp() / site.most));
        if (!site.queue.isEmpty()) one.put("queue", site.queue.stream().map(Site.Item::name).toList());
        // The town needs more houses first.
        if (site.isWaitingForRoom) one.put("isWaiting", true);
        return one;
    }

    /** The last real day that the town knows, or 0 for a new town. */
    public static long day(Realm realm) {
        return realm.lords.get(Realm.PLAYER).day;
    }

    /** The number of the last message for the player. */
    public static int lastNews(Realm realm) {
        var notices = realm.lords.get(Realm.PLAYER).notices;
        return notices.isEmpty() ? 0 : notices.getLast().number();
    }

    public static List<Map<String, Object>> newsAfter(Realm realm, int number) {
        return realm.lords.get(Realm.PLAYER).notices.stream().filter(n -> n.number() > number).map(n -> message(realm, n)).toList();
    }

    private static Map<String, Object> message(Realm realm, Notice notice) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("seconds", realm.ticks() / Realm.TICKS_PER_SECOND);
        one.put("tone", notice.tone());
        one.put("text", notice.text());
        if (notice.x() >= 0) one.put("place", List.of(RealmView.round(notice.x()), RealmView.round(notice.y())));
        return one;
    }
}
