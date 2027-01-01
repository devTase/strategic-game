package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** What the powers of the black tower do for the town on the throne. */
final class Boons {
    private static final double TOWN = 28;
    private static final double TOWER = 16;
    private static final int TARGETS = 12;
    private static final int DAMAGE = 90;
    private static final List<Kind> PACT = List.of(Kind.GOREHORN, Kind.GOREHORN, Kind.GOREHORN, Kind.IMP, Kind.IMP, Kind.IMP, Kind.EMBERWING, Kind.EMBERWING);
    static final double BLESSING = .4;
    /** A rival uses the fire for so many enemies or more. */
    private static final int WORTH = 5;
    /** The fire comes from so high. The page needs only a place behind the target. */
    private static final double SKY = 7;

    private final Realm realm;

    Boons(Realm realm) {
        this.realm = realm;
    }

    /** One time each second. */
    void advance() {
        if (realm.throne.calledUntil > 0 && realm.ticks() >= realm.throne.calledUntil) dismiss();
    }

    /** The throne has a new town or none. */
    void end() {
        dismiss();
        realm.throne.blessedUntil = 0;
    }

    private void dismiss() {
        realm.throne.calledUntil = 0;
        for (int id : realm.throne.called) if (realm.units.get(id) != null) realm.remove(realm.units.get(id));
        realm.throne.called.clear();
    }

    /** What the blessing adds to a hero of this town. */
    double blessing(Lord lord) {
        return realm.throne != null && realm.throne.holder == lord.id && realm.throne.blessedUntil > realm.ticks() ? BLESSING : 0;
    }

    Reply use(Lord lord) {
        Boon boon = realm.throne.boon;
        if (boon == null) return Reply.no("Choose a power of the tower first.");
        if (realm.throne.boonAt > realm.ticks()) return Reply.no("The tower still rests.");
        boolean isDone = switch (boon) {
            case FIRE -> burn(lord);
            case PACT -> call(lord);
            case BLESSING -> bless(lord);
        };
        if (!isDone) return Reply.no(boon.nobody + ".");
        realm.throne.boonAt = realm.ticks() + boon.rest;
        return Reply.OK;
    }

    /** True if a town that thinks would use the power now. */
    boolean isWorth(Lord lord) {
        return switch (realm.throne.boon) {
            case FIRE -> targets(lord).size() >= WORTH;
            case PACT -> realm.throne.called.isEmpty() && targets(lord).size() >= WORTH;
            case BLESSING -> heroes(lord).stream().anyMatch(u -> u.task == Task.FIGHT);
        };
    }

    private List<Unit> targets(Lord lord) {
        List<Unit> near = atTown(lord);
        return near.isEmpty() ? enemies(lord.id, realm.throne.x, realm.throne.y, TOWER) : near;
    }

    private List<Unit> atTown(Lord lord) {
        Site home = realm.centre(lord.id);
        return home == null ? List.of() : enemies(lord.id, home.centreX(), home.centreY(), TOWN);
    }

    /** Only enemies that the town sees, the nearest ones first. */
    private List<Unit> enemies(int owner, double x, double y, double range) {
        return realm.census.near(x, y, range).stream()
                .filter(u -> u.kind != Kind.DEER && !Foes.areApart(owner, null, u) && realm.isEnemy(owner, u.owner) && realm.isVisible(owner, u.x, u.y) && !realm.isWarded(owner, u.x, u.y))
                .sorted(Comparator.comparingDouble(u -> Math.hypot(u.x - x, u.y - y))).limit(TARGETS).toList();
    }

    private boolean burn(Lord lord) {
        List<Unit> targets = targets(lord);
        for (Unit unit : targets) {
            realm.shots.add(new Realm.Shot(realm.ticks(), unit.x - SKY, unit.y - SKY, unit.x, unit.y, null, Structure.BLACK_TOWER));
            realm.battle().hit(unit, DAMAGE, null, lord.id, realm.throne.site);
        }
        return !targets.isEmpty();
    }

    private boolean call(Lord lord) {
        if (!realm.throne.called.isEmpty()) return false;
        Site home = realm.centre(lord.id);
        boolean isAtTown = home != null && !atTown(lord).isEmpty();
        double x = isAtTown ? home.centreX() : realm.throne.x;
        double y = isAtTown ? home.y + home.structure.size + 2 : realm.throne.doorY();
        List<Unit> demons = new ArrayList<>();
        for (Kind kind : PACT) {
            int tile = realm.freeTile((int) x + realm.throne.luck.nextInt(5) - 2, (int) y + realm.throne.luck.nextInt(3));
            demons.add(realm.add(lord.id, kind, tile % realm.size + .5, Math.floorDiv(tile, realm.size) + .5));
        }
        demons.forEach(u -> realm.throne.called.add(u.id));
        realm.throne.calledUntil = realm.ticks() + Boon.PACT.ticks;
        return true;
    }

    private List<Unit> heroes(Lord lord) {
        return realm.census.units(lord.id).stream().filter(u -> u.owner == lord.id && u.hero != null).toList();
    }

    private boolean bless(Lord lord) {
        List<Unit> heroes = heroes(lord);
        if (heroes.isEmpty()) return false;
        for (Unit unit : heroes) {
            unit.hp = unit.maxHp();
            unit.hero.powerAt = 0;
        }
        realm.throne.blessedUntil = realm.ticks() + Boon.BLESSING.ticks;
        return true;
    }
}
