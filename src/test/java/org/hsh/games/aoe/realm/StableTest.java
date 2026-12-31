package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Eggs and the animals from them. */
class StableTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private Unit hero;

    @BeforeEach
    void aHeroIsOnTheMap() {
        realm.rivals.clear();
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        Site centre = realm.sites.values().stream().filter(s -> s.owner == P).findFirst().orElseThrow();
        lord.heroes.add(new Hero(Champion.values()[0]));
        realm.summon(lord.heroes.getFirst(), centre);
        hero = realm.units.get(lord.heroes.getFirst().unit);
        realm.season = Season.SUMMER;
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Pet have(Beast beast) {
        Pet pet = new Pet(beast);
        pet.master = lord.heroes.getFirst().champion;
        lord.pets.add(pet);
        run(10);
        return pet;
    }

    @Test
    void anEggNeedsTimeOrGems() {
        lord.eggs.add(new Egg(7, Rarity.COMMON, realm.ticks() + 1200));
        lord.gems = 0;
        assertFalse(realm.execute(P, new Order.Hatch(7)).ok());
        assertEquals(1, lord.eggs.size());
        lord.gems = 10;
        assertTrue(realm.execute(P, new Order.Hatch(7)).ok());
        assertEquals(8, lord.gems);
        assertTrue(lord.eggs.isEmpty());
        assertEquals(Rarity.COMMON, lord.pets.getFirst().beast.rarity);
        assertFalse(realm.execute(P, new Order.Hatch(7)).ok());
    }

    @Test
    void aReadyEggIsFreeAndTheTimeAwayHelps() {
        lord.gems = 0;
        lord.eggs.add(new Egg(1, Rarity.EPIC, realm.ticks() + Egg.TICKS[2]));
        realm.rest(3600);
        assertTrue(realm.execute(P, new Order.Hatch(1)).ok());
        assertEquals(Rarity.EPIC, lord.pets.getFirst().beast.rarity);
    }

    @Test
    void aSecondAnimalOfTheSameTypeTeachesTheFirst() {
        for (int i = 0; i < 2 * Beast.of(Rarity.LEGENDARY).size(); i++) {
            lord.eggs.add(new Egg(i, Rarity.LEGENDARY, 0));
            assertTrue(realm.execute(P, new Order.Hatch(i)).ok());
        }
        assertEquals(Beast.of(Rarity.LEGENDARY).size(), lord.pets.size());
        assertTrue(lord.pets.stream().allMatch(p -> p.level > 1));
    }

    @Test
    void theAnimalFollowsItsHeroAndNeedsNoRoom() {
        int people = realm.people(P);
        Pet pet = have(Beast.WOLF);
        Unit wolf = realm.units.get(pet.unit);
        assertNotNull(wolf);
        assertEquals(people, realm.people(P));
        assertTrue(realm.execute(P, new Order.Move(List.of(hero.id), hero.x + 14, hero.y)).ok());
        run(250);
        assertTrue(Math.hypot(wolf.x - hero.x, wolf.y - hero.y) < 6);
        assertFalse(realm.execute(P, new Order.Move(List.of(wolf.id), 5, 5)).ok(), "It takes no orders");
        assertFalse(realm.execute(P, new Order.Remove(wolf.id)).ok());
        assertTrue(realm.execute(P, new Order.Form(1, List.of(hero.id, wolf.id))).ok());
        assertEquals(1, realm.quests.units(lord, 1).size());
    }

    @Test
    void itFightsBesideItsHeroAndLearns() {
        Pet pet = have(Beast.GRIFFIN);
        Unit wolf = realm.add(Realm.WILD, Kind.WOLF, hero.x + 3, hero.y);
        run(300);
        assertFalse(realm.units.containsKey(wolf.id));
        assertTrue(pet.experience > 0 || pet.level > 1);
    }

    @Test
    void itGrowsUpInThreeStages() {
        Pet pet = have(Beast.DRAKE);
        int hp = pet.hp();
        assertEquals("Baby Dragon", pet.name());
        realm.stable.teach(lord, pet, 600);
        assertEquals(1, pet.stage());
        assertTrue(pet.hp() > hp * 1.4);
        assertEquals(Beast.DRAKE, lord.prizes.getLast().beast());
        realm.stable.teach(lord, pet, 100_000);
        assertEquals(Pet.MAX_LEVEL, pet.level);
        assertEquals("Dragon", pet.name());
        assertEquals(realm.units.get(pet.unit).maxHp(), realm.units.get(pet.unit).hp);
    }

    @Test
    void itRestsAfterADefeatAndGoesHomeWithItsHero() {
        Pet pet = have(Beast.BEAR);
        realm.remove(realm.units.get(pet.unit));
        run(100);
        assertEquals(0, pet.unit);
        run(600);
        assertTrue(realm.units.containsKey(pet.unit));
        int unit = pet.unit;
        realm.remove(hero);
        run(10);
        assertFalse(realm.units.containsKey(unit));
        assertEquals(0, pet.unit);
    }

    @Test
    void twoHeroesChangeTheirAnimals() {
        lord.heroes.add(new Hero(Champion.values()[1]));
        Pet wolf = have(Beast.WOLF);
        Pet stag = new Pet(Beast.STAG);
        stag.master = Champion.values()[1];
        lord.pets.add(stag);
        assertTrue(realm.execute(P, new Order.Follow(Beast.STAG, Champion.values()[0])).ok());
        assertEquals(Champion.values()[1], wolf.master);
        run(10);
        assertTrue(realm.units.containsKey(stag.unit));
        assertFalse(realm.units.containsKey(wolf.unit), "Its hero is in the hall");
        assertTrue(realm.execute(P, new Order.Follow(Beast.STAG, null)).ok());
        run(10);
        assertFalse(realm.units.containsKey(stag.unit));
        assertFalse(realm.execute(P, new Order.Follow(Beast.DRAKE, null)).ok());
    }

    @Test
    void theSecondChestHasAnEgg() {
        for (int i = 0; i < 2; i++) {
            Node chest = realm.nodeAt(hero.tileX(), hero.tileY()) == null ? realm.grow(Growth.CHEST, hero.tileX(), hero.tileY()) : null;
            assertNotNull(chest);
            run(2);
        }
        assertEquals(1, lord.eggs.size());
    }

    @Test
    void fullNestsGiveGems() {
        for (int i = 0; i < Stable.NESTS; i++) realm.stable.find(lord, false, -1, -1);
        int gems = lord.gems;
        realm.stable.find(lord, false, -1, -1);
        assertEquals(Stable.NESTS, lord.eggs.size());
        assertTrue(lord.gems > gems);
    }
}
