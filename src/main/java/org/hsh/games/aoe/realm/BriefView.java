package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

/** The town of the player in a few lines with names, for an agent that plays without the page. It tells only what the player can see. */
public final class BriefView {
    private static final int DANGERS = 10;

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
        view.put("room", realm.room(lord.id));
        putPeople(view, realm, lord);
        view.put("buildings", realm.census.sites(lord.id).stream().filter(s -> !s.structure.isBarrier()).map(BriefView::site).toList());
        view.put("barriers", realm.census.sites(lord.id).stream().filter(s -> s.structure.isBarrier()).count());
        view.put("dangers", dangers(realm));
        view.put("goal", PlotView.goal(realm, lord));
        view.put("isFallen", lord.isFallen);
        return view;
    }

    private static void putPeople(Map<String, Object> view, Realm realm, Lord lord) {
        view.put("villagers", group(people(realm).filter(u -> u.kind == Kind.VILLAGER), BriefView::work));
        view.put("units", group(people(realm).filter(u -> u.kind != Kind.VILLAGER && u.kind != Kind.LURKER && !u.kind.isTame() && u.hero == null), u -> u.kind));
        view.put("heroes", lord.heroes.stream().map(BriefView::hero).toList());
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
        return realm.lords.get(Realm.PLAYER).notices.stream().filter(n -> n.number() > number).map(n -> news(realm, n)).toList();
    }

    private static Map<String, Object> news(Realm realm, Notice notice) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("seconds", realm.ticks() / Realm.TICKS_PER_SECOND);
        one.put("tone", notice.tone());
        one.put("text", notice.text());
        if (notice.x() >= 0) one.put("place", List.of(RealmView.round(notice.x()), RealmView.round(notice.y())));
        return one;
    }

    private static Map<String, Object> stock(Lord lord) {
        Map<String, Object> stock = new LinkedHashMap<>();
        for (Stuff stuff : Stuff.values()) stock.put(stuff.name(), (int) lord.stock[stuff.ordinal()]);
        return stock;
    }

    private static Stream<Unit> people(Realm realm) {
        return realm.census.units(Realm.PLAYER).stream();
    }

    private static Map<Object, List<Integer>> group(Stream<Unit> units, Function<Unit, Object> name) {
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

    /** The enemies that the player sees and that can hurt somebody, the nearest to the town first. */
    private static List<Map<String, Object>> dangers(Realm realm) {
        double[] home = Surveyor.home(realm);
        return realm.units.values().stream()
                .filter(u -> u.kind.attack > 0 && realm.isEnemy(Realm.PLAYER, u.owner) && realm.isVisible(Realm.PLAYER, u.x, u.y))
                .sorted(Comparator.comparingDouble(u -> Math.hypot(u.x - home[0], u.y - home[1]))).limit(DANGERS).map(BriefView::stranger).toList();
    }

    static Map<String, Object> stranger(Unit unit) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", unit.id);
        one.put("kind", unit.kind);
        one.put("owner", unit.owner);
        one.put("x", RealmView.round(unit.x));
        one.put("y", RealmView.round(unit.y));
        one.put("hp", unit.hp);
        return one;
    }
}
