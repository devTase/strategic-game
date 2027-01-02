package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Puts the squads of a town together: the number of each kind, the heroes, and the best squad from who is there. */
final class Muster {
    /** The largest number of one kind in a squad. */
    static final int MOST = 40;
    /** The largest number of soldiers for the smart choice. */
    static final int LARGEST = 60;

    /** The places in a good squad, with the part of the soldiers that each one gets. */
    private enum Row {
        FRONT(.5), RANGED(.3), RIDERS(.2);

        final double share;

        Row(double share) {
            this.share = share;
        }

        /** Null for who has no place: heroes, monks, machines and ships. */
        static Row of(Kind kind) {
            if (kind.home == null || !kind.isSoldier() || kind.isMachine() || kind.isShip()) return null;
            if (kind.reach > 0) return RANGED;
            return kind.isRider() ? RIDERS : FRONT;
        }
    }

    private final Realm realm;
    private final Lord lord;

    Muster(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
    }

    Reply execute(Order.Muster order) {
        Squad squad = lord.squad(order.squad());
        if (squad == null) return Reply.no("There is no such squad.");
        String away = away(squad);
        if (away != null) return Reply.no(away);
        return switch (order) {
            case Order.Enlist o -> enlist(squad, o.kind(), o.count());
            case Order.Appoint o -> appoint(squad, o.hero(), o.isIn());
            case Order.PickBest o -> pickBest(squad, o.size());
        };
    }

    /** Why nobody can change this squad now, or null. */
    String away(Squad squad) {
        String away = lord.away(squad.number);
        if (away != null) return away;
        if (lord.delve != null && lord.delve.people.stream().anyMatch(u -> u.squad == squad.number)) return "This squad is in a dungeon.";
        return realm.voyages.away(lord.id).stream().anyMatch(u -> u.squad == squad.number) ? "This squad is on a galleon." : null;
    }

    boolean canTrain(Kind kind) {
        if (kind.home == null || !kind.canJoin() || kind.age.compareTo(lord.age) > 0) return false;
        Folk folk = Folk.of(kind);
        return folk == null || folk == lord.folk;
    }

    /** The soldiers on the map who are in no squad. */
    List<Unit> free() {
        return realm.census.units(lord.id).stream().filter(u -> u.owner == lord.id && u.squad == 0 && u.hero == null && u.kind.home != null && u.kind.canJoin()).toList();
    }

    /** The number of the squad of a hero, on the map, in the hall or away. 0 for none. */
    int squadOf(Hero hero) {
        if (hero.unit == 0) return hero.squad;
        if (hero.unit > 0) {
            Unit unit = realm.units.get(hero.unit);
            return unit == null ? hero.squad : unit.squad;
        }
        return realm.voyages.away(lord.id).stream().filter(u -> u.hero == hero).mapToInt(u -> u.squad).findFirst().orElse(0);
    }

    // --- The number of one kind

    private Reply enlist(Squad squad, Kind kind, int count) {
        if (kind.home == null || !kind.canJoin()) return Reply.no("Only soldiers on land can be in a squad.");
        int before = squad.wish.getOrDefault(kind, 0);
        if (count < 0 || count > MOST && count > before) return Reply.no("A squad can have " + MOST + " of one kind at most.");
        List<Unit> here = here(squad, kind);
        int have = here.size() + queued(squad, kind).size();
        if (count > before) {
            List<Unit> near = free().stream().filter(u -> u.kind == kind).sorted(nearest(anchor(squad))).toList();
            Keep keep = new Keep(realm, lord);
            int fromCastle = Math.min(Math.max(0, count - have - near.size()), lord.quarters.count(kind));
            if (count > have + near.size() + fromCastle && !canTrain(kind)) {
                return Reply.no(kind.age.compareTo(lord.age) > 0 ? "You need the " + kind.age.label + "." : "Your town cannot train this kind.");
            }
            near.stream().limit(Math.max(0, count - have)).forEach(u -> u.squad = squad.number);
            keep.call(kind, fromCastle, squad.number);
        } else release(squad, kind, have - count);
        squad.want(kind, count - before);
        return Reply.OK;
    }

    private List<Unit> here(Squad squad, Kind kind) {
        return realm.quests.units(lord, squad.number).stream().filter(u -> u.kind == kind).toList();
    }

    /** A place in the queue of a building. */
    private record Slot(Site site, int index) {
        Site.Item item() {
            return site.queue.get(index);
        }

        /** The unit comes, but it belongs to no squad. */
        void free() {
            site.queue.set(index, Site.Item.of(item().kind(), 0));
        }
    }

    /** Who is in training for this squad. {@code kind} is null for all kinds. */
    private List<Slot> queued(Squad squad, Kind kind) {
        List<Slot> slots = new ArrayList<>();
        for (Site site : realm.census.sites(lord.id)) {
            for (int i = 0; site.owner == lord.id && i < site.queue.size(); i++) {
                Site.Item item = site.queue.get(i);
                if (item.kind() != null && item.squad() == squad.number && (kind == null || item.kind() == kind)) slots.add(new Slot(site, i));
            }
        }
        return slots;
    }

    /** Who is in training leaves first, and then the soldiers who are farthest away. */
    private void release(Squad squad, Kind kind, int excess) {
        List<Slot> training = queued(squad, kind);
        for (int i = training.size() - 1; i >= 0 && excess > 0; i--, excess--) training.get(i).free();
        List<Unit> far = here(squad, kind).stream().sorted(nearest(anchor(squad)).reversed()).toList();
        for (int i = 0; i < far.size() && i < excess; i++) far.get(i).squad = 0;
    }

    /** The middle of the squad, or the town center if nobody of it is on the map. */
    private double[] anchor(Squad squad) {
        List<Unit> units = realm.quests.units(lord, squad.number);
        if (!units.isEmpty()) return new double[]{units.stream().mapToDouble(u -> u.x).average().orElse(0), units.stream().mapToDouble(u -> u.y).average().orElse(0)};
        Site centre = realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.structure == Structure.TOWN_CENTER).min(Comparator.comparingInt(s -> s.id)).orElse(null);
        return centre == null ? new double[2] : new double[]{centre.centreX(), centre.centreY()};
    }

    private static Comparator<Unit> nearest(double[] place) {
        return Comparator.<Unit>comparingDouble(u -> Math.hypot(u.x - place[0], u.y - place[1])).thenComparingInt(u -> u.id);
    }

    // --- The heroes

    private Reply appoint(Squad squad, Champion champion, boolean isIn) {
        Hero hero = lord.hero(champion);
        if (hero == null) return Reply.no("This hero is not in your town.");
        if (hero.unit == Hero.AWAY) return Reply.no("This hero is away.");
        if (!isIn && squadOf(hero) != squad.number) return Reply.no("This hero is not in this squad.");
        place(hero, isIn ? squad.number : 0);
        return Reply.OK;
    }

    private void place(Hero hero, int number) {
        hero.squad = number;
        Unit unit = hero.unit > 0 ? realm.units.get(hero.unit) : null;
        if (unit != null) unit.squad = number;
    }

    // --- The smart choice

    private Reply pickBest(Squad squad, int size) {
        if (size < 1 || size > LARGEST) return Reply.no("Choose from 1 to " + LARGEST + " soldiers.");
        callHeroes(squad);
        fill(squad, size);
        return Reply.OK;
    }

    /** Takes the free heroes on the map, and calls the strongest ones from the hall while the age permits more. */
    private void callHeroes(Squad squad) {
        List<Hero> free = lord.heroes.stream().filter(h -> h.unit != Hero.AWAY && (squadOf(h) == 0 || squadOf(h) == squad.number)).toList();
        free.stream().filter(h -> h.unit > 0).forEach(h -> place(h, squad.number));
        Site hall = realm.quests.hall(lord);
        if (hall == null) return;
        Comparator<Hero> strongest = Comparator.<Hero>comparingLong(h -> (long) h.hp() * h.attack()).reversed().thenComparing(h -> h.champion);
        for (Hero hero : free.stream().filter(h -> h.unit == 0 && h.readyAt <= realm.ticks()).sorted(strongest).toList()) {
            if (lord.heroesOut() >= lord.age.heroes) return;
            hero.squad = squad.number;
            realm.summon(hero, hall);
        }
    }

    /** Who is in training counts first, then the best free soldiers, and the town must train the rest. */
    private void fill(Squad squad, int size) {
        double[] place = anchor(squad);
        realm.quests.units(lord, squad.number).forEach(u -> { if (u.hero == null) u.squad = 0; });
        squad.wish.clear();
        Map<Row, Integer> rows = new EnumMap<>(Row.class);
        int taken = 0;
        for (Slot slot : queued(squad, null)) {
            if (taken < size) taken += take(squad, rows, slot.item().kind());
            else slot.free();
        }
        taken += join(squad, rows, size, size - taken, place);
        taken += call(squad, rows, size, size - taken);
        plan(squad, rows, size, size - taken);
    }

    /** The best free soldiers join, first each row up to its part, and then whoever is left. Returns how many joined. */
    private int join(Squad squad, Map<Row, Integer> rows, int size, int room, double[] place) {
        Comparator<Unit> best = Comparator.<Unit>comparingDouble(u -> (double) u.kind.price.sum() * u.hp / u.maxHp()).reversed().thenComparing(nearest(place));
        List<Unit> free = new ArrayList<>(free().stream().filter(u -> Row.of(u.kind) != null).sorted(best).toList());
        int joined = 0;
        for (boolean isMixed : new boolean[]{true, false}) {
            for (Unit unit : List.copyOf(free)) {
                Row row = Row.of(unit.kind);
                if (joined >= room || isMixed && rows.getOrDefault(row, 0) >= target(row, size)) continue;
                unit.squad = squad.number;
                free.remove(unit);
                joined += take(squad, rows, unit.kind);
            }
        }
        return joined;
    }

    /** The same with the soldiers in the castle. They come out at once. */
    private int call(Squad squad, Map<Row, Integer> rows, int size, int room) {
        Keep keep = new Keep(realm, lord);
        List<Kind> best = lord.quarters.counts.keySet().stream().filter(k -> Row.of(k) != null).sorted(Comparator.<Kind>comparingInt(k -> -k.price.sum()).thenComparing(k -> k)).toList();
        int called = 0;
        for (boolean isMixed : new boolean[]{true, false}) {
            for (Kind kind : best) {
                int most = isMixed ? Math.min(room - called, target(Row.of(kind), size) - rows.getOrDefault(Row.of(kind), 0)) : room - called;
                int count = keep.call(kind, Math.max(0, most), squad.number);
                for (int i = 0; i < count; i++) called += take(squad, rows, kind);
            }
        }
        return called;
    }

    private static int take(Squad squad, Map<Row, Integer> rows, Kind kind) {
        squad.want(kind, 1);
        Row row = Row.of(kind);
        if (row != null) rows.merge(row, 1, Integer::sum);
        return 1;
    }

    private static int target(Row row, int size) {
        int front = (int) Math.round(size * Row.FRONT.share);
        int ranged = Math.min(size - front, (int) Math.round(size * Row.RANGED.share));
        return switch (row) {
            case FRONT -> front;
            case RANGED -> ranged;
            case RIDERS -> size - front - ranged;
        };
    }

    /** Writes down who the town must train: each row gets what it needs, and the first row gets the rest. */
    private void plan(Squad squad, Map<Row, Integer> rows, int size, int missing) {
        for (Row row : Row.values()) {
            Kind kind = trainee(row);
            int more = Math.max(0, Math.min(target(row, size) - rows.getOrDefault(row, 0), missing));
            if (kind == null || more == 0) continue;
            squad.want(kind, more);
            missing -= more;
        }
        Kind front = trainee(Row.FRONT);
        if (missing > 0 && front != null) squad.want(front, missing);
    }

    /** The most costly kind of a row that the town can train, first of a building that it has. Null if there is none. */
    private Kind trainee(Row row) {
        Comparator<Kind> best = Comparator.<Kind, Boolean>comparing(this::hasHome).thenComparingInt(k -> k.price.sum());
        return Arrays.stream(Kind.values()).filter(k -> Row.of(k) == row && canTrain(k) && (hasHome(k) || k.home.age.compareTo(lord.age) <= 0)).max(best).orElse(null);
    }

    private boolean hasHome(Kind kind) {
        return realm.census.sites(lord.id).stream().anyMatch(s -> s.owner == lord.id && s.isReady && s.structure == kind.home);
    }
}
