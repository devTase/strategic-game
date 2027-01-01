package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Where a ship leaves for the unknown sea and comes home: who can go, and how the people and the galleon leave the map and return. */
final class Harbour {
    private static final Age AGE = Age.CASTLES;
    private static final int SOLDIERS = 5;
    private static final int PEOPLE = 100;
    /** What the harbour master wants for his ship. */
    static final Price RENT = Price.only(Stuff.GOLD, 400);
    private static final double DOCK_RANGE = 6;
    /** How near to a dock the people of a squad are at home. */
    private static final double QUAY = 16;
    /** No sea in this distance from the town center: no place for a dock. */
    private static final int COAST = 60;

    private final Realm realm;
    private final Lord lord;
    private final Atlas atlas;

    Harbour(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        atlas = lord.atlas;
    }

    // --- Who can leave

    /** Null if an own galleon can leave now, or the reason why not. */
    String obstacle() {
        String closed = closed();
        if (closed != null) return closed;
        if (!hasDock()) return "Build a dock first.";
        return galleon() == null ? "Bring an empty galleon to your dock first." : null;
    }

    /** Null if the ship of the harbour master can leave now, or the reason why not. It needs no dock in a town without a coast. */
    String obstacleToRent() {
        String closed = closed();
        if (closed != null) return closed;
        if (!hasDock() && hasCoast()) return "Build a dock first.";
        return lord.canPay(RENT) ? null : lord.missing(RENT);
    }

    /** Why no ship at all can leave now, or null. */
    private String closed() {
        if (lord.age.compareTo(AGE) < 0) return "You need the " + AGE.label + ".";
        return atlas.expedition == null ? null : "Your ship is at sea already.";
    }

    private boolean hasDock() {
        return docks().findFirst().isPresent();
    }

    private Stream<Site> docks() {
        return realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == Structure.DOCK);
    }

    private boolean hasCoast() {
        Site home = realm.centre(lord.id);
        for (int y = home.y - COAST; y <= home.y + COAST; y++) {
            for (int x = home.x - COAST; x <= home.x + COAST; x++) if (realm.isInside(x, y) && realm.terrain(x, y) == Terrain.SEA) return true;
        }
        return false;
    }

    /** The healthiest own galleon at a dock without people on board, or null. */
    Unit galleon() {
        List<Site> docks = docks().toList();
        return realm.census.units(lord.id).stream().filter(u -> u.owner == lord.id && u.kind == Kind.GALLEON && (u.crew == null || u.crew.people.isEmpty()))
                .filter(u -> docks.stream().anyMatch(s -> Realm.gap(u, s.x, s.y, s.structure.size) <= DOCK_RANGE))
                .max(Comparator.<Unit>comparingInt(u -> u.hp).thenComparing(u -> -u.id)).orElse(null);
    }

    /** Null if this squad can go to sea, or the reason why not. */
    String obstacle(Squad squad) {
        String away = new Muster(realm, lord).away(squad);
        if (away != null) return away;
        List<Unit> people = realm.quests.units(lord, squad.number);
        if (people.isEmpty()) return "Nobody is in this squad.";
        if (Quests.leader(people) == null) return "A hero must lead the squad.";
        if (people.stream().filter(u -> u.hero == null).count() < SOLDIERS) return "Take at least " + SOLDIERS + " soldiers.";
        if (people.size() > PEOPLE) return "The ship has room for " + PEOPLE + " people.";
        if (people.stream().anyMatch(u -> u.task == Task.FIGHT)) return "This squad fights now.";
        return realm.quests.isHome(lord, afar(people)) ? null : "Bring the squad to your town first.";
    }

    /** The people who are not at a dock. A squad comes home there, so it can sail again at once. */
    private List<Unit> afar(List<Unit> people) {
        List<Site> docks = docks().toList();
        List<Unit> aboard = realm.voyages.aboard(lord.id);
        return people.stream().filter(u -> aboard.contains(u) || docks.stream().noneMatch(d -> Math.hypot(d.centreX() - u.x, d.centreY() - u.y) <= QUAY)).toList();
    }

    /** The food for so many barrels. */
    Price food(int barrels) {
        return Price.only(Stuff.FOOD, Cargo.BARREL * (atlas.isFriend(Tribe.SNAILHERDS) ? barrels - 1 : barrels));
    }

    // --- The ship leaves and comes home

    /** The ship and its people leave the map. */
    void board(Squad squad, Unit ship, int barrels) {
        List<Unit> people = new ArrayList<>(realm.quests.units(lord, squad.number));
        double hull = ship == null ? 1 : (double) ship.hp / ship.maxHp();
        atlas.expedition = new Expedition(++atlas.expeditions, squad.number, people, ship, hull, barrels);
        for (Unit unit : people) {
            leave(unit);
            if (unit.hero != null) unit.hero.unit = Hero.AWAY;
        }
        if (ship != null) leave(ship);
    }

    private void leave(Unit unit) {
        unit.rest();
        unit.job = 0;
        realm.units.remove(unit.id);
        realm.census.remove(unit);
    }

    /** The ship is back: its people and its load go to the town. */
    void land(Expedition ship) {
        Site dock = docks().findFirst().orElse(null);
        Site centre = realm.centre(lord.id);
        Site home = dock == null || ship.ship == null ? centre : dock;
        realm.welcome(home, ship.people);
        if (ship.ship != null) anchor(ship, dock == null ? centre : dock);
        new Cargo(realm, lord).unload(home);
        atlas.expedition = null;
        atlas.tell(Report.Type.HOME, "Back from the unknown sea", "", null, List.of());
        lord.tell(ship.isLost ? Notice.Tone.ALARM : Notice.Tone.GOOD, "Squad " + ship.squad + " is back from the unknown sea.", home.centreX(), home.centreY());
    }

    /** The galleon is beside its dock again, or at the nearest coast of a town without one. */
    private void anchor(Expedition ship, Site place) {
        int tile = shore((int) place.centreX(), (int) place.centreY());
        int row = tile / realm.size;
        Unit unit = realm.add(lord.id, Kind.GALLEON, tile % realm.size + .5, row + .5);
        unit.hp = Math.max(1, (int) Math.round(ship.hull * unit.maxHp()));
        // Another ship can be at this place.
        realm.send(List.of(unit), unit.x, unit.y);
    }

    /** The nearest deep water, or the nearest river if there is none near the town. */
    private int shore(int x, int y) {
        for (int far = 0; far <= COAST; far++) {
            for (int ty = y - far; ty <= y + far; ty++) {
                for (int tx = x - far; tx <= x + far; tx++) {
                    if (Math.max(Math.abs(tx - x), Math.abs(ty - y)) == far && realm.isWater(tx, ty) && realm.terrain(tx, ty) == Terrain.SEA) return ty * realm.size + tx;
                }
            }
        }
        return realm.freeTile(x, y, true);
    }
}
