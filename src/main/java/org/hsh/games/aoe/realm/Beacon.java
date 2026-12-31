package org.hsh.games.aoe.realm;

import java.util.Comparator;
import java.util.List;

/** A fire on a hill. It shows the enemies in a large distance, warns of an attack, and calls the soldiers of the town. */
final class Beacon {
    static final double RANGE = 40;
    /** The soldiers in this distance hear the call. */
    static final double CALL = 90;
    /** Who is nearer than this is there already. */
    private static final double THERE = 6;
    /** A smaller group is not an attack. */
    private static final int ATTACK = 3;
    /** After so many ticks without an attack the next one is news again. */
    static final int QUIET = 300;

    private Beacon() {
    }

    static double range(Site site) {
        return RANGE * (1 + Upgrades.bonus(site));
    }

    /** All enemies that fight, in the distance of the beacons of the player. */
    static List<Unit> seen(Realm realm, Lord lord) {
        if (lord.id != Realm.PLAYER) return List.of();
        return Works.all(realm, lord, Structure.BEACON).flatMap(b -> realm.census.near(b.centreX(), b.centreY(), range(b)).stream())
                .filter(u -> u.kind.isSoldier() && realm.isEnemy(lord.id, u.owner)).toList();
    }

    /** The soldiers of an attack: they march, or they came with the red moon. A raid on the throne of somebody else is none. */
    private static List<Unit> attack(Realm realm, Lord lord) {
        return seen(realm, lord).stream().filter(u -> u.horde > 0 || u.owner >= 0 && u.isMarching && (realm.thrones.isHolder(lord.id) || !realm.thrones.isAway(u))).distinct().toList();
    }

    /** One time each second. */
    static void check(Realm realm, Lord lord) {
        List<Unit> group = attack(realm, lord);
        if (group.size() < ATTACK) return;
        boolean isNews = realm.ticks() - lord.estate.warnedAt >= QUIET;
        lord.estate.warnedAt = realm.ticks();
        if (!isNews) return;
        Unit first = group.getFirst();
        String who = first.owner == Realm.WILD ? "the horde" : realm.lords.get(first.owner).name();
        lord.tell(Notice.Tone.ALARM, "The beacon burns: " + group.size() + " soldiers of " + who + " are on their way.", first.x, first.y);
    }

    static Reply call(Realm realm, Lord lord, Site site) {
        if (site == null || site.structure != Structure.BEACON || !site.isReady) return Reply.no("You need a beacon.");
        List<Integer> group = realm.census.units(lord.id).stream().filter(u -> u.kind.isSoldier() && u.kind.canJoin() && u.task == Task.IDLE)
                .filter(u -> Works.gap(site, u.x, u.y) <= CALL && Works.gap(site, u.x, u.y) > THERE)
                .sorted(Comparator.comparingDouble(u -> Works.gap(site, u.x, u.y))).map(u -> u.id).toList();
        if (group.isEmpty()) return Reply.no("No soldier is free to come.");
        return realm.execute(lord.id, new Order.March(group, site.centreX(), site.centreY() + site.structure.size));
    }
}
