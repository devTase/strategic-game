package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Soldiers and heroes on ships: how they go in at a coast, how they go out at a different one, and what occurs if the ship sinks. */
final class Voyages {
    /** Who is this near to the ship goes in. */
    private static final double REACH = 2;
    /** People walk to a coast that is not farther from the ship than this. If there is none, the ship comes to them. */
    private static final int NEAR = 15;
    /** The way to such a coast is not longer than this many times the distance to the ship. */
    private static final int DETOUR = 2;
    /** One search finds everybody in this distance from the coast. */
    private static final int WAY = 250;
    /** The searches for a coast near the ship that these people can reach. */
    private static final int TRIES = 4;
    /** The people wait and spread in this distance from the coast. */
    private static final int BEACH = 14;

    private final Realm realm;

    Voyages(Realm realm) {
        this.realm = realm;
    }

    // --- Who is away

    /** The ships of a town with people inside. */
    List<Unit> ships(int owner) {
        List<Unit> ships = new ArrayList<>();
        for (Unit unit : realm.census.units(owner)) if (unit.crew != null && !unit.crew.people.isEmpty()) ships.add(unit);
        return ships;
    }

    /** Who is on a ship of a town, on the map or in the unknown sea. */
    List<Unit> aboard(int owner) {
        List<Unit> people = new ArrayList<>();
        for (Unit ship : ships(owner)) people.addAll(ship.crew.people);
        if (owner >= 0) people.addAll(realm.lords.get(owner).atlas.people());
        return people;
    }

    /** Everybody of a town who is on a mission, in a dungeon or on a ship, and the ship in the unknown sea. */
    List<Unit> away(int owner) {
        List<Unit> people = aboard(owner);
        if (owner < 0) return people;
        Lord lord = realm.lords.get(owner);
        for (Squad squad : lord.squads) if (squad.journey != null) people.addAll(squad.journey.people());
        if (lord.delve != null) people.addAll(lord.delve.people);
        people.addAll(lord.atlas.ship());
        return people;
    }

    /** A squad on the map and on ships. */
    List<Unit> squad(Lord lord, int number) {
        List<Unit> people = new ArrayList<>(realm.quests.units(lord, number));
        for (Unit unit : aboard(lord.id)) if (unit.squad == number) people.add(unit);
        return people;
    }

    // --- The orders

    Reply execute(Lord lord, Order.Voyage order) {
        return switch (order) {
            case Order.Board o -> board(lord, o);
            case Order.Land o -> land(lord, o);
            case Order.Unload o -> unload(lord, o);
        };
    }

    private Unit ownShip(Lord lord, int id) {
        Unit ship = realm.units.get(id);
        return ship != null && ship.owner == lord.id && ship.kind.places() > 0 ? ship : null;
    }

    private Reply board(Lord lord, Order.Board o) {
        Unit ship = ownShip(lord, o.ship());
        if (ship == null) return Reply.no("Only your own galleons take people on board.");
        List<Unit> group = o.units().stream().distinct().map(realm.units::get).filter(Objects::nonNull).filter(u -> u.owner == lord.id && u.kind.canJoin()).toList();
        if (group.isEmpty()) return Reply.no("Only soldiers and heroes go on board.");
        int free = ship.kind.places() - (ship.crew == null ? 0 : ship.crew.people.size());
        if (free <= 0) return Reply.no("This galleon is full: " + ship.kind.places() + " people are on board.");
        // Who is on the way already keeps the place.
        List<Unit> all = new ArrayList<>(coming(ship));
        group.stream().filter(u -> !all.contains(u)).sorted(Comparator.comparingDouble(u -> Math.hypot(u.x - ship.x, u.y - ship.y))).forEach(all::add);
        if (!meet(ship, all.subList(0, Math.min(free, all.size())))) return Reply.no("There is no way to this galleon.");
        if (all.size() > free) lord.tell(Notice.Tone.NEWS, "The galleon has no room for " + (all.size() - free) + " of them.", ship.x, ship.y);
        return Reply.OK;
    }

    private Reply land(Lord lord, Order.Land o) {
        List<Unit> ships = o.ships().stream().distinct().map(id -> ownShip(lord, id)).filter(Objects::nonNull).filter(s -> s.crew != null && !s.crew.people.isEmpty()).toList();
        if (ships.isEmpty()) return Reply.no("Nobody is on board.");
        int x = (int) o.x();
        int y = (int) o.y();
        if (!realm.isInside(x, y)) return Reply.no("That is outside the map.");
        if (realm.isWater(x, y)) return realm.execute(lord.id, new Order.Move(o.ships(), o.x(), o.y()));
        boolean isStarted = false;
        for (Unit ship : ships) isStarted |= land(ship, o.x(), o.y(), List.of());
        return isStarted ? Reply.OK : Reply.no("The galleon finds no coast near this place.");
    }

    private Reply unload(Lord lord, Order.Unload o) {
        Unit ship = ownShip(lord, o.ship());
        boolean isThere = ship != null && ship.crew != null && ship.crew.people.stream().anyMatch(u -> o.people().isEmpty() || o.people().contains(u.id));
        if (!isThere) return Reply.no("Nobody is on board.");
        return land(ship, -1, -1, List.copyOf(o.people())) ? Reply.OK : Reply.no("There is no coast near this galleon.");
    }

    /** Sends a ship to the coast near a place, or to the nearest one if x is negative. False if there is none. */
    private boolean land(Unit ship, double x, double y, List<Integer> leaving) {
        Shores shores = new Shores(realm, ship);
        Shores.Pier pier = x < 0 ? shores.nearest() : shores.beside((int) x, (int) y);
        int[] way = pier == null ? null : shores.way(pier.berth());
        if (way == null) return false;
        ship.crew.land(pier);
        ship.crew.aimX = x;
        ship.crew.aimY = y;
        ship.crew.leaving = leaving;
        start(ship, way);
        return true;
    }

    private static void start(Unit unit, int[] way) {
        unit.rest();
        unit.job = 0;
        unit.task = Task.ENTER;
        unit.way = way;
    }

    // --- The meeting at the coast

    /** Who is on the way to this ship. */
    List<Unit> coming(Unit ship) {
        return realm.census.units(ship.owner).stream().filter(u -> u.task == Task.ENTER && u.target == ship.id).toList();
    }

    /** Sends a ship and people to the same coast. False if they cannot meet, and then nothing changes. */
    private boolean meet(Unit ship, List<Unit> group) {
        Shores shores = new Shores(realm, ship);
        List<Flood> failed = new ArrayList<>();
        Shores.Pier pier = shores.near(NEAR, p -> isGood(p.shore(), ship, group, failed));
        if (pier == null) pier = shores.walk(tileOf(group.getFirst()));
        int[] way = pier == null ? null : shores.way(pier.berth());
        if (way == null) return false;
        if (ship.crew == null) ship.crew = new Crew();
        ship.crew.meet(pier);
        ship.crew.isThere = tileOf(ship) == pier.berth();
        start(ship, way);
        call(ship, group);
        return true;
    }

    /** True if at least half of the group can walk to this coast without a long way around. Each part of the land gets only one search. */
    private boolean isGood(int shore, Unit ship, List<Unit> group, List<Flood> failed) {
        if (failed.size() == TRIES || failed.stream().anyMatch(f -> f.has(shore))) return false;
        Flood land = search(shore, group);
        if (2 * group.stream().filter(u -> isDirect(land, u, ship)).count() >= group.size()) return true;
        failed.add(land);
        return false;
    }

    private boolean isDirect(Flood land, Unit unit, Unit ship) {
        int door = door(land, unit);
        return door >= 0 && land.back(door).length <= DETOUR * Math.hypot(unit.x - ship.x, unit.y - ship.y) + NEAR;
    }

    private int column(int tile) {
        return tile % realm.size;
    }

    private int row(int tile) {
        return tile / realm.size;
    }

    private int tileOf(Unit unit) {
        return unit.tileY() * realm.size + unit.tileX();
    }

    /** All ways to a coast, until everybody of the group has one. */
    private Flood search(int shore, List<Unit> group) {
        int owner = group.getFirst().owner;
        Flood land = new Flood(realm.size, shore, WAY, (x, y) -> realm.isOpen(x, y, owner));
        Set<Integer> wanted = new HashSet<>();
        for (Unit unit : group) wanted.add(tileOf(unit));
        for (int tile = land.next(); tile >= 0; tile = land.next()) {
            wanted.remove(tile);
            if (wanted.isEmpty()) break;
        }
        return land;
    }

    /** The tile where a unit starts its way: its own one, or one beside it if it stands on closed ground. -1 if there is none. */
    private int door(Flood land, Unit unit) {
        if (land.has(tileOf(unit))) return tileOf(unit);
        for (int[] side : Flood.SIDES) {
            int tile = (unit.tileY() + side[1]) * realm.size + unit.tileX() + side[0];
            if (land.has(tile)) return tile;
        }
        return -1;
    }

    /** Sends people to the ship if it is there. If not, each one waits on a different tile at the coast. */
    private void call(Unit ship, List<Unit> group) {
        int shore = ship.crew.shore;
        Flood land = search(shore, group);
        List<Integer> places = ship.crew.isThere ? List.of(shore) : places(land, group.size(), ship.owner);
        for (int i = 0; i < group.size(); i++) {
            Unit unit = group.get(i);
            int door = door(land, unit);
            if (door < 0) {
                unit.rest();
                continue;
            }
            int[] way = land.between(door, places.get(i % places.size()));
            start(unit, realm.paths.onLand(way, unit.x, unit.y, unit.owner));
            unit.target = ship.id;
        }
    }

    /** Tiles near the start of a search where nobody of this town stands. There is always one. */
    private List<Integer> places(Flood land, int wanted, int owner) {
        int start = land.tile(0);
        Set<Integer> used = new HashSet<>();
        for (Unit unit : realm.census.near(column(start), row(start), BEACH)) if (unit.owner == owner && unit.task == Task.IDLE) used.add(tileOf(unit));
        List<Integer> places = new ArrayList<>();
        for (int i = 0; places.size() < wanted && land.atLeast(i + 1).count() > i; i++) {
            int tile = land.tile(i);
            boolean isNear = Math.max(Math.abs(column(tile) - column(start)), Math.abs(row(tile) - row(start))) <= BEACH;
            if (isNear && !used.contains(tile)) places.add(tile);
        }
        return places.isEmpty() ? List.of(start) : places;
    }

    // --- Each tick

    /** Moves somebody who goes to a ship, or a ship that goes to people or brings them to the land. False for all others. */
    boolean advance(Unit unit) {
        if (unit.kind.places() > 0) {
            sail(unit);
            return true;
        }
        Unit ship = realm.units.get(unit.target);
        if (ship == null || ship.kind.places() == 0) return false;
        boolean isFull = ship.crew == null || ship.crew.people.size() >= ship.kind.places();
        if (!isFull && Math.hypot(ship.x - unit.x, ship.y - unit.y) <= REACH) goIn(unit, ship);
        else if (isFull || ship.task != Task.ENTER || ship.crew.isLanding) unit.rest();
        else if (unit.way != null) realm.walk(unit);
        // Somebody who was sick or stood on the ice has no way any more.
        else if (ship.crew.isThere) call(ship, coming(ship).stream().filter(u -> u.way == null).toList());
        return true;
    }

    private void goIn(Unit unit, Unit ship) {
        unit.rest();
        unit.job = 0;
        unit.wait = 0;
        realm.units.remove(unit.id);
        realm.census.remove(unit);
        if (unit.hero != null) unit.hero.unit = Hero.AWAY;
        ship.crew.people.add(unit);
    }

    private void sail(Unit ship) {
        Crew crew = ship.crew;
        if (crew == null) {
            ship.rest();
            return;
        }
        if (ship.way != null && !realm.walk(ship)) return;
        List<Unit> coming = crew.isLanding ? List.of() : coming(ship);
        if (tileOf(ship) != crew.berth || !realm.isOpen(column(crew.shore), row(crew.shore), ship.owner)) again(ship, coming);
        else if (crew.isLanding) {
            goOut(crew, crew.out(), crew.shore);
            ship.rest();
        } else if (coming.isEmpty()) ship.rest();
        else if (!crew.isThere) {
            crew.isThere = true;
            call(ship, coming);
        }
    }

    /** The ice came or somebody built at the coast, so the ship needs a different one. */
    private void again(Unit ship, List<Unit> coming) {
        boolean hasCoast = ship.crew.isLanding ? land(ship, ship.crew.aimX, ship.crew.aimY, ship.crew.leaving) : !coming.isEmpty() && meet(ship, coming);
        if (hasCoast) return;
        ship.rest();
        if (ship.crew.isLanding) realm.lords.get(ship.owner).tell(Notice.Tone.ALARM, "A galleon finds no coast for its people.", ship.x, ship.y);
    }

    /** Puts people on a tile, and each one walks to a different tile near it. */
    private void goOut(Crew crew, List<Unit> people, int shore) {
        if (people.isEmpty()) return;
        int owner = people.getFirst().owner;
        Flood land = new Flood(realm.size, shore, BEACH, (x, y) -> realm.isOpen(x, y, owner));
        List<Integer> places = places(land, people.size(), owner);
        crew.people.removeAll(people);
        for (int i = 0; i < people.size(); i++) {
            Unit unit = people.get(i);
            int place = places.get(i % places.size());
            unit.x = column(shore) + .5;
            unit.y = row(shore) + .5;
            unit.hp = Math.min(unit.hp, unit.maxHp());
            start(unit, realm.paths.onLand(land.between(shore, place), unit.x, unit.y, owner));
            unit.task = Task.MOVE;
            unit.homeX = column(place) + .5;
            unit.homeY = row(place) + .5;
            if (unit.hero != null) unit.hero.unit = unit.id;
            realm.enlist(unit);
        }
    }

    // --- The end of a ship

    /** Half of the soldiers swim to the nearest coast with little health, and the heroes rest in the hall. */
    void sink(Unit ship) {
        List<Unit> people = List.copyOf(ship.crew.people);
        if (people.isEmpty()) return;
        List<Unit> heroes = people.stream().filter(u -> u.hero != null).toList();
        heroes.forEach(realm::tire);
        List<Unit> swimmers = ship.crew.swimmers();
        Shores.Pier pier = new Shores(realm, ship).nearest();
        int shore = pier != null ? pier.shore() : realm.freeTile(ship.tileX(), ship.tileY());
        goOut(ship.crew, swimmers, shore);
        ship.crew.people.clear();
        int soldiers = people.size() - heroes.size();
        String text = "Your galleon sinks." + (soldiers == 0 ? "" : " " + swimmers.size() + " of " + soldiers + " soldiers swim to the coast.") + words(heroes);
        realm.lords.get(ship.owner).tell(Notice.Tone.ALARM, text, column(shore) + .5, row(shore) + .5);
    }

    private static String words(List<Unit> heroes) {
        if (heroes.isEmpty()) return "";
        return heroes.size() == 1 ? " " + heroes.getFirst().hero.champion.label + " rests in the hall." : " The heroes rest in the hall.";
    }
}
