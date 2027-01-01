package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A town in the Age of Powder with a dock, a galleon and squad 1 at home. The rivals and the wild animals are gone, so only the sea changes something. */
abstract class SeaScene {
    static final int P = Realm.PLAYER;
    static final int SECOND = Realm.TICKS_PER_SECOND;
    static final int MINUTE = 60 * SECOND;

    Realm realm;
    Lord lord;
    Site dock;
    Unit ship;
    Unit hero;

    @BeforeEach
    void aTownAtTheSea() {
        use(new Realm(3, Realm.SIZE, 3, Level.NORMAL));
        int tile = coast();
        dock = realm.place(P, Structure.DOCK, tile % realm.size, tile / realm.size);
        dock.finish();
        ship = galleon();
        stock(2000, 0, 0, 0);
    }

    /** Nobody else does something in this land. */
    void use(Realm one) {
        realm = one;
        realm.rivals.clear();
        for (Unit unit : List.copyOf(realm.units.values())) if (unit.owner == Realm.WILD || unit.kind == Kind.VILLAGER && unit.owner == P) realm.remove(unit);
        lord = realm.lords.getFirst();
        lord.age = Age.POWDER;
        realm.centre(P).level = Upgrades.first(Age.POWDER);
        realm.centre(P).improve(Age.POWDER);
        lord.chronicle = null;
        lord.plot.chapter = Chapter.values().length;
        hero = hero(Champion.ODO, 1);
        soldiers(10, 1);
        new Expeditions(realm, lord);
    }

    /** The place for a dock that is nearest to the town. */
    private int coast() {
        Site home = realm.centre(P);
        int best = -1;
        double least = Realm.SIZE;
        for (int tile = 0; tile < realm.land.length; tile++) {
            double gap = Math.hypot(tile % realm.size - home.x, tile / realm.size - home.y);
            if (gap >= least || realm.sea.noDock(tile % realm.size, tile / realm.size) != null) continue;
            least = gap;
            best = tile;
        }
        return best;
    }

    Unit galleon() {
        int tile = realm.freeTile((int) dock.centreX(), (int) dock.centreY(), true);
        return realm.add(P, Kind.GALLEON, tile % realm.size + .5, tile / realm.size + .5);
    }

    Unit hero(Champion champion, int squad) {
        Hero one = new Hero(champion);
        lord.heroes.add(one);
        Unit unit = near(Kind.HERO);
        unit.hero = one;
        unit.hp = one.hp();
        unit.squad = squad;
        one.unit = unit.id;
        return unit;
    }

    void soldiers(int count, int squad) {
        for (int i = 0; i < count; i++) near(Kind.SWORDSMAN).squad = squad;
        if (squad > 0) lord.squad(squad).want(Kind.SWORDSMAN, count);
    }

    private Unit near(Kind kind) {
        Site home = realm.centre(P);
        int tile = realm.freeTile(home.x + realm.units.size() % 5, home.y + 6);
        return realm.add(P, kind, tile % realm.size + .5, tile / realm.size + .5);
    }

    void stock(int food, int wood, int gold, int stone) {
        double[] all = {food, wood, gold, stone};
        System.arraycopy(all, 0, lord.stock, 0, all.length);
    }

    List<Integer> stock() {
        return Arrays.stream(lord.stock).mapToObj(s -> (int) Math.round(s)).toList();
    }

    void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    String order(SeaOrder order) {
        return realm.execute(P, order).text();
    }

    void does(SeaOrder order) {
        assertEquals("", order(order));
    }

    // --- The chart

    Atlas atlas() {
        return lord.atlas;
    }

    Expedition sea() {
        return atlas().expedition;
    }

    /** The first point with this sign in a row of the first sea. */
    Mark mark(int row, Mark.Sign sign) {
        return atlas().marks.stream().filter(m -> m.sea == 1 && m.row == row && m.sign == sign).findFirst().orElseThrow();
    }

    Mark mark(int row, int column) {
        return atlas().marks.stream().filter(m -> m.sea == 1 && m.row == row && m.column == column).findFirst().orElseThrow();
    }

    /** Ship 1 is at this point and waits, as if it had sailed there over points that it found. */
    Expedition at(Mark mark, int barrels) {
        if (sea() == null) departForFree();
        Expedition one = sea();
        Mark before = mark;
        while (true) {
            before.isSeen = true;
            before.isFound = true;
            if (before.sign == Mark.Sign.EVENT && before.incident == null) before.incident = Incident.FOG;
            if (before.depth() == 1) break;
            Mark next = before;
            before = atlas().marks.stream().filter(m -> m.lines.contains(next.id) && m.depth() == next.depth() - 1).findFirst().orElseThrow();
            if (before.isBlocked()) before.isDone = true;
        }
        if (!mark.isBlocked()) new Charts(atlas()).show(mark);
        one.mark = mark.id;
        one.phase = Expedition.Phase.WAITING;
        one.barrels = barrels;
        return one;
    }

    void depart(int barrels) {
        does(new SeaOrder.Depart(1, barrels, mark(1, 0).id, false));
    }

    private void departForFree() {
        double food = lord.stock[0];
        lord.stock[0] = 300;
        depart(3);
        lord.stock[0] = food;
    }

    Expedition event(Incident incident, int barrels) {
        Mark mark = mark(1, Mark.Sign.EVENT);
        Expedition one = at(mark, barrels);
        mark.incident = incident;
        return one;
    }

    /** An island without a people, with so many places explored. The treasure is at the place with this number. */
    Mark island(Isle kind, int explored, int treasure) {
        Mark mark = mark(2, Mark.Sign.ISLAND);
        mark.land = new Land(kind, "Crumb", List.of(Nook.CAVE, Nook.DOOR, Nook.SOUP, Nook.STONES), treasure);
        for (int i = 0; i < explored; i++) mark.land.explored[i] = true;
        return mark;
    }

    Mark monster(Leviathan monster) {
        Mark mark = mark(4, Mark.Sign.MONSTER);
        mark.monster = monster;
        mark.isDone = false;
        return mark;
    }

    /** All chance of the sea gives this part of its most. */
    void luck(double part) {
        atlas().luck = new Random() {
            @Override
            public double nextDouble() {
                return part;
            }

            @Override
            public int nextInt(int bound) {
                return Math.min(bound - 1, (int) (part * bound));
            }
        };
    }

    // --- What the page gets

    Map<?, ?> view() {
        return (Map<?, ?>) SeaView.add(new HashMap<>(), realm, 0).get("sea");
    }

    Map<?, ?> shown() {
        return (Map<?, ?>) view().get("ship");
    }

    List<Map<?, ?>> marks() {
        return ((List<?>) view().get("marks")).stream().<Map<?, ?>>map(m -> (Map<?, ?>) m).toList();
    }

    Map<?, ?> shown(Mark mark) {
        return marks().stream().filter(m -> m.get("id").equals(mark.id)).findFirst().orElse(null);
    }

    /** The ticks to each point that the ship can reach. */
    Map<Object, Object> ways() {
        Map<Object, Object> ways = new HashMap<>();
        for (Object way : (List<?>) view().get("ways")) ways.put(((List<?>) way).get(0), ((List<?>) way).get(1));
        return ways;
    }

    boolean hasNews(String text) {
        return lord.notices.stream().anyMatch(n -> n.text().equals(text));
    }

    Report last(Report.Type type) {
        List<Report> all = atlas().reports.stream().filter(r -> r.type() == type).toList();
        assertTrue(!all.isEmpty(), "no news of type " + type);
        return all.getLast();
    }
}
