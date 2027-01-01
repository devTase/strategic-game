package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * The table of an event: the player and up to 20 other towns. The points of the others come from the chance of the event.
 * They say nothing about these towns and change nothing in them.
 */
final class Standings implements Serializable {
    private static final long serialVersionUID = 1;

    static final int TOWNS = 20;
    /** The points of the others at the end. All gaps between them are equal. */
    static final int LEAST = 150;
    static final int MOST = 1480;
    /** The other towns get points when a day begins. The first day has none, so the table is complete on the last one. */
    private static final int DAYS = Fairs.DAYS - 1;
    /** The best day of a town brings at most about three times as much as its worst one. */
    private static final int SLOW = 4;
    private static final int FAST = 9;

    private final List<Row> rows = new ArrayList<>();
    /** The days that gave their points. */
    private int days;

    /** @param days the sums of its points after each day */
    private record Row(int town, List<Integer> days) implements Serializable {
        private static final long serialVersionUID = 1;

        int points(int day) {
            return day == 0 ? 0 : days.get(day - 1);
        }
    }

    /** One line of the table. The player is {@link Realm#PLAYER}. */
    record Place(int town, int points) {
    }

    Standings(Realm realm, Lord lord, Random luck) {
        List<Lord> towns = towns(realm, lord);
        List<Integer> goals = new ArrayList<>();
        for (int i = 0; i < towns.size(); i++) goals.add(goal(i, towns.size()));
        Collections.shuffle(goals, luck);
        for (int i = 0; i < towns.size(); i++) rows.add(new Row(towns.get(i).id, sums(goals.get(i), luck)));
    }

    /** First the towns that the player knows, then the nearest ones. */
    private static List<Lord> towns(Realm realm, Lord lord) {
        Site home = realm.centre(lord.id);
        return realm.lords.stream().filter(l -> l != lord && !l.isFallen && realm.centre(l.id) != null)
                .sorted(Comparator.comparing((Lord l) -> !World.knows(realm, lord, l)).thenComparingDouble(l -> gap(home, realm.centre(l.id))))
                .limit(TOWNS).toList();
    }

    private static double gap(Site home, Site town) {
        return home == null ? 0 : Math.hypot(home.centreX() - town.centreX(), home.centreY() - town.centreY());
    }

    /** The best of {@code count} towns has the number 0. */
    static int goal(int number, int count) {
        return count == 1 ? MOST : MOST - Math.round((MOST - LEAST) * number / (count - 1f));
    }

    private static List<Integer> sums(int goal, Random luck) {
        List<Integer> sums = new ArrayList<>();
        int all = 0;
        for (int i = 0; i < DAYS; i++) {
            all += SLOW + luck.nextInt(FAST);
            sums.add(all);
        }
        int last = all;
        sums.replaceAll(s -> goal * s / last);
        return sums;
    }

    /** @param day the days since the first one. If the clock goes back, nobody loses points */
    void grow(long day) {
        days = Math.clamp(day, days, DAYS);
    }

    /** The best first. With the same points the player is in front. */
    List<Place> places(Realm realm, int points) {
        List<Place> places = new ArrayList<>();
        places.add(new Place(Realm.PLAYER, points));
        // A town that fell leaves the table.
        for (Row row : rows) if (!realm.lords.get(row.town).isFallen) places.add(new Place(row.town, row.points(days)));
        places.sort(Comparator.comparingInt(Place::points).reversed());
        return places;
    }

    /** The place of the player. The best one is 1. */
    int place(Realm realm, int points) {
        return 1 + places(realm, points).stream().map(Place::town).toList().indexOf(Realm.PLAYER);
    }
}
