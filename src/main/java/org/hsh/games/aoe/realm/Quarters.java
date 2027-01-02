package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.EnumMap;
import java.util.Map;

/** The soldiers who live in the castle. They are numbers and no units, so there can be thousands of them. {@link Keep} has the rules. */
final class Quarters implements Serializable {
    private static final long serialVersionUID = 1;
    /** The part of the wounds of each kind that is gone after one second, and what one second heals at least, in soldiers. */
    private static final double REST = .02;
    private static final double LEAST = .05;

    final Map<Kind, Integer> counts = new EnumMap<>(Kind.class);
    /** The health that is missing in each kind: 1 is the health of one soldier. */
    private final Map<Kind, Double> wounds = new EnumMap<>(Kind.class);

    int count(Kind kind) {
        return counts.getOrDefault(kind, 0);
    }

    int total() {
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** What all of them cost. */
    double worth() {
        return counts.entrySet().stream().mapToDouble(e -> (double) e.getKey().price.sum() * e.getValue()).sum();
    }

    /** @param wound the part of the health that each one of them lost */
    void add(Kind kind, int count, double wound) {
        counts.merge(kind, count, Integer::sum);
        if (wound > 0) wounds.merge(kind, wound * count, Double::sum);
    }

    /** They go out. Returns the part of the health that each one of them has. */
    double take(Kind kind, int count) {
        double wound = wounds.getOrDefault(kind, 0.0) / count(kind);
        counts.merge(kind, -count, Integer::sum);
        if (count(kind) == 0) {
            counts.remove(kind);
            wounds.remove(kind);
        } else if (wound > 0) wounds.merge(kind, -wound * count, Double::sum);
        return 1 - Math.clamp(wound, 0, 1);
    }

    /** One second of rest. */
    void rest() {
        wounds.replaceAll((kind, wound) -> wound - Math.max(LEAST, wound * REST));
        wounds.values().removeIf(wound -> wound <= 0);
    }
}
