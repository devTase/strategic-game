package org.hsh.games.aoe.realm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Draws the seas of the chart, shows their points to the player, and measures the ways between them. */
final class Charts {
    static final int ROWS = 6;
    static final int COLUMNS = 4;
    /** One of so many points has a third line. */
    private static final int THIRD = 4;
    /** Events and finds of the rows from 3 on. Each of these rows also has an island and a monster. */
    private static final int EVENTS = 5;
    private static final int FINDS = 3;
    /** A people lives on the third or the fourth island of its sea. */
    private static final int TRIBE = 2;
    /** Seconds to a new point in each two rows of the first sea. Each later sea has the last number. */
    private static final int[] NEW = {60, 120, 180};
    private static final int KNOWN = 10;
    private static final int MOST_KNOWN = 120;
    private static final int HOME = 30;
    private static final int MOST_HOME = 240;
    private static final List<String> NAMES = List.of("Little Yawn", "Second Supper", "Nobody's Hat", "Crumb", "Left Boot", "The Aunt", "Almost", "Wet Elbow", "Old Argument", "Tuesday",
            "Three Spoons", "Mild Surprise", "The Long Sigh", "Button", "Cousin Fern", "Slightly East", "Good Enough", "Mossy Knee", "The Understudy", "Half Past Nine", "Lost Mitten", "Maybe", "Warm Pebble", "Grandfather's Nap",
            "Spare Key", "Low Expectations", "The Other One", "Soup Stone", "Quiet Please", "Right Boot");

    private final Atlas atlas;
    private final Random luck;

    Charts(Atlas atlas) {
        this.atlas = atlas;
        this.luck = atlas.luck;
    }

    // --- A new sea

    /** Draws the next sea behind the last one. */
    void open() {
        int sea = ++atlas.seas;
        List<List<Mark>> rows = new ArrayList<>();
        List<List<Mark.Sign>> signs = signs();
        for (int row = 1; row <= ROWS; row++) {
            List<Mark> marks = new ArrayList<>();
            for (int column = 0; column < COLUMNS; column++) marks.add(add(sea, row, column, signs.get(row - 1).get(column)));
            rows.add(marks);
        }
        for (int row = 1; row < ROWS; row++) for (Mark mark : rows.get(row - 1)) link(mark, rows.get(row));
        for (Mark mark : atlas.marks) if (mark.sea == sea - 1 && mark.row == ROWS) link(mark, rows.getFirst());
        if (sea == 1) rows.getFirst().forEach(m -> m.isSeen = true);
        showIslands(rows);
        fill(rows.stream().flatMap(List::stream).toList());
    }

    private Mark add(int sea, int row, double column, Mark.Sign sign) {
        Mark mark = new Mark(atlas.marks.size() + 1, sea, row, column, sign);
        atlas.marks.add(mark);
        return mark;
    }

    /** The signs of each row, in any order. */
    private List<List<Mark.Sign>> signs() {
        List<List<Mark.Sign>> rows = new ArrayList<>();
        rows.add(shuffled(Mark.Sign.FIND, Mark.Sign.FIND, Mark.Sign.EVENT, Mark.Sign.EVENT));
        rows.add(shuffled(Mark.Sign.ISLAND, Mark.Sign.ISLAND, Mark.Sign.EVENT, Mark.Sign.FIND));
        List<Mark.Sign> others = new ArrayList<>(Collections.nCopies(EVENTS, Mark.Sign.EVENT));
        others.addAll(Collections.nCopies(FINDS, Mark.Sign.FIND));
        Collections.shuffle(others, luck);
        for (int i = 0; i < others.size(); i += 2) rows.add(shuffled(Mark.Sign.MONSTER, Mark.Sign.ISLAND, others.get(i), others.get(i + 1)));
        return rows;
    }

    private List<Mark.Sign> shuffled(Mark.Sign... signs) {
        List<Mark.Sign> all = new ArrayList<>(Arrays.asList(signs));
        Collections.shuffle(all, luck);
        return all;
    }

    /** Lines to the point straight ahead and to one beside it, and sometimes to a third one. */
    private void link(Mark mark, List<Mark> next) {
        int ahead = Math.min(COLUMNS - 1, Math.toIntExact(Math.round(mark.column)));
        int side = ahead == 0 ? 1 : ahead == COLUMNS - 1 ? ahead - 1 : ahead + (luck.nextBoolean() ? 1 : -1);
        mark.lines.add(next.get(ahead).id);
        mark.lines.add(next.get(side).id);
        int other = 2 * ahead - side;
        if (luck.nextInt(THIRD) == 0 && other >= 0 && other < COLUMNS) mark.lines.add(next.get(other).id);
    }

    /** Each point of the first row gets a line to an island, so the first ship always can reach one. */
    private void showIslands(List<List<Mark>> rows) {
        List<Mark> islands = rows.get(1).stream().filter(m -> m.sign == Mark.Sign.ISLAND).toList();
        for (Mark mark : rows.getFirst()) {
            if (islands.stream().anyMatch(m -> mark.lines.contains(m.id))) continue;
            Mark near = islands.stream().min(Comparator.comparingDouble(m -> Math.abs(m.column - mark.column))).orElseThrow();
            mark.lines.set(1, near.id);
        }
    }

    /** What is at each point. The first islands and the first monster of a sea are the new ones. */
    private void fill(List<Mark> marks) {
        int sea = atlas.seas;
        Deque<Isle> newIsles = new ArrayDeque<>(Arrays.stream(Isle.values()).filter(i -> i.sea == sea).toList());
        Deque<Leviathan> newMonsters = new ArrayDeque<>(Arrays.stream(Leviathan.values()).filter(l -> l.sea == sea).toList());
        List<Isle> isles = Arrays.stream(Isle.values()).filter(i -> i.sea <= sea).toList();
        List<Leviathan> monsters = Arrays.stream(Leviathan.values()).filter(l -> l.sea <= sea).toList();
        for (Mark mark : marks) {
            switch (mark.sign) {
                case FIND -> mark.flotsam = any(List.of(Flotsam.values()));
                case ISLAND -> mark.land = land(newIsles.isEmpty() ? any(isles) : newIsles.poll());
                case MONSTER -> mark.monster = newMonsters.isEmpty() ? any(monsters) : newMonsters.poll();
                case EVENT, CALM -> {
                    // An event is chosen when the ship arrives, and calm water has nothing.
                }
            }
        }
        List<Mark> islands = marks.stream().filter(m -> m.land != null).toList();
        islands.get(TRIBE + luck.nextInt(2)).land.tribe = Tribe.of(sea);
    }

    private <T> T any(List<T> all) {
        return all.get(luck.nextInt(all.size()));
    }

    private Land land(Isle kind) {
        if (atlas.names.isEmpty()) {
            atlas.names.addAll(NAMES);
            Collections.shuffle(atlas.names, luck);
        }
        List<Nook> nooks = new ArrayList<>(List.of(Nook.values()));
        Collections.shuffle(nooks, luck);
        return new Land(kind, atlas.names.removeLast(), new ArrayList<>(nooks.subList(0, Land.PLACES)), luck.nextInt(Land.PLACES));
    }

    // --- What the player learns

    /** An event that did not come for a long time. */
    Incident incident() {
        if (atlas.bag.isEmpty()) {
            atlas.bag.addAll(List.of(Incident.values()));
            Collections.shuffle(atlas.bag, luck);
        }
        return atlas.bag.removeLast();
    }

    /** The ship can sail on from here, so the chart shows the signs of the next points. */
    void show(Mark mark) {
        next(mark).forEach(m -> m.isSeen = true);
        if (atlas.isFriend(Tribe.CORKKEEPERS)) showFar(mark);
    }

    /** The same one row farther. */
    void showFar(Mark mark) {
        for (Mark near : next(mark)) next(near).forEach(m -> m.isSeen = true);
    }

    private List<Mark> next(Mark mark) {
        return mark.lines.stream().map(atlas::mark).toList();
    }

    /** A wreck in the next row that was not on the chart. */
    void addWreck(Mark from) {
        Mark near = atlas.mark(from.lines.getFirst());
        Mark wreck = add(near.sea, near.row, between(near), Mark.Sign.FIND);
        wreck.flotsam = Flotsam.WRECK;
        connect(from, wreck, near.lines);
    }

    /** An island beside this point that was not on the chart. */
    void addIsland(Mark from) {
        List<Isle> isles = Arrays.stream(Isle.values()).filter(i -> i.sea <= from.sea).toList();
        Mark island = add(from.sea, from.row, between(from), Mark.Sign.ISLAND);
        island.land = land(any(isles));
        connect(from, island, from.lines);
    }

    /** The player knows the new point, and the ship can go there and on along these lines. */
    private void connect(Mark from, Mark made, List<Integer> lines) {
        made.lines.addAll(lines);
        made.isSeen = true;
        made.isTold = true;
        from.lines.add(made.id);
    }

    /** A free place between two points of a row. */
    private double between(Mark near) {
        double column = near.column < COLUMNS - 1 ? near.column + .5 : near.column - .5;
        while (isTaken(near, column)) column = (column + near.column) / 2;
        return column;
    }

    private boolean isTaken(Mark near, double column) {
        return atlas.marks.stream().anyMatch(m -> m.sea == near.sea && m.row == near.row && Math.abs(m.column - column) < .01);
    }

    /** The nearest monster that the player knows in the next two rows, or null. */
    Mark monster(Mark from) {
        return atlas.marks.stream().filter(m -> m.isSeen && m.isBlocked() && m.depth() > from.depth() && m.depth() <= from.depth() + 2)
                .min(Comparator.comparingInt(Mark::depth).thenComparingInt(m -> m.id)).orElse(null);
    }

    // --- The ways

    /** Ticks from a point (0 is the harbour) to each other one that the player knows and can reach now. */
    Map<Integer, Integer> ways(int from) {
        Map<Integer, Integer> ways = new LinkedHashMap<>();
        steps(from).forEach((id, steps) -> {
            Mark to = atlas.mark(id);
            if (to == null || id == from || !to.isSeen && !to.isFound) return;
            int known = Math.min(MOST_KNOWN, KNOWN * (to.isFound ? steps : steps - 1));
            ways.put(id, Realm.TICKS_PER_SECOND * (known + (to.isFound ? 0 : toNew(to))));
        });
        return ways;
    }

    private static int toNew(Mark mark) {
        return mark.sea > 1 ? NEW[NEW.length - 1] : NEW[(mark.row - 1) / 2];
    }

    static int home(Mark from) {
        return Realm.TICKS_PER_SECOND * Math.min(MOST_HOME, HOME * (from == null ? 1 : from.depth()));
    }

    /** The steps to each point that the ship can reach now: over open points, and one step to any other point. */
    private Map<Integer, Integer> steps(int from) {
        Map<Integer, List<Integer>> lines = lines();
        Map<Integer, Integer> steps = new LinkedHashMap<>();
        Deque<Integer> waiting = new ArrayDeque<>(List.of(from));
        steps.put(from, 0);
        while (!waiting.isEmpty()) {
            int id = waiting.poll();
            if (id != 0 && !atlas.mark(id).isOpen()) continue;
            for (int other : lines.getOrDefault(id, List.of())) {
                if (steps.putIfAbsent(other, steps.get(id) + 1) == null) waiting.add(other);
            }
        }
        return steps;
    }

    /** All lines in both directions, with the ones of the harbour. */
    private Map<Integer, List<Integer>> lines() {
        Map<Integer, List<Integer>> lines = new LinkedHashMap<>();
        for (Mark mark : atlas.marks) {
            if (mark.depth() == 1) join(lines, 0, mark.id);
            for (int other : mark.lines) join(lines, mark.id, other);
        }
        return lines;
    }

    private static void join(Map<Integer, List<Integer>> lines, int one, int two) {
        lines.computeIfAbsent(one, i -> new ArrayList<>()).add(two);
        lines.computeIfAbsent(two, i -> new ArrayList<>()).add(one);
    }

    /** An open point beside this one, the first one if there are more. */
    Mark before(Mark mark) {
        return atlas.marks.stream().filter(m -> m.isOpen() && (m.lines.contains(mark.id) || mark.lines.contains(m.id))).findFirst().orElseThrow();
    }
}
