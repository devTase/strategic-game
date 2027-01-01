package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;

/** What the page shows about the unknown sea. It has nothing of what the player does not know yet. */
public final class SeaView {
    private final Realm realm;
    private final Lord lord;
    private final Atlas atlas;
    private final Expeditions expeditions;
    private final Harbour harbour;

    private SeaView(Realm realm) {
        this.realm = realm;
        lord = realm.lords.getFirst();
        atlas = lord.atlas;
        expeditions = new Expeditions(realm, lord);
        harbour = new Harbour(realm, lord);
    }

    /** Puts the data of the sea into the state of the page. The chart is there only if it changed after this revision. */
    public static Map<String, Object> add(Map<String, Object> state, Realm realm, long since) {
        if (!realm.lords.getFirst().isFallen) state.put("sea", new SeaView(realm).state(since));
        return state;
    }

    private Map<String, Object> state(long since) {
        Map<String, Object> one = new LinkedHashMap<>();
        Expedition ship = atlas.expedition;
        boolean isWaiting = ship != null && ship.phase == Expedition.Phase.WAITING;
        if (since == 0 || atlas.revision > since) one.put("marks", atlas.marks.stream().filter(m -> m.isSeen || m.isFound).map(this::mark).toList());
        one.put("seas", atlas.seas);
        one.put("ship", ship == null ? null : ship(ship));
        one.put("ways", ship == null || isWaiting ? ways() : List.of());
        if (ship == null) addHarbour(one);
        if (isWaiting) addPoint(one, ship, atlas.mark(ship.mark));
        one.put("fight", ship == null || ship.fight == null ? null : fight(ship.fight));
        one.put("tribes", atlas.tribes.entrySet().stream().map(e -> tribe(e.getKey(), e.getValue())).toList());
        one.put("colonies", atlas.colonies.stream().map(this::colony).toList());
        one.put("most", new Colonies(realm, lord).most());
        one.put("reports", atlas.reports.stream().map(SeaView::report).toList());
        return one;
    }

    private static List<Object> yields(List<Yield> all) {
        return all.stream().map(y -> (Object) List.of(y.type(), y.amount())).toList();
    }

    private static Map<String, Object> report(Report r) {
        return Map.of("number", r.number(), "type", r.type(), "title", r.title(), "text", r.text(), "subject", r.subject(), "yields", yields(r.yields()));
    }

    // --- The chart

    private Map<String, Object> mark(Mark m) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", m.id);
        one.put("sea", m.sea);
        one.put("row", m.row);
        one.put("column", m.column);
        one.put("sign", m.sign);
        one.put("isFound", m.isFound);
        one.put("isDone", m.isDone);
        one.put("lines", m.isOpen() ? m.lines : List.of());
        if (!m.isFound && !m.isTold) return one;
        one.put("label", label(m));
        one.put("monster", m.monster);
        if (m.land != null) one.put("land", land(m.land, m.isFound));
        return one;
    }

    private static String label(Mark m) {
        return switch (m.sign) {
            case EVENT -> m.incident.label;
            case FIND -> m.flotsam.label;
            case ISLAND -> m.land.name;
            case MONSTER -> m.monster.label;
            case CALM -> "Calm water";
        };
    }

    /** The names of the places are there only after the ship was at the island. */
    private static Map<String, Object> land(Land land, boolean isFound) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("kind", land.kind);
        one.put("name", land.name);
        one.put("tribe", isFound ? land.tribe : null);
        one.put("count", land.count());
        one.put("places", isFound ? IntStream.range(0, Land.PLACES).mapToObj(i -> place(land, i)).toList() : List.of());
        return one;
    }

    /** The name, the text, if it is explored, and if it had the treasure. */
    private static List<Object> place(Land land, int number) {
        Nook nook = land.nooks.get(number);
        boolean isExplored = land.explored[number];
        return List.of(nook.label, isExplored ? nook.text : "", isExplored, isExplored && number == land.treasure);
    }

    /** The real ticks to each point that the ship can reach now, as pairs. */
    private List<Object> ways() {
        int from = atlas.expedition == null ? 0 : atlas.expedition.mark;
        return new Charts(atlas).ways(from).entrySet().stream().map(e -> (Object) List.of(e.getKey(), expeditions.ticks(e.getValue()))).toList();
    }

    // --- The harbour

    private void addHarbour(Map<String, Object> state) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("hold", harbour.obstacle());
        one.put("rentHold", harbour.obstacleToRent());
        Unit galleon = harbour.galleon();
        one.put("galleon", galleon == null ? 0 : Math.round(100.0 * galleon.hp / galleon.maxHp()));
        one.put("squads", lord.squads.stream().map(this::squad).toList());
        one.put("isFree", atlas.isFriend(Tribe.SNAILHERDS));
        state.put("harbour", one);
    }

    private Map<String, Object> squad(Squad squad) {
        Map<String, Object> one = new LinkedHashMap<>();
        List<Unit> people = realm.quests.units(lord, squad.number);
        Unit leader = Quests.leader(people);
        one.put("number", squad.number);
        one.put("hold", harbour.obstacle(squad));
        one.put("count", people.size());
        one.put("leader", leader == null ? null : leader.hero.champion);
        one.put("strength", Broadsides.strength(realm, people));
        return one;
    }

    // --- The ship

    private Map<String, Object> ship(Expedition ship) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", ship.number);
        one.put("people", List.of(ship.squad, ship.people.size()));
        one.put("heroes", ship.people.stream().filter(u -> u.hero != null).map(u -> u.hero.champion).toList());
        one.put("phase", ship.phase);
        one.put("mark", ship.mark);
        one.put("target", ship.target);
        one.put("place", ship.nook);
        one.put("left", ship.left);
        one.put("length", ship.length);
        one.put("hull", Math.round(100 * ship.hull));
        one.put("barrels", ship.barrels);
        one.put("goods", RealmView.price(ship.price()));
        one.put("prizes", List.of(ship.gems, ship.chests, ship.royals));
        one.put("home", expeditions.ticks(Charts.home(atlas.mark(ship.mark))));
        return one;
    }

    /** What the player can do at the point where the ship waits. */
    private void addPoint(Map<String, Object> state, Expedition ship, Mark mark) {
        if (mark.sign == Mark.Sign.EVENT && !mark.isDone) state.put("event", event(mark.incident));
        if (mark.isBlocked()) state.put("monster", Map.of("need", Leviathan.need(lord.age, mark.sea), "strength", Broadsides.strength(realm, ship.people)));
        if (mark.land == null || mark.land.tribe != null) return;
        Colonies colonies = new Colonies(realm, lord);
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("hold", colonies.obstacle());
        one.put("price", RealmView.price(colonies.price()));
        state.put("settle", one);
    }

    private Map<String, Object> event(Incident incident) {
        return Map.of("id", incident, "label", incident.label, "text", incident.text, "ways", incident.ways.stream().map(this::way).toList());
    }

    private Map<String, Object> way(Incident.Way way) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("label", way.label());
        one.put("cost", way.cost() == null ? List.of() : yields(List.of(way.cost().scaled(lord))));
        one.put("hold", expeditions.obstacle(way));
        return one;
    }

    private Map<String, Object> fight(Skirmish f) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", f.number);
        one.put("monster", f.monster);
        one.put("health", (int) Math.ceil(1000 * f.health));
        one.put("left", Math.clamp((long) Broadsides.START + Broadsides.LENGTH - f.tick, 0, Broadsides.LENGTH));
        one.put("start", Math.max(0, Broadsides.START - f.tick));
        one.put("sign", f.beat < 0 ? null : sign(f));
        one.put("open", Math.max(0, f.openUntil - f.tick));
        one.put("reload", Math.max(0, f.firesAt - f.tick));
        one.put("rest", Math.max(0, f.movesAt - f.tick));
        one.put("attacks", f.attacks);
        one.put("stopped", f.stopped);
        one.put("end", f.end);
        one.put("blows", f.blows.stream().map(b -> List.of(b.tick(), b.type(), b.amount())).toList());
        return one;
    }

    /** The part of the attack that goes on. Without an answer the crew must not shoot. */
    private static Map<String, Object> sign(Skirmish f) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("beat", f.beat);
        one.put("left", f.beatEnds - f.tick);
        one.put("length", f.beatEnds - f.beatFrom);
        one.put("answer", f.now().answer());
        return one;
    }

    // --- Peoples and colonies

    private Map<String, Object> tribe(Tribe tribe, Kinship kinship) {
        Barters barters = new Barters(realm, lord);
        Standing now = kinship.standing();
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", tribe);
        one.put("trust", kinship.trust);
        one.put("standing", now.label);
        one.put("next", now == Standing.FAMILY ? 0 : Standing.values()[now.ordinal() + 1].trust);
        one.put("asks", RealmView.price(barters.asks(tribe)));
        one.put("pays", RealmView.price(barters.pays(tribe)));
        one.put("left", kinship.left);
        one.put("hold", barters.obstacle(tribe));
        one.put("isThere", barters.isThere(tribe));
        one.put("trades", kinship.trades);
        one.put("isFriend", atlas.isFriend(tribe));
        return one;
    }

    private Map<String, Object> colony(Colony c) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("number", c.number);
        one.put("mark", c.mark);
        one.put("kind", c.kind);
        one.put("name", c.name);
        one.put("left", c.left);
        one.put("storm", c.stormLeft);
        one.put("work", c.work);
        one.put("workLeft", c.workLeft);
        one.put("flag", atlas.tribes.entrySet().stream().filter(e -> e.getValue().standing() == Standing.FAMILY).map(Map.Entry::getKey).findFirst().orElse(null));
        one.put("goods", Arrays.stream(Stuff.values()).map(s -> c.works() ? Math.round(60 * c.perSecond(s)) : 0).toList());
        one.put("good", c.level(Hut.WORKSHOP) == 0 ? null : c.kind.good);
        one.put("effect", c.level(Hut.WORKSHOP) == 0 ? null : c.kind.effect(c.level(Hut.WORKSHOP)));
        one.put("huts", Arrays.stream(Hut.values()).map(h -> hut(c, h)).toList());
        return one;
    }

    private Map<String, Object> hut(Colony colony, Hut hut) {
        int level = colony.level(hut);
        boolean isBest = level == Hut.MOST;
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", hut);
        one.put("level", level);
        one.put("effect", level == 0 ? null : hut.effect(colony.kind, level));
        one.put("next", isBest ? null : hut.effect(colony.kind, level + 1));
        one.put("price", isBest ? List.of() : RealmView.price(Hut.price(level + 1)));
        one.put("ticks", isBest ? 0 : Hut.ticks(level + 1));
        one.put("hold", new Colonies(realm, lord).obstacle(colony, hut));
        return one;
    }

    // --- What never changes

    public static Map<String, Object> rules() {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("barrels", List.of(Expeditions.BARRELS, Expeditions.MOST_BARRELS));
        one.put("barrel", Cargo.BARREL);
        one.put("rent", Harbour.RENT.gold());
        one.put("rows", Charts.ROWS);
        one.put("huts", Hut.MOST);
        one.put("trust", Arrays.stream(Standing.values()).map(s -> List.of(s.label, s.trust)).toList());
        one.put("waters", Arrays.stream(Waters.values()).map(w -> List.of(w, w.label)).toList());
        one.put("buildings", names(Hut.values(), h -> Map.of("label", h.label)));
        one.put("helm", names(Helm.values(), h -> Map.of("label", h.label)));
        one.put("isles", names(Isle.values(), i -> Map.of("label", i.label, "stuff", List.of(i.first.ordinal(), i.second.ordinal()), "good", i.good)));
        one.put("monsters", names(Leviathan.values(), l -> Map.of("label", l.label, "text", l.text, "attack", l.attack)));
        one.put("tribes", names(Tribe.values(), t -> Map.of("label", t.label, "speaker", t.speaker, "about", t.about, "hello", t.hello, "thanks", t.thanks, "friend", t.friend, "help", t.help, "keepsake", t.keepsake.label)));
        return one;
    }

    private static <T extends Enum<T>> Map<String, Object> names(T[] all, Function<T, Map<String, Object>> rule) {
        Map<String, Object> names = new LinkedHashMap<>();
        for (T one : all) names.put(one.name(), rule.apply(one));
        return names;
    }
}
