package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** A group that the player leads as one. Its units know it by {@link Unit#squad}. */
final class Squad implements Serializable {
    private static final long serialVersionUID = 1;
    /** Each town has squad 1 to this one. */
    static final int COUNT = 4;

    /** The units of a squad that are away, and what they do there. They are not on the map. */
    record Journey(Offer offer, List<Unit> people, int chance) implements Serializable {
    }

    final int number;
    /** What belongs in this squad without its heroes, so the town can train who is missing. */
    final Map<Kind, Integer> wish = new EnumMap<>(Kind.class);
    /** Null while the squad is at home. */
    Journey journey;
    /** The journey ends at this tick. */
    int endsAt;
    /** The player called the squad back, so it brings no prize. */
    boolean isRecalled;

    Squad(int number) {
        this.number = number;
    }

    void want(Kind kind, int more) {
        if (kind == Kind.HERO) return;
        wish.merge(kind, more, Integer::sum);
        if (wish.get(kind) <= 0) wish.remove(kind);
    }
}
