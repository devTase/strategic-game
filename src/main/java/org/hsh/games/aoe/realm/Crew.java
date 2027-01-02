package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** The people inside a ship, and the coast where it takes them or lets them go. They are not on the map. */
final class Crew implements Serializable {
    private static final long serialVersionUID = 1;
    /** Nobody drowns at once: a swimmer has this part of the full health at the most. */
    private static final int SWIM = 4;

    final List<Unit> people = new ArrayList<>();
    /** The tile of the coast, and the one of the ship beside it. */
    int shore;
    int berth;
    /** The ship is beside the coast, so everybody can come. */
    boolean isThere;
    /** It brings people to the land. If not, it waits for them. */
    boolean isLanding;
    /** The place that the player chose for the landing. Negative for the coast that is nearest to the ship. */
    double aimX = -1;
    double aimY = -1;
    /** Who goes on land. Empty for all. */
    List<Integer> leaving = List.of();

    void meet(Shores.Pier pier) {
        shore = pier.shore();
        berth = pier.berth();
        isThere = false;
        isLanding = false;
    }

    void land(Shores.Pier pier) {
        meet(pier);
        isLanding = true;
    }

    /** Who goes out at the next coast. */
    List<Unit> out() {
        return people.stream().filter(u -> leaving.isEmpty() || leaving.contains(u.id)).toList();
    }

    /** They rest while the ship sails, as the guards of a tower do. */
    void rest() {
        for (Unit unit : people) unit.hp = Math.min(unit.maxHp(), unit.hp + 1);
    }

    /** The soldiers who swim to the coast when the ship sinks: the healthiest half. A machine is too heavy. */
    List<Unit> swimmers() {
        List<Unit> all = people.stream().filter(u -> u.hero == null && !u.kind.isMachine()).sorted((a, b) -> Double.compare((double) b.hp / b.maxHp(), (double) a.hp / a.maxHp())).toList();
        List<Unit> swimmers = all.subList(0, (all.size() + 1) / 2);
        for (Unit unit : swimmers) unit.hp = Math.clamp(unit.hp, 1, Math.max(1, unit.maxHp() / SWIM));
        return swimmers;
    }

    void shift(int dx, int dy, int before, int now) {
        shore = Horizon.moved(shore, dx, dy, before, now);
        berth = Horizon.moved(berth, dx, dy, before, now);
        if (aimX < 0) return;
        aimX += dx;
        aimY += dy;
    }

    /** The same people for a ship on a different map, where all numbers are larger by {@code shift}. */
    Crew moved(int shift) {
        Crew crew = new Crew();
        for (Unit old : people) {
            Unit unit = new Unit(old.id + shift, old.owner, old.kind, 0, 0);
            unit.hp = old.hp;
            unit.squad = old.squad;
            unit.isCalled = old.isCalled;
            unit.hero = old.hero;
            crew.people.add(unit);
        }
        return crew;
    }
}
