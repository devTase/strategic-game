package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Walls, gates and their materials, and what enemies do with them. */
class WallTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(7);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply order(Order order) {
        return realm.execute(P, order);
    }

    /** Open ground without trees and animals, so only the walls count. The town center is in the middle of it. */
    private void plain() {
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        for (Node node : List.copyOf(realm.nodes.values())) if (Math.hypot(node.x - centre.x, node.y - centre.y) < 26) realm.remove(node);
        for (int y = 0; y < realm.size; y++) {
            for (int x = 0; x < realm.size; x++) {
                if (Math.hypot(x - centre.x, y - centre.y) >= 26) continue;
                realm.land[y * realm.size + x] = Terrain.GRASS;
                lord.explored[y * realm.size + x] = true;
            }
        }
        for (Stuff stuff : Stuff.values()) lord.stock[stuff.ordinal()] = 5000;
    }

    private List<Integer> villagers() {
        return realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).map(u -> u.id).toList();
    }

    private List<Site> walls() {
        return realm.sites.values().stream().filter(s -> s.structure.isBarrier()).toList();
    }

    /** A closed wall around the town center. */
    private void ring(int distance) {
        int x0 = centre.x - distance;
        int y0 = centre.y - distance;
        int x1 = centre.x + 3 + distance;
        int y1 = centre.y + 3 + distance;
        for (int[][] side : new int[][][]{{{x0, y0}, {x1, y0}}, {{x1, y0}, {x1, y1}}, {{x1, y1}, {x0, y1}}, {{x0, y1}, {x0, y0}}}) {
            for (int[] tile : Orders.line(side[0][0], side[0][1], side[1][0], side[1][1])) {
                if (realm.siteAt(tile[0], tile[1]) == null) realm.raise(P, Structure.WALL, tile[0], tile[1]);
            }
        }
    }

    private Unit enemy(Kind kind, double distance) {
        return realm.add(Realm.WILD, kind, centre.centreX() + distance, centre.centreY());
    }

    private boolean isInRing(Unit unit, int distance) {
        return unit.x > centre.x - distance && unit.y > centre.y - distance && unit.x < centre.x + 3 + distance && unit.y < centre.y + 3 + distance;
    }

    @Test
    void oneOrderBuildsACompleteLineFromTowerToTower() {
        plain();
        Site from = realm.raise(P, Structure.WATCH_TOWER, centre.x - 6, centre.y - 6);
        Site to = realm.raise(P, Structure.WATCH_TOWER, centre.x + 9, centre.y - 9);
        double wood = lord.stock[Stuff.WOOD.ordinal()];
        assertTrue(order(new Order.Wall(villagers(), from.x, from.y, to.x, to.y)).ok());
        // 16 tiles, and the towers have two of them.
        assertEquals(14, walls().size());
        assertEquals(wood - 14 * 4, lord.stock[Stuff.WOOD.ordinal()]);
        run(1500);
        assertTrue(walls().stream().allMatch(s -> s.isReady && s.hp == 300));
        assertEquals(1, lord.notices.stream().filter(n -> n.text().equals("Palisade complete.")).count(), "one notice for the complete wall");
        assertTrue(realm.units.values().stream().filter(u -> u.owner == P).allMatch(u -> realm.isOpen(u.tileX(), u.tileY())), "nobody stands in the wall");
    }

    @Test
    void aWallThatIsRefusedChangesNothing() {
        plain();
        int x = centre.x - 8;
        int y = centre.y - 8;
        assertFalse(order(new Order.Wall(List.of(), x, y, x + 5, y)).ok());
        assertFalse(order(new Order.Wall(villagers(), x, y, -4, y)).ok());
        assertFalse(order(new Order.Wall(villagers(), 0, 0, realm.size - 1, 0)).ok(), "too long");
        assertFalse(order(new Order.Wall(villagers(), centre.x, centre.y, centre.x + 1, centre.y)).ok(), "the town center is there");
        lord.stock[Stuff.WOOD.ordinal()] = 23;
        assertEquals("You need 1 more wood.", order(new Order.Wall(villagers(), x, y, x + 5, y)).text());
        assertEquals(23, lord.stock[Stuff.WOOD.ordinal()]);
        assertTrue(walls().isEmpty());
    }

    @Test
    void aWallGoesAroundWhatStandsThere() {
        plain();
        int x = centre.x - 8;
        int y = centre.y - 8;
        realm.grow(Growth.TREE, x + 2, y);
        realm.raise(P, Structure.WALL, x + 4, y);
        assertTrue(order(new Order.Wall(villagers(), x, y, x + 6, y)).ok());
        assertEquals(6, walls().size());
        assertNull(realm.siteAt(x + 2, y));
    }

    @Test
    void nobodyWalksThroughACornerOfAWall() {
        plain();
        ring(5);
        // The pieces of this corner touch only with their corners.
        realm.remove(realm.siteAt(centre.x + 8, centre.y - 5));
        realm.raise(P, Structure.WALL, centre.x + 9, centre.y - 4);
        realm.raise(P, Structure.WALL, centre.x + 8, centre.y - 6);
        realm.raise(P, Structure.WALL, centre.x + 9, centre.y - 6);
        realm.remove(realm.siteAt(centre.x + 8, centre.y - 6));
        realm.remove(realm.siteAt(centre.x + 9, centre.y - 6));
        Unit inside = realm.add(P, Kind.SPEARMAN, centre.x - 1.5, centre.y - 1.5);
        assertTrue(order(new Order.Move(List.of(inside.id), centre.x + 20, centre.y + 1)).ok());
        for (int i = 0; i < 400; i++) {
            realm.advance();
            assertTrue(isInRing(inside, 5));
            assertTrue(realm.isOpen(inside.tileX(), inside.tileY()));
        }
    }

    @Test
    void aGateOpensOnlyForItsOwnPeople() {
        plain();
        ring(6);
        int x = centre.x + 3 + 6;
        int y = centre.y + 1;
        assertTrue(order(new Order.Build(villagers(), Structure.GATE, x, y)).ok(), "a gate takes the place of a piece");
        run(900);
        Site gate = realm.siteAt(x, y);
        assertTrue(gate.structure == Structure.GATE && gate.isReady);
        assertTrue(realm.isOpen(x, y, P));
        assertFalse(realm.isOpen(x, y, 1));
        assertFalse(realm.isOpen(x, y, Realm.WILD));
        Unit soldier = realm.add(P, Kind.SPEARMAN, centre.x - 1.5, centre.y - 1.5);
        order(new Order.Move(List.of(soldier.id), x + 5, y));
        run(400);
        assertEquals(x + 5, soldier.tileX(), "it walked out through the gate");
    }

    @Test
    void anEnemyBreaksTheWallThatClosesItsWay() {
        plain();
        ring(5);
        Unit bandit = enemy(Kind.BANDIT, 11);
        Unit target = realm.add(P, Kind.SPEARMAN, centre.x + 5.5, centre.y + 1.5);
        target.hp = 100_000;
        bandit.hp = 100_000;
        bandit.task = Task.FIGHT;
        bandit.target = target.id;
        run(60);
        Site wall = realm.sites.get(bandit.target);
        assertNotNull(wall);
        assertEquals(Structure.WALL, wall.structure);
        assertEquals(target.id, bandit.quarry);
        int count = walls().size();
        for (int i = 0; i < 6000 && walls().size() == count; i++) realm.advance();
        assertEquals(count - 1, walls().size(), "one piece fell, and not the next ones too");
        run(100);
        assertEquals(count - 1, walls().size());
        assertTrue(isInRing(bandit, 6) && bandit.target == target.id);
    }

    @Test
    void anEnemyUsesAnOpenWayIfThereIsOne() {
        plain();
        ring(5);
        realm.remove(realm.siteAt(centre.x + 8, centre.y + 5));
        Unit bandit = enemy(Kind.BANDIT, 11);
        Unit target = realm.add(P, Kind.SPEARMAN, centre.x + 5.5, centre.y + 1.5);
        target.hp = bandit.hp = 100_000;
        bandit.task = Task.FIGHT;
        bandit.target = target.id;
        int count = walls().size();
        run(250);
        assertTrue(isInRing(bandit, 5));
        assertEquals(count, walls().size());
    }

    @Test
    void anArmyOnTheMarchBreaksAWallAndGoesOn() {
        Realm land = new Realm(5, Realm.SIZE, 1, Level.EASY);
        Site town = land.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
        land.units.values().removeIf(u -> u.owner != 1);
        for (int[] tile : Orders.line(town.x - 5, town.y - 5, town.x + 8, town.y - 5)) land.raise(P, Structure.WALL, tile[0], tile[1]);
        for (int[] tile : Orders.line(town.x + 8, town.y - 4, town.x + 8, town.y + 8)) land.raise(P, Structure.WALL, tile[0], tile[1]);
        for (int[] tile : Orders.line(town.x + 7, town.y + 8, town.x - 5, town.y + 8)) land.raise(P, Structure.WALL, tile[0], tile[1]);
        for (int[] tile : Orders.line(town.x - 5, town.y + 7, town.x - 5, town.y - 4)) land.raise(P, Structure.WALL, tile[0], tile[1]);
        List<Integer> army = new ArrayList<>();
        int door = land.freeTile(town.x + 13, town.y + 2);
        for (int i = 0; i < 8; i++) {
            Unit unit = land.add(1, Kind.SPEARMAN, door % land.size + .5, door / land.size + .5);
            unit.hp = 100_000;
            army.add(unit.id);
        }
        land.rivals.clear();
        assertTrue(land.execute(1, new Order.March(army, town.x + 1, town.y + 5)).ok());
        for (int i = 0; i < 3000; i++) land.advance();
        long inside = army.stream().map(land.units::get).filter(u -> u.x > town.x - 5 && u.x < town.x + 8 && u.y > town.y - 5 && u.y < town.y + 8).count();
        assertTrue(inside >= 6, inside + " are inside");
    }

    @Test
    void aNewAgeGivesTheWallsABetterMaterial() {
        plain();
        Site wall = realm.raise(P, Structure.WALL, centre.x - 6, centre.y);
        Site tower = realm.raise(P, Structure.WATCH_TOWER, centre.x - 6, centre.y + 1);
        assertEquals(300, wall.hp);
        assertEquals(350, tower.hp);
        wall.hp = 150;
        lord.age = Age.CASTLES;
        wall.improve(lord.age);
        tower.improve(lord.age);
        assertEquals(700, wall.hp, "half of its health is still missing");
        assertEquals(800, tower.hp);
        assertEquals("Stone Wall", wall.structure.label(lord.age));
        assertEquals(new Price(0, 0, 0, 5), wall.structure.price(lord.age));
        for (Age age : Age.values()) assertTrue(Structure.WALL.hp(age) >= Structure.WALL.hp(Age.DARK) && Structure.GATE.hp(age) > Structure.WALL.hp(age));
    }

    @Test
    void theNextAgeImprovesAllWallsOfTheTown() {
        plain();
        Site wall = realm.raise(P, Structure.WALL, centre.x - 6, centre.y);
        realm.raise(P, Structure.BARRACKS, centre.x - 9, centre.y + 5);
        realm.raise(P, Structure.HERO_HALL, centre.x - 9, centre.y + 9);
        realm.raise(P, Structure.MILL, centre.x + 9, centre.y + 9);
        centre.level = Upgrades.last(Age.DARK);
        assertTrue(order(new Order.Advance(centre.id)).ok());
        run(Age.FEUDAL.ticks + 20);
        assertEquals(Age.FEUDAL, lord.age);
        assertEquals(600, wall.hp);
    }

    @Test
    void anOldPriceComesBackWhenAPieceIsCancelled() {
        plain();
        assertTrue(order(new Order.Build(villagers(), Structure.WATCH_TOWER, centre.x - 6, centre.y)).ok());
        Site tower = realm.siteAt(centre.x - 6, centre.y);
        lord.age = Age.FEUDAL;
        double stone = lord.stock[Stuff.STONE.ordinal()];
        assertTrue(order(new Order.Remove(tower.id)).ok());
        assertEquals(stone + 25, lord.stock[Stuff.STONE.ordinal()], "not the price of the better tower");
    }

    @Test
    void wallsDoNotCountForTheNextAge() {
        for (Age age : Age.values()) assertTrue(age.landmarks().stream().noneMatch(Structure::isBarrier));
        assertTrue(Age.FEUDAL.landmarks().contains(Structure.WATCH_TOWER));
        assertFalse(Age.DARK.landmarks().contains(Structure.WATCH_TOWER));
    }

    @Test
    void thePlayerSeesTheOtherTownsButNotTheirPeople() {
        Realm land = new Realm(5, Realm.SIZE, 3, Level.NORMAL);
        Lord player = land.lords.getFirst();
        for (int i = 0; i < 4000; i++) land.advance();
        for (Site site : land.sites.values()) if (site.owner > 0) assertTrue(land.knows(player, site), site.structure + " of " + site.owner);
        Site town = land.sites.values().stream().filter(s -> s.owner == 2 && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
        assertTrue(player.explored[town.y * land.size + town.x + 8]);
        assertFalse(land.isVisible(P, town.x, town.y));
        List<?> units = (List<?>) RealmView.state(land, P, 0).get("units");
        for (Object unit : units) assertNotEquals(2, ((List<?>) unit).get(1));
        // The rivals must find the others with their own people.
        assertTrue(land.sites.values().stream().filter(s -> s.owner == P).noneMatch(s -> land.knows(land.lords.get(2), s)));
        List<?> sites = (List<?>) RealmView.state(land, P, 0).get("sites");
        assertTrue(sites.stream().anyMatch(s -> Integer.valueOf(2).equals(((Map<?, ?>) s).get("owner"))));
    }
}
