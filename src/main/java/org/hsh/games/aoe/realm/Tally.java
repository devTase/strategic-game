package org.hsh.games.aoe.realm;

import java.util.function.ToIntFunction;

/** What a town did since its start, as a number. An {@link Origin} asks for it. */
enum Tally {
    CHESTS(l -> l.chests), DENS(l -> l.dens), TITANS(l -> l.titans), FEASTS(l -> l.feasts), WAVES(l -> l.bestNight), WINS(l -> l.victories),
    FINDS(l -> l.finds.size()), KINGS(l -> (int) Trove.KINGS.finds().stream().filter(l.finds::contains).count()), CHAPTERS(l -> l.plot.chapter),
    /** The place of the best {@link Rank} in its list. */
    RANK(l -> l.rank),
    BEAUTY(l -> l.decor.reached);

    private final ToIntFunction<Lord> count;

    Tally(ToIntFunction<Lord> count) {
        this.count = count;
    }

    int of(Lord lord) {
        return count.applyAsInt(lord);
    }

    /** A rank or a level of beauty has a name, so its number says nothing. */
    boolean isCounted() {
        return this != RANK && this != BEAUTY;
    }
}
