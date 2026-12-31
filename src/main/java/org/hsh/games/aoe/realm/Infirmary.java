package org.hsh.games.aoe.realm;

import java.util.List;

/** Brings back a part of the soldiers who fall near it. */
final class Infirmary {
    static final double RANGE = 20;
    /** The part of the soldiers who come back. The level of the building adds to it. */
    static final double PART = .35;
    static final int BEDS = 8;
    static final int TICKS = 600;
    private static final double HEALTH = .5;

    private Infirmary() {
    }

    static double part(Site site) {
        return PART + Upgrades.bonus(site);
    }

    /** A soldier fell. The parts add up, so nobody needs luck. */
    static void receive(Realm realm, Unit unit) {
        if (unit.owner != Realm.PLAYER || !unit.kind.isSoldier() || !unit.kind.isAlive() || unit.pet != null) return;
        Lord lord = realm.lords.get(unit.owner);
        Site site = Works.all(realm, lord, Structure.INFIRMARY).filter(s -> Works.gap(s, unit.x, unit.y) <= RANGE).findFirst().orElse(null);
        Estate estate = lord.estate;
        if (site == null || estate.patients.size() >= BEDS) return;
        estate.saved += part(site);
        if (estate.saved < 1) return;
        estate.saved--;
        estate.patients.add(new Estate.Patient(unit.kind, unit.squad, realm.ticks() + TICKS));
    }

    /** One time each second. Who is healthy waits until there is room, and without the building nobody comes back. */
    static void check(Realm realm, Lord lord) {
        List<Estate.Patient> patients = lord.estate.patients;
        if (patients.isEmpty()) return;
        Site site = Works.all(realm, lord, Structure.INFIRMARY).findFirst().orElse(null);
        if (site == null) {
            patients.clear();
            return;
        }
        Estate.Patient first = patients.getFirst();
        if (realm.ticks() < first.readyAt() || realm.people(lord.id) >= realm.room(lord.id)) return;
        patients.removeFirst();
        Unit unit = Works.arrive(realm, site, first.kind());
        unit.squad = first.squad();
        unit.hp = (int) Math.ceil(unit.maxHp() * HEALTH);
        lord.tell(Notice.Tone.GOOD, "A soldier comes back from the infirmary.", unit.x, unit.y);
    }
}
