package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.EnumMap;
import java.util.Map;

/** What a town bought in the shop. {@link Parcels} and {@link Till} have the rules. */
final class Shop implements Serializable {
    private static final long serialVersionUID = 1;

    /** The real day of the last time for each pack. */
    final Map<Parcel, Long> bought = new EnumMap<>(Parcel.class);
    /** The builders are faster before this tick. */
    int masonsUntil;
    /** Gems from a {@link Bundle} that the player did not spend. They stay in a new game. */
    int paid;
}
