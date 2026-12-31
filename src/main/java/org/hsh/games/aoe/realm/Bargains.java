package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** All deals on the map now, and what {@link Peddlers} needs for the next ones. Only the player has them. */
final class Bargains implements Serializable {
    private static final long serialVersionUID = 1;

    final List<Deal> deals = new ArrayList<>();
    int last;
    /** The first ticks for the next deal, and for the next one with gems. */
    int nextAt;
    int rareAt;
    /** Null before the first deal. It has its own numbers, so the deals change nothing in the rest of the game. */
    private Random luck;

    Random luck(long seed) {
        if (luck == null) luck = new Random(seed);
        return luck;
    }

    /** Null if this deal is gone. */
    Deal deal(int id) {
        return deals.stream().filter(d -> d.id == id).findFirst().orElse(null);
    }

    /** The map got more land in front of the old one. */
    void shift(int dx, int dy) {
        for (Deal deal : deals) {
            deal.x += dx;
            deal.y += dy;
        }
    }
}
