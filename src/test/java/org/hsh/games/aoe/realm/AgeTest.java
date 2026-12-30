package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

/** The ten ages, the blacksmith, the market and the way to a larger land. */
class AgeTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(7);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = centre(realm);

    private static Site centre(Realm realm) {
        return realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply order(Order order) {
        return realm.execute(P, order);
    }

    private void rich() {
        java.util.Arrays.fill(lord.stock, 50_000);
    }

    @Test
    void eachAgeGivesSomethingNew() {
        assertEquals(10, Age.values().length);
        for (Age age : Age.values()) {
            if (age == Age.DARK) continue;
            Age before = Age.values()[age.ordinal() - 1];
            boolean hasNew = java.util.Arrays.stream(Structure.values()).anyMatch(s -> s.age == age) || java.util.Arrays.stream(Kind.values()).anyMatch(k -> k.age == age && k.home != null);
            assertTrue(hasNew || age.heroes > before.heroes || age.bonus > before.bonus, age.label);
            assertTrue(age.price.sum() > before.price.sum() && age.people >= before.people, age.label);
        }
    }

    @Test
    void anAgeDoesNotWaitBehindAVillagerWithoutRoom() {
        rich();
        realm.raise(P, Structure.BARRACKS, centre.x + 6, centre.y + 6);
        realm.raise(P, Structure.MILL, centre.x + 12, centre.y + 6);
        while (realm.people(P) < realm.room(P)) realm.add(P, Kind.MILITIA, centre.x - .5, centre.y + 1.5);
        assertTrue(order(new Order.Train(centre.id, Kind.VILLAGER)).ok());
        run(10);
        centre.level = Upgrades.last(Age.DARK);
        assertTrue(order(new Order.Advance(centre.id)).ok());
        run(Age.FEUDAL.ticks + 10);
        assertEquals(Age.FEUDAL, lord.age);
        assertEquals(1, centre.queue.size(), "the villager still waits");
    }

    @Test
    void anAgeNeedsTheBuildingsOfTheOneBefore() {
        rich();
        centre.level = Upgrades.last(Age.DARK);
        assertFalse(order(new Order.Advance(centre.id)).ok());
        Site[] places = new Site[3];
        int i = 0;
        for (Structure structure : List.of(Structure.BARRACKS, Structure.MILL)) places[i++] = realm.raise(P, structure, centre.x + 6 * i, centre.y + 6);
        assertTrue(order(new Order.Advance(centre.id)).ok());
        assertFalse(order(new Order.Advance(centre.id)).ok(), "one age after the other");
        run(Age.FEUDAL.ticks + 10);
        assertEquals(Age.FEUDAL, lord.age);
        Reply reply = order(new Order.Advance(centre.id));
        assertFalse(reply.ok());
        assertTrue(reply.text().contains("two of these"), reply.text());
    }

    @Test
    void theBlacksmithMakesSoldiersStronger() {
        rich();
        Site smith = realm.raise(P, Structure.BLACKSMITH, centre.x + 6, centre.y + 6);
        assertFalse(order(new Order.Research(smith.id, Craft.BLADES)).ok());
        lord.age = Age.GUILDS;
        assertTrue(order(new Order.Research(smith.id, Craft.BLADES)).ok());
        assertFalse(order(new Order.Research(smith.id, Craft.BLADES)).ok());
        run(Craft.BLADES.ticks(1) + 10);
        assertEquals(1, lord.craft(Craft.BLADES));
        assertFalse(order(new Order.Research(smith.id, Craft.BLADES)).ok(), "the next level needs a later age");
        lord.age = Age.GOLDEN;
        for (int level = 2; level <= Craft.LEVELS; level++) {
            assertTrue(order(new Order.Research(smith.id, Craft.BLADES)).ok());
            run(Craft.BLADES.ticks(level) + 10);
        }
        assertFalse(order(new Order.Research(smith.id, Craft.BLADES)).ok());
    }

    @Test
    void theMarketIsNeverAWayToMakeGoldFromNothing() {
        assertFalse(order(new Order.Trade(Stuff.WOOD, true)).ok());
        realm.raise(P, Structure.MARKET, centre.x + 6, centre.y + 6);
        rich();
        assertFalse(order(new Order.Trade(Stuff.GOLD, false)).ok());
        double before = lord.stock[Stuff.GOLD.ordinal()];
        for (int round = 0; round < 20; round++) {
            for (int i = 0; i < 10; i++) assertTrue(order(new Order.Trade(Stuff.WOOD, true)).ok());
            for (int i = 0; i < 10; i++) assertTrue(order(new Order.Trade(Stuff.WOOD, false)).ok());
            for (int i = 0; i < 10; i++) assertTrue(order(new Order.Trade(Stuff.WOOD, false)).ok());
            for (int i = 0; i < 10; i++) assertTrue(order(new Order.Trade(Stuff.WOOD, true)).ok());
        }
        assertEquals(50_000, lord.stock[Stuff.WOOD.ordinal()]);
        assertTrue(lord.stock[Stuff.GOLD.ordinal()] < before);
    }

    @Test
    void aTownMovesToTheLargeLandWithEverythingThatItHas() {
        LongStream.of(1, 2).parallel().forEach(seed -> {
            Steward steward = new Steward(new Realm(seed));
            steward.play(12_000);
            Realm small = steward.realm;
            Lord before = small.lords.getFirst();
            int people = small.people(P);
            long buildings = small.sites.values().stream().filter(s -> s.owner == P).count();
            double[] stock = before.stock.clone();
            assertTrue(small.isSmall());
            Realm large = small.widen(seed, Realm.SIZE, Realm.MAX_RIVALS, Level.NORMAL);
            Lord after = large.lords.getFirst();
            assertEquals(Realm.SIZE, large.size);
            assertFalse(large.isSmall());
            assertEquals(people, large.people(P));
            assertEquals(buildings, large.sites.values().stream().filter(s -> s.owner == P).count());
            assertArrayEquals(stock, after.stock);
            assertEquals(before.heroes.size(), after.heroes.size());
            for (Unit unit : large.units.values()) assertTrue(large.isInside(unit.tileX(), unit.tileY()));
            Unit walker = large.units.values().stream().filter(u -> u.owner == P && u.kind != Kind.HERO).findFirst().orElseThrow();
            for (Site site : large.sites.values()) {
                if (site.structure == Structure.TOWN_CENTER) assertTrue(large.route(walker, site.x, site.y, site.structure.size, 1), "way to " + site.owner + " on map " + seed);
            }
            for (int i = 0; i < 6000; i++) large.advance();
            assertTrue(large.people(P) >= people - 5, "the rivals do not attack at once");
        });
    }
}
