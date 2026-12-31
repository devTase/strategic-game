package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** Soldiers and heroes on a galleon. */
class VoyageTest {
    private static final int P = Realm.PLAYER;
    private static final int MOST = Kind.GALLEON.places();

    private Realm realm = new Realm(3, Realm.SIZE, 3, Level.NORMAL);
    private Lord lord = realm.lords.getFirst();
    private final int coast;
    private final Unit ship;

    @TempDir
    Path folder;

    VoyageTest() {
        realm.rivals.clear();
        for (Unit unit : List.copyOf(realm.units.values())) if (unit.owner == Realm.WILD) realm.remove(unit);
        lord.known.fill();
        Site home = realm.centre(P);
        int best = -1;
        double least = 60;
        for (int tile = 0; tile < realm.land.length; tile++) {
            double gap = Math.hypot(tile % realm.size - home.x, tile / realm.size - home.y);
            if (gap >= least || realm.sea.noDock(tile % realm.size, tile / realm.size) != null) continue;
            least = gap;
            best = tile;
        }
        coast = realm.freeTile(best % realm.size, best / realm.size);
        ship = galleon(best % realm.size, best / realm.size);
    }

    private Unit galleon(int x, int y) {
        int tile = realm.freeTile(x, y, true);
        return realm.add(P, Kind.GALLEON, tile % realm.size + .5, tile / realm.size + .5);
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply order(Order order) {
        return realm.execute(P, order);
    }

    private List<Unit> soldiers(Kind kind, int count) {
        List<Unit> group = new ArrayList<>();
        Flood land = new Flood(realm.size, coast, 20, realm::isOpen).atLeast(count);
        for (int i = 0; i < count; i++) group.add(realm.add(P, kind, land.tile(i) % realm.size + .5, land.tile(i) / realm.size + .5));
        return group;
    }

    private static List<Integer> ids(List<Unit> units) {
        return units.stream().map(u -> u.id).toList();
    }

    private Unit hero(Champion champion) {
        Hero hero = new Hero(champion);
        lord.heroes.add(hero);
        Unit unit = soldiers(Kind.HERO, 1).getFirst();
        unit.hero = hero;
        unit.hp = hero.hp();
        hero.unit = unit.id;
        return unit;
    }

    private void load(List<Unit> group) {
        Reply reply = order(new Order.Board(ids(group), ship.id));
        assertTrue(reply.ok(), reply.text());
        for (int i = 0; i < 1500 && !realm.voyages.coming(ship).isEmpty(); i++) realm.advance();
        run(20);
        assertTrue(ship.crew.people.containsAll(group), ship.crew.people.size() + " of " + group.size());
        assertEquals(Task.IDLE, ship.task);
    }

    /** A place at a far coast. */
    private int far() {
        Site other = realm.centre(2);
        return realm.freeTile(other.x - 3, other.y - 3);
    }

    private void isOnLand(List<Unit> group) {
        for (Unit unit : group) {
            assertSame(unit, realm.units.get(unit.id));
            assertTrue(realm.isOpen(unit.tileX(), unit.tileY()), unit.kind + " stands in the water");
        }
    }

    @Test
    void ahundredSoldiersSailOverTheSea() {
        List<Unit> group = soldiers(Kind.SWORDSMAN, MOST);
        int people = realm.people(P);
        int score = realm.score(lord);
        load(group);
        assertEquals(MOST, ship.crew.people.size());
        assertEquals(people, realm.people(P));
        assertEquals(score, realm.score(lord));
        assertTrue(group.stream().noneMatch(u -> realm.units.containsKey(u.id)));
        assertFalse(order(new Order.Board(ids(soldiers(Kind.ARCHER, 1)), ship.id)).ok(), "the ship is full");
        int far = far();
        double before = Math.hypot(ship.x - far % realm.size, ship.y - far / realm.size);
        assertTrue(order(new Order.Land(List.of(ship.id), far % realm.size, far / realm.size)).ok());
        for (int i = 0; i < 4000 && !ship.crew.people.isEmpty(); i++) realm.advance();
        assertTrue(ship.crew.people.isEmpty());
        assertTrue(Math.hypot(ship.x - far % realm.size, ship.y - far / realm.size) < before / 2);
        run(150);
        isOnLand(group);
        assertTrue(group.stream().map(u -> u.tileY() * realm.size + u.tileX()).distinct().count() > MOST * 3 / 4, "they do not stand on one tile");
        assertTrue(group.stream().allMatch(u -> u.task == Task.IDLE && Math.hypot(u.x - ship.x, u.y - ship.y) < 25));
        assertEquals(people + 1, realm.people(P));
    }

    @Test
    void theShipTakesOnlySomeOfALargeGroup() {
        List<Unit> group = soldiers(Kind.MILITIA, MOST + 20);
        assertTrue(order(new Order.Board(ids(group), ship.id)).ok());
        assertTrue(lord.notices.getLast().text().contains("no room for 20"));
        run(900);
        assertEquals(MOST, ship.crew.people.size());
        assertEquals(20, group.stream().filter(u -> realm.units.containsKey(u.id) && u.task == Task.IDLE).count());
    }

    @Test
    void onlySoldiersAndHeroesGoOnAnOwnGalleon() {
        Unit villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        assertFalse(order(new Order.Board(List.of(villager.id), ship.id)).ok());
        assertFalse(order(new Order.Board(List.of(ship.id), ship.id)).ok());
        Unit galley = realm.add(P, Kind.GALLEY, ship.x, ship.y);
        List<Integer> one = ids(soldiers(Kind.ARCHER, 1));
        assertFalse(order(new Order.Board(one, galley.id)).ok());
        Unit foreign = realm.add(1, Kind.GALLEON, ship.x, ship.y);
        assertFalse(order(new Order.Board(one, foreign.id)).ok());
        assertFalse(order(new Order.Land(List.of(ship.id), coast % realm.size, coast / realm.size)).ok(), "nobody is inside");
        assertFalse(order(new Order.Unload(ship.id, List.of())).ok());
        realm.remove(foreign);
        load(soldiers(Kind.CANNON, 1));
    }

    @Test
    void theShipComesToPeopleWhoCannotReachIt() {
        int middle = 0;
        double most = 0;
        for (int tile = 0; tile < realm.land.length; tile += 7) {
            if (realm.land[tile] != Terrain.SEA) continue;
            double gap = Math.hypot(tile % realm.size - ship.x, tile / realm.size - ship.y);
            if (gap <= most || new Shores(realm, ship).way(tile) == null) continue;
            most = gap;
            middle = tile;
        }
        ship.x = middle % realm.size + .5;
        ship.y = middle / realm.size + .5;
        realm.census.jump();
        // A ditch closes in the land of the soldiers.
        for (int tile = 0; tile < realm.land.length; tile++) {
            double gap = Math.hypot(tile % realm.size - coast % realm.size, tile / realm.size - coast / realm.size);
            if (gap > 22 && gap < 25 && !realm.land[tile].isWet()) realm.land[tile] = Terrain.WATER;
        }
        List<Unit> group = soldiers(Kind.SPEARMAN, 30);
        assertTrue(order(new Order.Board(ids(group), ship.id)).ok());
        for (int i = 0; i < 4000 && !realm.voyages.coming(ship).isEmpty(); i++) realm.advance();
        assertEquals(30, ship.crew.people.size());
        assertTrue(Math.hypot(ship.x - coast % realm.size, ship.y - coast / realm.size) < 30);
    }

    @Test
    void whoGetsADifferentOrderStaysAndNobodyWaitsWithoutEnd() {
        List<Unit> group = soldiers(Kind.SPEARMAN, 10);
        assertTrue(order(new Order.Board(ids(group), ship.id)).ok());
        assertTrue(order(new Order.Stop(ids(group.subList(0, 5)))).ok());
        assertTrue(order(new Order.Stop(List.of(ship.id))).ok());
        run(3);
        assertTrue(realm.voyages.coming(ship).isEmpty());
        assertTrue(group.stream().filter(u -> !ship.crew.people.contains(u)).allMatch(u -> u.task == Task.IDLE));
    }

    @Test
    void aShipInALakeFindsNoCoastThatIsFarAway() {
        load(soldiers(Kind.ARCHER, 3));
        // Water only around the ship.
        for (int y = 0; y < realm.size; y++) {
            for (int x = 0; x < realm.size; x++) if (Math.hypot(x + .5 - ship.x, y + .5 - ship.y) > 6 && realm.land[y * realm.size + x].isWet()) realm.land[y * realm.size + x] = Terrain.GRASS;
        }
        int far = realm.freeTile(ship.x < realm.size / 2.0 ? realm.size - 3 : 3, ship.y < realm.size / 2.0 ? realm.size - 3 : 3);
        Reply reply = order(new Order.Land(List.of(ship.id), far % realm.size, far / realm.size));
        assertFalse(reply.ok());
        assertTrue(reply.text().contains("no coast"));
        assertEquals(Task.IDLE, ship.task);
        assertEquals(3, ship.crew.people.size());
        assertTrue(order(new Order.Unload(ship.id, List.of())).ok(), "its own coast is still there");
    }

    @Test
    void someCanGoOutAlone() {
        List<Unit> group = soldiers(Kind.ARCHER, 6);
        load(group);
        assertTrue(order(new Order.Unload(ship.id, ids(group.subList(0, 2)))).ok());
        run(200);
        assertEquals(4, ship.crew.people.size());
        isOnLand(group.subList(0, 2));
        assertFalse(order(new Order.Unload(ship.id, ids(group.subList(0, 2)))).ok());
        assertTrue(order(new Order.Unload(ship.id, List.of())).ok());
        run(200);
        isOnLand(group);
    }

    @Test
    void halfOfTheSoldiersSwimWhenTheShipSinks() {
        List<Unit> group = soldiers(Kind.KNIGHT, 9);
        Unit cannon = soldiers(Kind.CANNON, 1).getFirst();
        Unit hero = hero(Champion.values()[0]);
        List<Unit> all = new ArrayList<>(group);
        all.add(cannon);
        all.add(hero);
        load(all);
        assertFalse(order(new Order.Remove(ship.id)).ok(), "nobody sinks an own ship with people");
        realm.battle().hit(ship, 100_000, null, 1, 0);
        assertFalse(realm.units.containsKey(ship.id));
        List<Unit> alive = group.stream().filter(u -> realm.units.containsKey(u.id)).toList();
        assertEquals(5, alive.size());
        assertTrue(alive.stream().allMatch(u -> u.hp > 0 && u.hp <= u.maxHp() / 4));
        assertFalse(realm.units.containsKey(cannon.id));
        assertEquals(0, hero.hero.unit);
        assertTrue(hero.hero.readyAt > realm.ticks());
        assertTrue(lord.notices.stream().anyMatch(n -> n.text().contains("5 of 10 soldiers swim")));
        run(100);
        isOnLand(alive);
    }

    @Test
    void aSquadKeepsItsPeopleOnBoard() {
        Unit hero = hero(Champion.values()[1]);
        List<Unit> all = new ArrayList<>(soldiers(Kind.MILITIA, 6));
        all.add(hero);
        assertTrue(order(new Order.Form(2, ids(all))).ok());
        load(all.subList(2, 7));
        Squad squad = lord.squad(2);
        assertTrue(realm.missing(lord, squad).isEmpty(), "nobody trains for them");
        assertFalse(order(new Order.Enlist(2, Kind.MILITIA, 1)).ok(), "the squad waits until it is on land");
        assertEquals(2, new Muster(realm, lord).squadOf(hero.hero));
        Map<?, ?> view = (Map<?, ?>) ((List<?>) RealmView.state(realm, P, 0).get("squads")).get(1);
        assertEquals(7, view.get("count"));
        assertEquals(List.of(all.get(0).id, all.get(1).id, ship.id), view.get("units"));
        assertEquals(false, view.get("isHome"));
        assertEquals(5, ((List<?>) ((Map<?, ?>) RealmView.state(realm, P, 0).get("crews")).get(String.valueOf(ship.id))).size());
        assertTrue(order(new Order.Unload(ship.id, List.of())).ok());
        run(200);
        assertEquals(7, realm.quests.units(lord, 2).size());
        load(all);
        assertTrue(order(new Order.Form(2, ids(soldiers(Kind.ARCHER, 1)))).ok());
        assertEquals(1, realm.voyages.squad(lord, 2).size());
    }

    @Test
    void aHeroOnBoardIsAwayAndItsAnimalComesBackWithIt() {
        Unit hero = hero(Champion.values()[2]);
        Pet pet = new Pet(Beast.values()[0]);
        pet.master = hero.hero.champion;
        lord.pets.add(pet);
        run(20);
        assertTrue(realm.units.containsKey(pet.unit));
        load(List.of(hero));
        assertEquals(Hero.AWAY, hero.hero.unit);
        assertEquals(1, lord.heroesOut());
        assertEquals(0, pet.unit, "the animal is not on the map without its hero");
        assertFalse(order(new Order.UsePower(hero.hero.champion)).ok());
        assertFalse(order(new Order.Summon(hero.hero.champion)).ok());
        int before = hero.maxHp();
        lord.bag.add(new Gear(900, Slot.ARMOUR, Rarity.EPIC, 60));
        assertTrue(order(new Order.Equip(hero.hero.champion, 900)).ok());
        assertTrue(hero.maxHp() > before && hero.hp == hero.maxHp(), "the armour also counts on a ship");
        hero.hp = 5;
        realm.rest(600);
        assertEquals(hero.maxHp(), hero.hp);
        assertTrue(order(new Order.Unload(ship.id, List.of())).ok());
        run(200);
        assertEquals(hero.id, hero.hero.unit);
        assertTrue(realm.units.containsKey(pet.unit));
    }

    @Test
    void theIceDoesNotStopThem() {
        List<Unit> group = soldiers(Kind.HALBERDIER, 20);
        assertTrue(order(new Order.Board(ids(group), ship.id)).ok());
        realm.season = Season.WINTER;
        realm.seasonAt = realm.ticks();
        realm.skies.freeze();
        for (int i = 0; i < 2500 && ship.crew.people.size() < 20; i++) realm.advance();
        assertEquals(20, ship.crew.people.size());
        assertTrue(realm.isWater(ship.tileX(), ship.tileY()));
        assertTrue(order(new Order.Unload(ship.id, List.of())).ok());
        run(300);
        assertTrue(ship.crew.people.isEmpty());
        realm.skies.thaw();
        run(5);
        isOnLand(group);
        assertTrue(order(new Order.Board(ids(group), ship.id)).ok());
        run(5);
        realm.skies.freeze();
        run(5);
        realm.skies.thaw();
        for (int i = 0; i < 2500 && ship.crew.people.size() < 20; i++) realm.advance();
        assertEquals(20, ship.crew.people.size());
    }

    @Test
    void theirWaysMoveWithTheLand() {
        List<Unit> group = soldiers(Kind.SPEARMAN, 12);
        load(group.subList(0, 6));
        assertTrue(order(new Order.Board(ids(group), ship.id)).ok());
        run(2);
        Horizon.grow(realm, 80, 80, ship);
        run(400);
        assertEquals(12, ship.crew.people.size());
        int far = far();
        assertTrue(order(new Order.Land(List.of(ship.id), far % realm.size, far / realm.size)).ok());
        run(5);
        Horizon.grow(realm, 80, 0, ship);
        for (int i = 0; i < 4000 && !ship.crew.people.isEmpty(); i++) realm.advance();
        run(100);
        isOnLand(group);
        assertTrue(Math.hypot(ship.x - far % (realm.size - 80) - 80, ship.y - far / (realm.size - 80.0)) < 80);
    }

    @Test
    void aSaveKeepsThemOnTheirWay() throws IOException {
        List<Unit> group = soldiers(Kind.SPEARMAN, 12);
        group.add(hero(Champion.values()[0]));
        load(group);
        int far = far();
        assertTrue(order(new Order.Land(List.of(ship.id), far % realm.size, far / realm.size)).ok());
        run(20);
        Storage storage = new Storage(folder);
        storage.saveRealm(realm);
        realm = storage.loadRealm().orElseThrow();
        lord = realm.lords.getFirst();
        Unit again = realm.units.get(ship.id);
        assertEquals(13, again.crew.people.size());
        for (int i = 0; i < 4000 && !again.crew.people.isEmpty(); i++) realm.advance();
        run(20);
        assertEquals(13, group.stream().filter(u -> realm.units.containsKey(u.id)).count());
        assertSame(lord.heroes.getLast(), realm.units.get(lord.heroes.getLast().unit).hero);
    }

    @Test
    void anOldSaveCanUseThem() throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v9.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm old = new Storage(folder).loadRealm().orElseThrow();
        assertTrue(old.units.values().stream().allMatch(u -> u.crew == null));
        assertTrue(old.voyages.aboard(P).isEmpty());
        old.advance();
        assertEquals(Map.of(), RealmView.state(old, P, 0).get("crews"));
    }

    @Test
    void theyMoveToTheWorldInTheirShip() {
        Unit hero = hero(Champion.values()[0]);
        List<Unit> group = soldiers(Kind.SPEARMAN, 5);
        group.add(hero);
        load(group);
        int people = realm.people(P);
        Realm world = realm.widen(3, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
        assertEquals(people, world.people(P));
        Unit moved = world.voyages.ships(P).getFirst();
        assertEquals(6, moved.crew.people.size());
        assertTrue(world.isWater(moved.tileX(), moved.tileY()));
        assertTrue(world.units.keySet().stream().noneMatch(id -> moved.crew.people.stream().anyMatch(u -> u.id == id)));
        assertEquals(Hero.AWAY, hero.hero.unit);
    }

    @Test
    void whenTheTownFallsNobodyIsLeft() {
        load(soldiers(Kind.SPEARMAN, 5));
        realm.remove(realm.centre(P));
        run(10);
        assertTrue(lord.isFallen);
        assertEquals(0, realm.people(P));
    }

    @Test
    void ahundredPeopleNeedLittleTimeInAWorld() {
        Realm world = new Realm(5, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
        Site home = world.centre(P);
        int water = world.freeTile(home.x, home.y, true);
        Unit galleon = world.add(P, Kind.GALLEON, water % world.size + .5, water / world.size + .5);
        int[] ids = new int[MOST];
        for (int i = 0; i < MOST; i++) {
            int tile = world.freeTile(home.x + i % 10 - 5, home.y + home.structure.size + 1 + i / 10);
            ids[i] = world.add(P, Kind.SWORDSMAN, tile % world.size + .5, tile / world.size + .5).id;
        }
        List<Integer> group = Arrays.stream(ids).boxed().toList();
        long start = System.nanoTime();
        Reply reply = world.execute(P, new Order.Board(group, galleon.id));
        long board = (System.nanoTime() - start) / 1_000_000;
        assertTrue(reply.ok(), reply.text());
        assertTrue(board < 400, "the order takes " + board + " ms");
        start = System.nanoTime();
        int ticks = 0;
        while (galleon.crew.people.size() < MOST && ticks++ < 3000) world.advance();
        long each = (System.nanoTime() - start) / 1_000_000 / Math.max(1, ticks);
        assertEquals(MOST, galleon.crew.people.size());
        assertTrue(each < 25, "one tick takes " + each + " ms");
    }
}
