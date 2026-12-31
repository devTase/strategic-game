package org.hsh.games.aoe.realm;

import java.util.Comparator;
import java.util.List;

/**
 * How the rivals fight for the black tower. Only one of them has an army on the way at a time, and a part of its soldiers
 * stays at home. They act only with {@link Realm#execute}, and {@link Rival} leaves these soldiers alone.
 */
final class Raids {
    /** No rival goes there before this tick, as with the first attacks on towns. */
    static final int FIRST = 12_000;
    /** A town that is farther away than this does not send an army. */
    static final double REACH = 205;
    /** This part of the soldiers goes, and the others stay at home. */
    private static final double PART = .7;
    private static final int LEAST = 12;
    /** The strength for an attack on the demons, as a part of theirs. */
    private static final double NERVE = 1;
    /** An attack on the player who holds the throne comes a little sooner than one on a town. */
    private static final double AT_PLAYER = .8;
    private static final int THINK = 600;
    private static final int QUIET = 600;
    private static final double HOME = 34;
    /** They wait for each other so far from the tower, and not longer than this. */
    private static final double MUSTER = 24;
    private static final double MUSTERED = 9;
    private static final int MUSTER_TICKS = 2400;
    private static final int LAST = 6000;
    /** So few of them are left when they go home. */
    private static final double BEATEN = .3;
    /** The search for a long way is expensive, so not more people than this start in one second. */
    private static final int STARTS = 6;
    private static final int GARRISON = 14;
    private static final int POST = 6;
    private static final int POST_TICKS = 50;

    private final Realm realm;

    Raids(Realm realm) {
        this.realm = realm;
    }

    /** One time each second. */
    void advance() {
        Throne throne = realm.throne;
        if (throne.raid != null) lead(throne.raid);
        else if (realm.ticks() >= throne.raidAt && !realm.siege.isNight()) start();
        if (throne.holder <= Realm.PLAYER) return;
        guard(realm.lords.get(throne.holder));
        rule(realm.lords.get(throne.holder));
    }

    // --- Who goes

    private void start() {
        Throne throne = realm.throne;
        throne.raidAt = realm.ticks() + THINK;
        double need = throne.holder == Realm.WILD ? NERVE * realm.census.units(Realm.WILD).stream().filter(u -> u.kind.isDemon()).mapToDouble(realm.depths::strength).sum() : 0;
        Rival rival = realm.rivals.stream().filter(r -> canGo(r) && strength(army(r.id())) >= need).max(Comparator.comparingDouble(r -> strength(army(r.id())))).orElse(null);
        if (rival == null) return;
        List<Integer> people = army(rival.id()).stream().map(u -> u.id).toList();
        throne.raid = new Throne.Raid(rival.id(), realm.ticks(), people);
    }

    private boolean canGo(Rival rival) {
        Lord lord = realm.lords.get(rival.id());
        Throne throne = realm.throne;
        Site home = realm.centre(lord.id);
        if (lord.isFallen || home == null || throne.holder == lord.id || !realm.isEnemy(lord.id, throne.holder)) return false;
        if (realm.ticks() < rival.level().firstAttack || realm.ticks() - lord.lastAlarm < QUIET) return false;
        return throne.gap(home.centreX(), home.centreY()) <= REACH && army(lord.id).size() >= LEAST;
    }

    /** The soldiers who stand at home without a task, without the ones who stay there. */
    private List<Unit> army(int owner) {
        Site home = realm.centre(owner);
        List<Unit> all = realm.census.units(owner).stream().filter(u -> u.owner == owner && u.kind.isSoldier() && !u.kind.isShip() && u.kind != Kind.SCOUT && u.kind != Kind.RAM)
                .filter(u -> u.task == Task.IDLE && Math.hypot(u.x - home.centreX(), u.y - home.centreY()) < HOME).toList();
        return all.subList((int) Math.ceil(all.size() * (1 - PART)), all.size());
    }

    private double strength(List<Unit> people) {
        return people.stream().mapToDouble(realm.depths::strength).sum();
    }

    // --- On the way

    private void lead(Throne.Raid raid) {
        Throne throne = realm.throne;
        raid.people.removeIf(id -> !realm.units.containsKey(id));
        Lord lord = realm.lords.get(raid.lord);
        boolean isOver = lord.isFallen || realm.centre(raid.lord) == null || throne.holder == raid.lord || !realm.isEnemy(raid.lord, throne.holder);
        if (isOver || raid.people.size() < raid.size * BEATEN || realm.ticks() - raid.since > LAST) {
            end(raid);
            return;
        }
        if (raid.isTogether) go(raid, throne.x, throne.doorY(), POST);
        else muster(raid);
    }

    /** In front of the village, on the side of their own town. */
    private void muster(Throne.Raid raid) {
        Throne throne = realm.throne;
        Site home = realm.centre(raid.lord);
        double part = MUSTER / throne.gap(home.centreX(), home.centreY());
        int tile = realm.freeTile((int) (throne.x + (home.centreX() - throne.x) * part), (int) (throne.y + (home.centreY() - throne.y) * part));
        double x = tile % realm.size + .5;
        double y = Math.floorDiv(tile, realm.size) + .5;
        long there = raid.people.stream().map(realm.units::get).filter(u -> Math.hypot(u.x - x, u.y - y) < MUSTERED).count();
        raid.isTogether = there >= raid.people.size() * .7 || realm.ticks() - raid.since > MUSTER_TICKS && there >= raid.people.size() * .4;
        go(raid, x, y, MUSTERED);
    }

    /** Everybody without a task goes on. */
    private void go(Throne.Raid raid, double x, double y, double near) {
        List<Integer> idle = raid.people.stream().map(realm.units::get).filter(u -> u.task == Task.IDLE && u.lostUntil <= realm.ticks() && Math.hypot(u.x - x, u.y - y) > near).limit(STARTS).map(u -> u.id).toList();
        if (!idle.isEmpty()) realm.execute(raid.lord, new Order.March(idle, x, y));
    }

    /** The next one comes after a time that depends on the level of these ones. */
    private void end(Throne.Raid raid) {
        Throne throne = realm.throne;
        int pause = realm.rivals.stream().filter(r -> r.id() == raid.lord).findFirst().map(r -> r.level().ticksBetweenAttacks).orElse(THINK);
        throne.raidAt = realm.ticks() + (int) (pause * (throne.holder == Realm.PLAYER ? AT_PLAYER : 1));
        throne.raid = null;
        List<Integer> back = raid.people.stream().filter(id -> !throne.garrison.contains(id)).toList();
        sendHome(raid.lord, back);
    }

    private void sendHome(int owner, List<Integer> people) {
        Site home = realm.lords.get(owner).isFallen ? null : realm.centre(owner);
        List<Integer> left = people.stream().filter(realm.units::containsKey).toList();
        if (home != null && !left.isEmpty()) realm.execute(owner, new Order.Move(left, home.centreX(), home.y + 6.0));
    }

    // --- On the throne

    /** A rival took the tower: some of its soldiers stay there. */
    void settle(Lord lord) {
        Throne throne = realm.throne;
        if (throne.raid == null || throne.raid.lord != lord.id) return;
        List<Integer> left = throne.raid.people.stream().filter(realm.units::containsKey).toList();
        throne.garrison.addAll(left.subList(0, Math.min(GARRISON, (left.size() * 2 + 2) / 3)));
    }

    /** The guards of a throne that is lost go home. */
    void home(int owner) {
        List<Integer> people = List.copyOf(realm.throne.garrison);
        realm.throne.garrison.clear();
        if (owner > Realm.PLAYER) sendHome(owner, people);
    }

    private void guard(Lord lord) {
        Throne throne = realm.throne;
        throne.garrison.removeIf(id -> !realm.units.containsKey(id));
        if (realm.ticks() % POST_TICKS != 0) return;
        List<Integer> far = throne.garrison.stream().map(realm.units::get).filter(u -> u.task == Task.IDLE && throne.gap(u.x, u.y) > POST).map(u -> u.id).toList();
        if (!far.isEmpty()) realm.execute(lord.id, new Order.March(far, throne.x, throne.doorY()));
    }

    /** It chooses a power by chance, and uses it when it helps. */
    private void rule(Lord lord) {
        Throne throne = realm.throne;
        if (throne.boon == null) realm.execute(lord.id, new Order.ChooseBoon(Boon.values()[throne.luck.nextInt(Boon.values().length)]));
        else if (realm.ticks() >= throne.boonAt && realm.thrones.boons.isWorth(lord)) realm.execute(lord.id, new Order.UseBoon());
    }
}
