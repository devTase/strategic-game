package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The seasons, the weather, the ice and the festivals. */
class SeasonTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 3, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();

    @BeforeEach
    void onlyThePlayerActs() {
        realm.rivals.clear();
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    /** Goes to some moments before the end of the season, and then over it. */
    private void next() {
        realm.seasonAt = realm.ticks() - realm.season.ticks + 5;
        run(20);
    }

    /** A tile of a river or a lake with land beside it. */
    private int[] river() {
        for (int y = 1; y < realm.size - 1; y++) {
            for (int x = 1; x < realm.size - 1; x++) if (realm.terrain(x, y) == Terrain.WATER && realm.siteAt(x, y) == null) return new int[]{x, y};
        }
        throw new AssertionError("No river");
    }

    @Test
    void aYearHasFourSeasonsAndStartsInTheSpring() {
        assertEquals(Season.SPRING, realm.season);
        for (Season season : List.of(Season.SUMMER, Season.AUTUMN, Season.WINTER, Season.SPRING)) {
            next();
            assertEquals(season, realm.season);
        }
        assertEquals(1, realm.years);
    }

    @Test
    void farmsRestInTheWinterAndGoOnInTheSpring() {
        Site centre = realm.sites.values().stream().filter(s -> s.owner == P).findFirst().orElseThrow();
        int tile = realm.freeTile(centre.x + 6, centre.y + 6);
        Site farm = realm.raise(P, Structure.FARM, tile % realm.size, tile / realm.size);
        Unit farmer = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        assertTrue(realm.execute(P, new Order.Gather(List.of(farmer.id), farm.id)).ok());
        run(400);
        assertTrue(farmer.amount > 0 || lord.deeds[Duty.FOOD.ordinal()] > 0);
        realm.season = Season.WINTER;
        realm.seasonAt = realm.ticks();
        run(200);
        int amount = farmer.amount;
        double food = lord.stock[Stuff.FOOD.ordinal()];
        run(400);
        assertEquals(amount, farmer.amount);
        assertEquals(food, lord.stock[Stuff.FOOD.ordinal()], .001);
        assertEquals(farm.id, farmer.job, "The farmer keeps the farm");
        next();
        double before = lord.stock[Stuff.FOOD.ordinal()];
        run(900);
        assertTrue(lord.stock[Stuff.FOOD.ordinal()] > before);
    }

    @Test
    void theRiversFreezeButNotTheSea() {
        int[] river = river();
        assertFalse(realm.isOpen(river[0], river[1]));
        assertTrue(realm.isWater(river[0], river[1]));
        realm.season = Season.WINTER;
        realm.seasonAt = realm.ticks();
        run(250);
        assertTrue(realm.isFrozen);
        assertTrue(realm.isOpen(river[0], river[1]));
        assertFalse(realm.isWater(river[0], river[1]));
        for (int tile = 0; tile < realm.land.length; tile++) if (realm.land[tile] == Terrain.SEA) assertFalse(realm.isOpen(tile % realm.size, tile / realm.size));
    }

    @Test
    void nobodyDrownsWhenTheIceMelts() {
        int[] river = river();
        realm.season = Season.WINTER;
        realm.skies.freeze();
        Unit soldier = realm.add(P, Kind.MILITIA, river[0] + .5, river[1] + .5);
        next();
        assertFalse(realm.isFrozen);
        assertTrue(realm.isOpen(soldier.tileX(), soldier.tileY()));
        assertTrue(soldier.hp > 0);
    }

    @Test
    void aShipLeavesTheIce() {
        int[] river = null;
        for (int tile = 0; tile < realm.land.length && river == null; tile++) if (realm.land[tile] == Terrain.WATER) river = new int[]{tile % realm.size, tile / realm.size};
        Unit ship = realm.add(P, Kind.FISHING_BOAT, river[0] + .5, river[1] + .5);
        realm.skies.freeze();
        assertEquals(Terrain.SEA, realm.terrain(ship.tileX(), ship.tileY()));
    }

    @Test
    void aFestivalPaysOneTime() {
        next();
        assertEquals(Season.SUMMER, realm.season);
        int gems = lord.gems;
        lord.did(Duty.FIGHT, Season.SUMMER.amount(lord));
        run(20);
        assertTrue(lord.isFeastDone);
        assertTrue(lord.gems >= gems + Season.SUMMER.gems);
        assertEquals(1, lord.feasts);
        lord.did(Duty.FIGHT, 100);
        run(20);
        assertEquals(1, lord.feasts);
        next();
        assertFalse(lord.isFeastDone, "The next season has its own festival");
    }

    @Test
    void everyWeatherFitsItsSeason() {
        for (Season season : Season.values()) {
            for (int i = 0; i < 300; i++) {
                Weather weather = Weather.roll(season, realm.skyLuck);
                assertEquals(season == Season.WINTER, weather == Weather.SNOW || season == Season.WINTER, season + " " + weather);
                if (season == Season.WINTER) assertTrue(weather == Weather.SNOW || weather == Weather.CLEAR);
            }
        }
    }

    @Test
    void theRivalsLiveThroughTheWinter() {
        Realm other = new Realm(11, Realm.SIZE, 3, Level.NORMAL);
        int[] atFrost = null;
        for (int i = 0; i < 12_500; i++) {
            other.advance();
            if (other.season == Season.WINTER && atFrost == null) atFrost = other.lords.stream().skip(1).mapToInt(other::score).toArray();
            if (other.season != Season.WINTER || other.ticks() - other.seasonAt != 600) continue;
            for (Unit unit : other.units.values()) {
                if (unit.owner > 0 && unit.kind == Kind.VILLAGER && unit.job != 0) assertNotNull(unit.jobGrowth, "Nobody waits on a farm");
            }
        }
        assertEquals(Season.SPRING, other.season);
        for (Lord rival : other.lords.subList(1, 4)) {
            assertFalse(rival.isFallen);
            assertTrue(other.score(rival) > atFrost[rival.id - 1], "The town grows in the winter too");
        }
        assertTrue(other.units.values().stream().filter(u -> u.owner > 0 && u.kind == Kind.VILLAGER && u.job != 0 && u.jobGrowth == null).count() >= 5, "Farmers are back");
    }

    @Test
    void anOldGameStartsInTheSpringAndGetsEverythingNew(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v9.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Storage storage = new Storage(folder);
        Realm old = storage.loadRealm().orElseThrow();
        Lord town = old.lords.getFirst();
        assertEquals(Season.SPRING, old.season);
        assertTrue(town.pets.isEmpty() && town.eggs.isEmpty() && town.finds.isEmpty());
        assertNull(town.hunt);
        assertNotNull(RealmView.state(old, P, 0).get("season"));
        for (int i = 0; i < 3000; i++) old.advance();
        assertTrue(old.night.nextAt > 0, "The red moon has a time now");
        storage.saveRealm(old);
        Realm again = storage.loadRealm().orElseThrow();
        for (int i = 0; i < 3000; i++) {
            old.advance();
            again.advance();
        }
        assertEquals(old.season, again.season);
        assertEquals(old.weather, again.weather);
        assertEquals(old.units.size(), again.units.size());
        assertEquals(RealmView.state(old, P, 0).get("medals"), RealmView.state(again, P, 0).get("medals"));
    }
}
