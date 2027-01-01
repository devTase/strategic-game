package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * All that a town knows and has in the unknown sea: the chart, the ship at sea, the peoples and the colonies. Only the
 * player uses it. It has no tick of the realm and no place on the map, so it goes with the town to a different land.
 */
final class Atlas implements Serializable {
    private static final long serialVersionUID = 1;
    private static final int MAX_REPORTS = 8;

    /** The point with the number n is at n - 1. Empty before the first look. */
    final List<Mark> marks = new ArrayList<>();
    /** The seas on the chart. */
    int seas;
    /** The chance of the unknown sea. Null before the first look. */
    Random luck;
    /** The events that did not come since the last time that all of them came. */
    final List<Incident> bag = new ArrayList<>();
    /** The names for the next islands. */
    final List<String> names = new ArrayList<>();
    /** The ship at sea, or null. */
    Expedition expedition;
    int expeditions;
    final Map<Tribe, Kinship> tribes = new EnumMap<>(Tribe.class);
    final List<Colony> colonies = new ArrayList<>();
    int lastColony;
    final Deque<Report> reports = new ArrayDeque<>();
    int report;
    /** The revision of the realm when the chart changed for the last time. */
    long revision;

    /** Null for 0 and for a number that is not there. */
    Mark mark(int id) {
        return id >= 1 && id <= marks.size() ? marks.get(id - 1) : null;
    }

    boolean isAtSea(Squad squad) {
        return expedition != null && expedition.squad == squad.number;
    }

    /** Who is at sea. */
    List<Unit> people() {
        return expedition == null ? List.of() : expedition.people;
    }

    /** The own galleon at sea, or nothing. */
    List<Unit> ship() {
        return expedition == null || expedition.ship == null ? List.of() : List.of(expedition.ship);
    }

    boolean isFighting() {
        return expedition != null && expedition.phase == Expedition.Phase.FIGHTING;
    }

    boolean isFriend(Tribe tribe) {
        Kinship kinship = tribes.get(tribe);
        return kinship != null && kinship.trust >= Standing.FRIENDS.trust;
    }

    /** The best special good of this kind that a colony gives now, as a part of one. Two of them do not add. */
    double good(Isle kind) {
        double best = 0;
        for (Colony colony : colonies) if (colony.kind == kind) best = Math.max(best, colony.good());
        return best;
    }

    void tell(Report.Type type, String title, String text, Object subject, List<Yield> yields) {
        reports.addLast(new Report(++report, type, title, text, subject == null ? "" : subject.toString(), List.copyOf(yields)));
        while (reports.size() > MAX_REPORTS) reports.removeFirst();
    }
}
