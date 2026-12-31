package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** What the buildings of {@link Works} remember for one town. */
final class Estate implements Serializable {
    private static final long serialVersionUID = 1;

    /** A soldier in the infirmary, who can go out from this tick on. */
    record Patient(Kind kind, int squad, int readyAt) implements Serializable {
    }

    /** From this tick on all tables of the tavern have a mercenary again. */
    int hiredUntil;
    final List<Patient> patients = new ArrayList<>();
    /** The part of the next soldier that the infirmary saved already. */
    double saved;
    /** The last tick when the beacon saw an attack. Below 0 before the first one. */
    int warnedAt = -Beacon.QUIET;
    /** The work of a farm in the winter in percent, and what the lighthouse adds to the speed of ships. */
    int harvest;
    double sail;

    /** The town goes to a map with a different clock. */
    void move(int ticks) {
        hiredUntil += ticks;
        warnedAt += ticks;
        patients.replaceAll(p -> new Patient(p.kind, p.squad, p.readyAt + ticks));
    }
}
