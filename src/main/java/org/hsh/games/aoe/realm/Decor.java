package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The ornaments and clothes of a town. {@link Ornaments} and {@link Tailor} have the rules. Only the player has some. */
final class Decor implements Serializable {
    private static final long serialVersionUID = 1;
    /** Ornaments have numbers below this, so no unit, building or person of the story has the same one. */
    static final int FIRST = -5_000_000;
    private static final int MAX_JOYS = 6;

    final List<Piece> pieces = new ArrayList<>();
    /** What waits for a place on the map. Its next place costs nothing. */
    final Map<Ornament, Integer> store = new EnumMap<>(Ornament.class);
    /** The ornaments from a deed that the town got already. */
    final Set<Ornament> earned = EnumSet.noneOf(Ornament.class);
    final Set<Attire> clothes = EnumSet.noneOf(Attire.class);
    /** Heroes who are not here wear their own clothes. */
    final Map<Champion, Attire> worn = new EnumMap<>(Champion.class);
    /** So many levels of {@link Beauty} that the town had. */
    int reached;
    final Deque<Joy> joys = new ArrayDeque<>();
    int joy;
    /** The page must hear about all this again. */
    long revision;
    /** How far the town was with the deeds, at the last look. */
    int progress;
    private int last = FIRST;
    /** The ornament on each tile. Null after a change. */
    private transient Map<Long, Piece> tiles;

    int nextId() {
        return --last;
    }

    /** Null if this tile has no ornament. */
    Piece at(int x, int y) {
        if (tiles == null) {
            tiles = new HashMap<>();
            for (Piece piece : pieces) {
                for (int ty = piece.y(); ty < piece.y() + piece.what().size; ty++) {
                    for (int tx = piece.x(); tx < piece.x() + piece.what().size; tx++) tiles.put(key(tx, ty), piece);
                }
            }
        }
        return tiles.get(key(x, y));
    }

    private static long key(int x, int y) {
        return (long) y << Integer.SIZE | x;
    }

    /** Null if this ornament is not on the map. */
    Piece piece(int id) {
        return pieces.stream().filter(p -> p.id() == id).findFirst().orElse(null);
    }

    int stored(Ornament what) {
        return store.getOrDefault(what, 0);
    }

    void keep(Ornament what, int count) {
        store.merge(what, count, Integer::sum);
        if (stored(what) == 0) store.remove(what);
    }

    /** After each change of the ornaments or clothes. */
    void changed(Realm realm) {
        tiles = null;
        revision = ++realm.revision;
    }

    /** The map got more land in front of the old one. */
    void shift(int dx, int dy) {
        pieces.replaceAll(p -> p.at(p.x() + dx, p.y() + dy));
        tiles = null;
    }

    void celebrate(List<Ornament> ornaments, List<Attire> attires, Beauty beauty, int gems) {
        joys.addLast(new Joy(++joy, List.copyOf(ornaments), List.copyOf(attires), beauty, gems));
        while (joys.size() > MAX_JOYS) joys.removeFirst();
    }

    int beauty() {
        Map<Ornament, Integer> counts = new EnumMap<>(Ornament.class);
        for (Piece piece : pieces) counts.merge(piece.what(), 1, Integer::sum);
        return counts.entrySet().stream().mapToInt(e -> e.getKey().beauty * Math.min(e.getKey().counted(), e.getValue())).sum();
    }
}
