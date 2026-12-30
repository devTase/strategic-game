package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** The levels of the buildings and of the town, and the shelter of a small town. */
class UpgradeTest {
    private static final int P = Realm.PLAYER;

    private Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private Lord lord = realm.lords.getFirst();
    private final Site centre = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();

    @BeforeEach
    void rich() {
        realm.rivals.clear();
        Arrays.fill(lord.stock, 100_000);
        Arrays.fill(lord.explored, true);
        realm.taleAt = Integer.MAX_VALUE;
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply improve(Site... sites) {
        return realm.execute(P, new Order.Improve(Arrays.stream(sites).map(s -> s.id).toList()));
    }

    private Site raise(Structure structure, int dx, int dy) {
        return realm.raise(P, structure, centre.x + dx, centre.y + dy);
    }

    @Test
    void theAgesShareAllLevels() {
        assertEquals(1, Upgrades.first(Age.DARK));
        for (Age age : Age.values()) {
            if (!age.isLast()) assertEquals(Upgrades.last(age) + 1, Upgrades.first(age.next()));
            assertTrue(Upgrades.last(age) - Upgrades.first(age) >= 2, age.label);
        }
        assertEquals(32, Upgrades.last(Age.GOLDEN));
        assertEquals(Upgrades.SAFE, Upgrades.first(Age.CASTLES));
    }

    @Test
    void theTownCenterGivesTheTownItsLevel() {
        assertEquals(1, realm.upgrades.town(lord));
        assertTrue(improve(centre).ok());
        assertFalse(improve(centre).ok(), "one level after the other");
        assertEquals(1, realm.upgrades.town(lord));
        run(Upgrades.ticks(centre) + 1);
        assertEquals(2, realm.upgrades.town(lord));
        assertTrue(improve(centre).ok());
        run(400);
        assertEquals(3, centre.level);
        assertEquals("Advance to the Feudal Age first.", improve(centre).text());
    }

    @Test
    void theNextAgeNeedsTheLastLevelAndGivesTheNextOne() {
        raise(Structure.BARRACKS, 8, 8);
        raise(Structure.MILL, 14, 8);
        assertEquals("Your town center needs level 3 first.", realm.execute(P, new Order.Advance(centre.id)).text());
        centre.level = 3;
        assertTrue(realm.execute(P, new Order.Advance(centre.id)).ok());
        run(Age.FEUDAL.ticks);
        assertEquals(Age.FEUDAL, lord.age);
        assertEquals(4, centre.level);
    }

    @Test
    void noBuildingIsBetterThanItsTown() {
        Site house = raise(Structure.HOUSE, 8, 8);
        assertEquals("Raise the level of your town center first.", improve(house).text());
        centre.level = 2;
        assertTrue(improve(house).ok());
        run(200);
        assertEquals(2, house.level);
        assertFalse(improve(house).ok());
        assertEquals("This has no levels.", improve(raise(Structure.WALL, 12, 12)).text());
    }

    @Test
    void oneOrderRaisesManyBuildingsAsLongAsThereAreResources() {
        centre.level = 3;
        Site[] houses = {raise(Structure.HOUSE, 8, 8), raise(Structure.HOUSE, 11, 8), raise(Structure.HOUSE, 14, 8)};
        lord.stock[Stuff.WOOD.ordinal()] = Upgrades.price(houses[0], lord.age).wood() * 2;
        assertTrue(improve(houses).ok());
        assertEquals(0, lord.stock[Stuff.WOOD.ordinal()]);
        assertEquals(List.of(true, true, false), Arrays.stream(houses).map(h -> h.levelAt > 0).toList());
        Reply reply = improve(houses[2]);
        assertFalse(reply.ok());
        assertTrue(reply.text().contains("wood"), reply.text());
    }

    @ParameterizedTest
    @EnumSource(Structure.class)
    void eachLevelMakesABuildingStrongerAndCostsMore(Structure structure) {
        if (structure.perk() == null) return;
        lord.age = Age.GOLDEN;
        Site site = realm.place(P, structure, centre.x + 9, centre.y + 9);
        site.finish();
        double hp = site.most;
        double bonus = Upgrades.bonus(site) + Upgrades.room(site);
        int price = Upgrades.price(site, lord.age).sum();
        site.levelAt = 1;
        realm.upgrades.finish(site);
        realm.upgrades.start(site);
        realm.upgrades.finish(site);
        assertTrue(site.most > hp && site.hp == site.most);
        assertTrue(Upgrades.bonus(site) + Upgrades.room(site) > bonus, structure.label);
        assertTrue(price > 0 && Upgrades.price(site, lord.age).sum() > price, structure.label);
    }

    @Test
    void theBonusesWork() {
        Site house = raise(Structure.HOUSE, 8, 8);
        int room = realm.room(P);
        house.level = 9;
        assertEquals(room + 8, realm.room(P));

        Site barracks = raise(Structure.BARRACKS, 12, 8);
        barracks.level = 32;
        realm.execute(P, new Order.Train(barracks.id, Kind.MILITIA));
        run(100);
        assertTrue(barracks.progress >= 190 && barracks.progress <= 195, "93% faster: " + barracks.progress);

        Site tower = raise(Structure.WATCH_TOWER, 18, 8);
        Unit wolf = realm.add(Realm.WILD, Kind.WOLF, tower.x + 3, tower.y);
        int before = realm.might.damage(tower, wolf);
        tower.level = 20;
        assertTrue(realm.might.damage(tower, wolf) > before);
    }

    @Test
    void aBetterCampBringsMoreFromTheSameLoad() {
        double[] wood = new double[2];
        for (int i = 0; i < 2; i++) {
            Site camp = raise(Structure.LUMBER_CAMP, 8 + i * 4, 8);
            camp.level = i == 0 ? 1 : 26;
            Unit villager = realm.add(P, Kind.VILLAGER, camp.x + .5, camp.y + 2.5);
            villager.load = Stuff.WOOD;
            villager.amount = 10;
            lord.stock[Stuff.WOOD.ordinal()] = 0;
            assertTrue(realm.execute(P, new Order.Deliver(List.of(villager.id), camp.id)).ok());
            run(30);
            wood[i] = lord.stock[Stuff.WOOD.ordinal()];
        }
        assertEquals(10, wood[0], .01);
        assertEquals(15, wood[1], .01);
    }

    @Test
    void theWorkGoesOnWhileThePlayerIsAway() {
        improve(centre);
        realm.rest(3600);
        run(2);
        assertEquals(2, centre.level);
    }

    @Test
    void aSmallTownIsSafeUntilLevelTen() {
        run(20);
        assertNull(realm.ward, "only a real game has the shelter");
        realm.shelter();
        run(10);
        assertTrue(realm.ward.isShelter);
        Unit bandit = realm.add(Realm.WILD, Kind.BANDIT, centre.x - 2.5, centre.y + 1.5);
        run(10);
        assertFalse(realm.ward.covers(bandit.x, bandit.y));
        assertEquals("Your town is safe until level 10.", realm.execute(P, new Order.RaiseWard()).text());
        run(Wards.TICKS + 100);
        assertTrue(realm.ward.isShelter, "it does not end");

        centre.level = Upgrades.SAFE;
        run(10);
        assertFalse(realm.ward.isShelter);
        assertNotNull(realm.ward, "there is some time to get ready");
        run(Wards.TICKS + 10);
        assertNull(realm.ward);
    }

    @Test
    void whoAttacksATownLosesTheShelterForSomeTime() {
        realm.shelter();
        run(10);
        realm.wards.breakBy(P);
        run(Wards.REST - 100);
        assertNull(realm.ward);
        run(200);
        assertTrue(realm.ward.isShelter);
    }

    @Test
    void theRedMoonAndTheDragonWaitForLevelTen() {
        lord.age = Age.GUILDS;
        realm.shelter();
        run(10);
        realm.night.nextAt = realm.ticks() + 5;
        run(200);
        assertFalse(realm.siege.isNight());
        assertTrue(realm.night.nextAt > realm.ticks() + 1000);
        realm.taleAt = 0;
        run(12_000);
        assertNotEquals(Omen.DRAGON, realm.lastOmen);
    }

    @Test
    void thePageSeesTheLevels() {
        improve(centre);
        Map<String, Object> state = RealmView.state(realm, P, 0);
        assertEquals(1, state.get("level"));
        Map<?, ?> site = ((List<?>) state.get("sites")).stream().map(s -> (Map<?, ?>) s).filter(s -> s.get("id").equals(centre.id)).findFirst().orElseThrow();
        assertEquals(1, site.get("level"));
        assertEquals(List.of(130, 130), site.get("rise"));
        assertNotNull(site.get("next"));
    }

    @Test
    void aSavedTownKeepsItsLevelsAndAnOldOneGetsThem() throws IOException, ClassNotFoundException {
        Site house = raise(Structure.HOUSE, 8, 8);
        house.level = 7;
        centre.level = 0;
        lord.age = Age.CASTLES;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(realm);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            realm = (Realm) in.readObject();
        }
        lord = realm.lords.getFirst();
        assertEquals(7, realm.sites.get(house.id).level);
        assertEquals(10, realm.sites.get(centre.id).level);
        assertEquals(10, realm.upgrades.town(lord));
    }

    @Test
    void theComputerPlayersRaiseTheirTownsToo() {
        Realm map = new Realm(9, Realm.SIZE, 2, Level.NORMAL);
        for (int i = 0; i < 12_000; i++) map.advance();
        Lord rival = map.lords.get(1);
        rival.age = Age.GUILDS;
        Map<Integer, Integer> before = map.sites.values().stream().filter(s -> s.owner == rival.id && s.level > 0).collect(Collectors.toMap(s -> s.id, s -> s.level));
        for (int i = 0; i < 5000; i++) {
            if (i % 100 == 0) Arrays.fill(rival.stock, 3000);
            map.advance();
        }
        assertTrue(map.upgrades.town(rival) >= Upgrades.last(Age.GUILDS));
        assertTrue(map.sites.values().stream().filter(s -> s.owner == rival.id && s.level > before.getOrDefault(s.id, Upgrades.MOST)).count() > 8);
    }
}
