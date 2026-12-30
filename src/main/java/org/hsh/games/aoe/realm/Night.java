package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** The next night of the red moon, or the one that is now. */
final class Night implements Serializable {
    private static final long serialVersionUID = 1;

    /** The tick of the next one, or 0 while the town is too young. */
    int nextAt;
    boolean isWarned;
    /** Nights that the town had. */
    int count;
    /** The number of waves in this night, or 0 during the day. */
    int waves;
    /** The last wave that came, from 1 on, and its tick. */
    int wave;
    int waveAt;
    int endsAt;
    /** The direction from which the horde comes. */
    double side;
}
