package org.hsh.games.aoe.realm;

/**
 * The deed that brings a rare ornament or clothes.
 *
 * @param text  the deed in words, without a point at the end
 * @param tally null if the town cannot see how far it is. Then only a call of {@link Ornaments#give} or {@link Tailor#give} brings it
 */
record Origin(String text, Tally tally, int amount) {
    /** For something that an event or an island brings. */
    static Origin of(String text) {
        return new Origin(text, null, 0);
    }

    boolean isReached(Lord lord) {
        return tally != null && tally.of(lord) >= amount;
    }

    /** As in "Open 5 chests on the map, 4 of 5". */
    String words(Lord lord) {
        boolean isShown = tally != null && tally.isCounted() && amount > 1;
        return isShown ? text + ", " + Math.min(amount, tally.of(lord)) + " of " + amount : text;
    }
}
