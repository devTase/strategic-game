package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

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

/** The buildings that only the player has: each effect with and without its building, the limits and the refusals. */
class WorksTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();

    @BeforeEach
    void quiet() {
        realm.rivals.clear();
        Arrays.fill(lord.stock, 100_000);
        lord.known.fill();
        realm.taleAt = Integer.MAX_VALUE;
        for (Unit unit : List.copyOf(realm.units.values())) if (unit.owner == Realm.WILD) realm.remove(unit);
        for (Node node : List.copyOf(realm.nodes.values())) if (Math.hypot(node.x - centre.x, node.y - centre.y) < 28) realm.remove(node);
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Site raise(Structure structure, int dx, int dy) {
        return realm.raise(P, structure, centre.x + dx, centre.y + dy);
    }

    private Unit soldier(double dx, double dy) {
        return realm.add(P, Kind.MILITIA, centre.x + dx, centre.y + dy);
    }

    private Reply build(int player, Structure structure, int x, int y) {
        int villager = realm.units.values().stream().filter(u -> u.owner == player && u.kind == Kind.VILLAGER).findFirst().orElseThrow().id;
        return realm.execute(player, new Order.Build(List.of(villager), structure, x, y));
    }

    private static List<Structure> works() {
        return Arrays.stream(Structure.values()).filter(Structure::isForPlayer).toList();
    }

    // --- Who can build them, and how many

    @Test
    void eachAgeBeforeTheLastOneBringsOne() {
        assertEquals(List.of(Age.values()).subList(0, 9), works().stream().filter(s -> s != Structure.UNIVERSITY).map(s -> s.age).toList());
        assertTrue(works().stream().allMatch(s -> s.landmark() == null && (s.perk() == Perk.DRILL) == (s == Structure.UNIVERSITY) && !s.effect.isEmpty() && s.most() > 0));
        assertEquals(works().size(), works().stream().map(Structure::perk).distinct().count());
    }

    @Test
    void aRivalCannotBuildThem() {
        Lord rival = realm.lords.get(1);
        Arrays.fill(rival.stock, 100_000);
        rival.age = Age.GOLDEN;
        rival.known.fill();
        Site home = realm.census.sites(1).getFirst();
        for (Structure structure : works()) assertEquals("You cannot build this.", build(1, structure, home.x + 6, home.y + 6).text());
    }

    @Test
    void aTownHasOnlySomeOfThem() {
        assertTrue(build(P, Structure.WELL, centre.x + 6, centre.y).ok(), "a well is there from the start");
        assertEquals("You need the Feudal Age.", build(P, Structure.GRANARY, centre.x + 8, centre.y).text());
        for (int i = 1; i < 4; i++) assertTrue(build(P, Structure.WELL, centre.x + 6, centre.y + 2 * i).ok());
        double wood = lord.stock[Stuff.WOOD.ordinal()];
        assertEquals("A town can have only 4 of these.", build(P, Structure.WELL, centre.x + 8, centre.y).text());
        assertEquals(wood, lord.stock[Stuff.WOOD.ordinal()]);
        lord.age = Age.FEUDAL;
        assertTrue(build(P, Structure.GRANARY, centre.x + 9, centre.y).ok());
        assertEquals("A town can have only one of these.", build(P, Structure.GRANARY, centre.x + 12, centre.y).text());
        realm.remove(realm.siteAt(centre.x + 6, centre.y));
        assertTrue(build(P, Structure.WELL, centre.x + 6, centre.y).ok(), "a new one for one that fell");
    }

    @Test
    void thePlayerHasOnlyOneOfTheGreatBuildings() {
        lord.age = Age.GOLDEN;
        Arrays.fill(lord.stock, 100_000);
        String no = "A town can have only one of these.";
        assertEquals(no, build(P, Structure.TOWN_CENTER, centre.x + 7, centre.y).text());
        for (Structure structure : List.of(Structure.CASTLE, Structure.MONUMENT)) {
            Site site = realm.raise(P, structure, centre.x + 7, centre.y);
            assertEquals(no, build(P, structure, centre.x + 12, centre.y).text());
            realm.remove(site);
            assertTrue(build(P, structure, centre.x + 7, centre.y).ok(), "a new one for one that fell");
            realm.remove(realm.siteAt(centre.x + 7, centre.y));
        }
    }

    @Test
    void theComputerPlayersHaveNoLimit() {
        Lord rival = realm.lords.get(1);
        assertFalse(Works.isFull(realm, rival, Structure.TOWN_CENTER));
        assertTrue(Works.isFull(realm, lord, Structure.TOWN_CENTER));
        for (Structure s : List.of(Structure.TOWN_CENTER, Structure.CASTLE, Structure.MONUMENT)) assertTrue(WorksView.rules().containsKey(s.name()), "the page knows the limit");
    }

    @Test
    void aLighthouseStandsAtTheSea() {
        lord.age = Age.CASTLES;
        assertEquals("A lighthouse stands at the coast of a sea.", build(P, Structure.LIGHTHOUSE, centre.x + 8, centre.y).text());
        int found = 0;
        for (int tile = 0; tile < realm.land.length && found == 0; tile++) {
            if (realm.land[tile] == Terrain.SEA && Works.obstacle(realm, lord, Structure.LIGHTHOUSE, tile % realm.size - 4, tile / realm.size) == null) found = tile;
        }
        assertTrue(found > 0, "the coast has room");
        assertTrue(build(P, Structure.LIGHTHOUSE, found % realm.size - 4, found / realm.size).ok());
    }

    // --- What they do

    @Test
    void aWellMendsTheBuildingsNearIt() {
        Site near = raise(Structure.HOUSE, 8, 0);
        Site far = raise(Structure.HOUSE, 20, 0);
        near.hp = far.hp = 100;
        run(20);
        assertEquals(100, near.hp, "nobody mends it");
        Site well = raise(Structure.WELL, 6, 0);
        run(100);
        assertEquals(100 + 10 * Works.MEND, near.hp, .01);
        assertEquals(100, far.hp);
        well.level = 11;
        run(100);
        assertEquals(100 + 10 * Works.MEND + 13 * Works.MEND, near.hp, .01);
        run(3000);
        assertEquals(near.most, near.hp);
    }

    @Test
    void aWellStopsTheFireOfTheDragon() {
        Site field = raise(Structure.FARM, 8, 0);
        assertFalse(Works.isWet(realm, field));
        Site well = raise(Structure.WELL, 12, 2);
        assertTrue(Works.isWet(realm, field));
        assertFalse(Works.isWet(realm, raise(Structure.FARM, 24, 0)));
        well.isReady = false;
        assertFalse(Works.isWet(realm, field), "it has no water before it is complete");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aGranaryFeedsTheTownInTheWinter(boolean hasGranary) {
        Site farm = raise(Structure.FARM, 6, 0);
        if (hasGranary) raise(Structure.GRANARY, 10, 0);
        realm.season = Season.WINTER;
        realm.seasonAt = realm.ticks();
        realm.weather = Weather.CLEAR;
        realm.weatherUntil = Integer.MAX_VALUE;
        Unit farmer = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        assertTrue(realm.execute(P, new Order.Gather(List.of(farmer.id), farm.id)).ok());
        double food = lord.deeds[Duty.FOOD.ordinal()];
        run(1900);
        assertEquals(hasGranary, lord.deeds[Duty.FOOD.ordinal()] > food);
        assertEquals(hasGranary ? 40 : 0, lord.estate.harvest);
    }

    @Test
    void aGranaryIsWorseThanTheSummer() {
        assertTrue(Works.harvest(Structure.GRANARY.perk().percent * (Upgrades.MOST - 1) / 100) < 100);
    }

    @Test
    void theTavernSellsSoldiersAtOnce() {
        lord.age = Age.GUILDS;
        Site tavern = raise(Structure.TAVERN, 7, 0);
        tavern.level = 1;
        raise(Structure.HOUSE, 12, 0);
        raise(Structure.HOUSE, 12, 3);
        assertEquals(List.of(Kind.SWORDSMAN, Kind.ARCHER, Kind.SCOUT), Tavern.offers(lord.age));
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        int people = realm.people(P);
        assertEquals("No such soldier waits in the tavern.", hire(tavern, Kind.KNIGHT).text());
        for (int i = 0; i < Tavern.TABLES; i++) assertTrue(hire(tavern, Kind.SWORDSMAN).ok());
        assertEquals(people + 4, realm.people(P));
        assertEquals(gold - 4 * 144, lord.stock[Stuff.GOLD.ordinal()]);
        assertEquals("The tables are empty. The next mercenary is on the way.", hire(tavern, Kind.ARCHER).text());
        run(Tavern.TICKS - 1);
        assertEquals(0, Tavern.waiting(realm, lord, tavern));
        run(1);
        assertEquals(1, Tavern.waiting(realm, lord, tavern));
        lord.stock[Stuff.GOLD.ordinal()] = 0;
        assertFalse(hire(tavern, Kind.ARCHER).ok());
        assertEquals(1, Tavern.waiting(realm, lord, tavern), "a refused order takes nobody away");
    }

    @Test
    void mercenariesNeedRoomAndATavern() {
        Site tavern = raise(Structure.TAVERN, 7, 0);
        assertEquals("You need a tavern.", hire(centre, Kind.MILITIA).text());
        while (realm.people(P) < realm.room(P)) soldier(0, 8);
        assertEquals("Build more houses.", hire(tavern, Kind.MILITIA).text());
    }

    private Reply hire(Site site, Kind kind) {
        return realm.execute(P, new Order.Hire(site.id, kind));
    }

    @ParameterizedTest
    @EnumSource(Age.class)
    void eachAgeHasMercenaries(Age age) {
        List<Kind> offers = Tavern.offers(age);
        assertEquals(age == Age.DARK ? 1 : 3, offers.size());
        for (Kind kind : offers) assertTrue(Tavern.price(kind).gold() > kind.price.sum(), "a soldier of the town is cheaper");
    }

    @Test
    void aLighthouseMakesOnlyShipsFaster() {
        Unit ship = realm.add(P, Kind.GALLEY, centre.x + 9, centre.y);
        Unit soldier = soldier(9, 0);
        run(10);
        double sail = realm.might.speed(ship);
        double walk = realm.might.speed(soldier);
        Site lighthouse = raise(Structure.LIGHTHOUSE, 7, 0);
        run(10);
        assertEquals(sail * 1.1, realm.might.speed(ship), 1e-9);
        assertEquals(walk, realm.might.speed(soldier));
        assertTrue(realm.isVisible(P, lighthouse.x + 19.0, lighthouse.y));
        realm.remove(lighthouse);
        run(10);
        assertEquals(sail, realm.might.speed(ship));
    }

    @Test
    void theInfirmaryBringsBackAPartOfTheSoldiers() {
        raise(Structure.HOUSE, 12, 6);
        lose(20, 8);
        assertEquals(0, lord.estate.patients.size());
        Site site = raise(Structure.INFIRMARY, 7, 0);
        lose(10, 8);
        assertEquals(3, lord.estate.patients.size(), "35% of 10");
        lose(10, 60);
        assertEquals(3, lord.estate.patients.size(), "too far away");
        int people = realm.people(P);
        run(Infirmary.TICKS + 30);
        assertEquals(people + 3, realm.people(P));
        assertEquals(3, realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.MILITIA && u.hp == 25).count());
        lose(100, 8);
        assertEquals(Infirmary.BEDS, lord.estate.patients.size());
        realm.remove(site);
        run(10);
        assertEquals(0, lord.estate.patients.size());
    }

    /** An enemy defeats so many soldiers in this distance. */
    private void lose(int count, int away) {
        for (int i = 0; i < count; i++) realm.battle().hit(soldier(away, 0), 1000, null, Realm.WILD, 0);
    }

    @Test
    void heroesLearnInTheTrainingYardUntilTheLevelOfTheTown() {
        Hero near = hero(Champion.values()[0], 10);
        Hero far = hero(Champion.values()[1], 24);
        centre.level = 3;
        run(200);
        assertEquals(0, near.experience);
        raise(Structure.TRAINING_YARD, 8, 1);
        run(200);
        assertEquals(2 * Works.LESSON, near.experience);
        assertEquals(0, far.experience);
        run(5000);
        assertEquals(3, near.level);
        int learned = near.experience;
        run(1000);
        assertEquals(learned, near.experience);
    }

    private Hero hero(Champion champion, int away) {
        Hero hero = new Hero(champion);
        lord.heroes.add(hero);
        Unit unit = realm.add(P, Kind.HERO, centre.x + away, centre.y + 6);
        unit.hero = hero;
        unit.hp = hero.hp();
        hero.unit = unit.id;
        return hero;
    }

    @Test
    void theBeaconShowsEnemiesAndWarnsOfAnAttack() {
        List<Unit> army = new ArrayList<>();
        for (int i = 0; i < 4; i++) army.add(realm.add(1, Kind.MILITIA, centre.x + 32, centre.y + 5 + i));
        run(10);
        assertFalse(realm.isVisible(P, army.getFirst().x, army.getFirst().y));
        raise(Structure.BEACON, 7, 0);
        run(10);
        assertTrue(realm.isVisible(P, army.getFirst().x, army.getFirst().y));
        assertEquals(0, warnings(), "they only stand there");
        for (Unit unit : army) unit.isMarching = true;
        run(10);
        assertEquals(1, warnings());
        for (Unit unit : army) unit.isMarching = true;
        run(10);
        assertEquals(1, warnings(), "one attack is one warning");
    }

    private long warnings() {
        return lord.notices.stream().filter(n -> n.text().startsWith("The beacon burns")).count();
    }

    @Test
    void theBeaconCallsWhoHasNoWork() {
        Site beacon = raise(Structure.BEACON, 20, 0);
        assertEquals("You need a beacon.", realm.execute(P, new Order.CallGuards(centre.id)).text());
        for (Unit unit : List.copyOf(realm.units.values())) if (unit.owner == P && unit.kind.isSoldier()) realm.remove(unit);
        assertEquals("No soldier is free to come.", realm.execute(P, new Order.CallGuards(beacon.id)).text());
        Unit soldier = soldier(0, 8);
        Unit villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        assertTrue(realm.execute(P, new Order.CallGuards(beacon.id)).ok());
        assertTrue(soldier.isMarching);
        assertFalse(villager.isMarching);
        run(400);
        assertTrue(Works.gap(beacon, soldier.x, soldier.y) < 6);
    }

    @Test
    void theAnimalGardenWarmsEggsAndTeachesAnimalsAtHome() {
        realm.season = Season.SUMMER;
        lord.eggs.add(new Egg(1, Rarity.COMMON, realm.ticks() + 1800));
        lord.pets.add(new Pet(Beast.values()[0]));
        Pet pet = lord.pets.getFirst();
        int ready = lord.eggs.getFirst().readyAt();
        run(200);
        assertEquals(ready, lord.eggs.getFirst().readyAt());
        assertEquals(0, pet.experience);
        raise(Structure.MENAGERIE, 7, 0);
        run(200);
        assertEquals(ready - 100, lord.eggs.getFirst().readyAt());
        assertEquals(2 * Works.TRICK, pet.experience);
    }

    @Test
    void theTreasuryPaysForGoldUpToALimit() {
        lord.stock[Stuff.GOLD.ordinal()] = 1000;
        run(600);
        assertEquals(1000, lord.stock[Stuff.GOLD.ordinal()]);
        raise(Structure.TREASURY, 7, 0);
        run(600);
        assertEquals(1020, lord.stock[Stuff.GOLD.ordinal()], .5);
        lord.stock[Stuff.GOLD.ordinal()] = 50_000;
        run(600);
        assertEquals(50_120, lord.stock[Stuff.GOLD.ordinal()], .5);
    }

    // --- The page and the saves

    @Test
    void thePageGetsWhatEachOneDoes() {
        lord.age = Age.POWDER;
        int place = 0;
        for (Structure structure : works()) raise(structure, 6 + place++ * 4, 0).level = 1;
        run(10);
        Map<?, ?> works = (Map<?, ?>) RealmView.state(realm, P, 0).get("works");
        assertEquals(works().size(), ((Map<?, ?>) works.get("facts")).size());
        assertTrue(works.get("facts").toString().contains("120 gold each minute"), works.toString());
        assertEquals(3, ((List<?>) ((Map<?, ?>) works.get("tavern")).get("offers")).size());
    }

    @Test
    void anOldGameGetsThemToo(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v9.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Storage storage = new Storage(folder);
        Realm old = storage.loadRealm().orElseThrow();
        Lord mine = old.lords.getFirst();
        assertNotNull(mine.estate);
        Site home = old.census.sites(P).stream().filter(s -> s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
        int tile = old.freeTile(home.x - 3, home.y - 3);
        old.raise(P, Structure.TREASURY, tile % old.size, tile / old.size);
        mine.estate.patients.add(new Estate.Patient(Kind.ARCHER, 1, old.ticks() + 600));
        for (int i = 0; i < 100; i++) old.advance();
        storage.saveRealm(old);
        Realm again = storage.loadRealm().orElseThrow();
        assertEquals(mine.estate.patients, again.lords.getFirst().estate.patients);
        assertEquals(1, Works.all(again, again.lords.getFirst(), Structure.TREASURY).count());
    }

    @Test
    void aTownThatMovesToTheWorldKeepsItsClocks() {
        lord.estate.hiredUntil = 5000;
        lord.estate.patients.add(new Estate.Patient(Kind.ARCHER, 0, 5600));
        lord.estate.move(-4000);
        assertEquals(1000, lord.estate.hiredUntil);
        assertEquals(1600, lord.estate.patients.getFirst().readyAt());
    }
}
