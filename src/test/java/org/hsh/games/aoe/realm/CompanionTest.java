package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** What only one companion can do, and the eggs that they come from. */
class CompanionTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private Unit hero;
    private Site centre;

    @BeforeEach
    void aHeroIsOnTheMap() {
        realm.rivals.clear();
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        centre = realm.sites.values().stream().filter(s -> s.owner == P).findFirst().orElseThrow();
        lord.heroes.add(new Hero(Champion.values()[0]));
        realm.summon(lord.heroes.getFirst(), centre);
        hero = realm.units.get(lord.heroes.getFirst().unit);
        realm.season = Season.SUMMER;
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Unit have(Beast beast) {
        Pet pet = new Pet(beast);
        pet.master = lord.heroes.getFirst().champion;
        lord.pets.add(pet);
        run(10);
        Unit unit = realm.units.get(pet.unit);
        unit.x = hero.x;
        unit.y = hero.y;
        return unit;
    }

    private Unit foe(Kind kind) {
        return realm.add(Realm.WILD, kind, hero.x, hero.y);
    }

    private double goldForAWolf() {
        double before = lord.stock[Stuff.GOLD.ordinal()];
        realm.battle().hit(foe(Kind.WOLF), 1000, hero, P, hero.id);
        return lord.stock[Stuff.GOLD.ordinal()] - before;
    }

    @Test
    void theRavenFindsGold() {
        double without = goldForAWolf();
        have(Beast.RAVEN);
        assertEquals(without + 2, goldForAWolf(), 1e-9);
    }

    @Test
    void theBadgerHelpsTheVillagers() {
        Unit villager = realm.add(P, Kind.VILLAGER, hero.x, hero.y);
        int without = realm.might.pace(villager, Stuff.FOOD, 1000);
        have(Beast.BADGER);
        villager.x = hero.x;
        villager.y = hero.y;
        assertTrue(realm.might.pace(villager, Stuff.FOOD, 1000) < without);
    }

    @Test
    void theOwlTeachesItsHero() {
        Hero one = lord.heroes.getFirst();
        goldForAWolf();
        int without = one.experience;
        have(Beast.OWL);
        one.experience = 0;
        goldForAWolf();
        assertTrue(one.experience > without, one.experience + " > " + without);
    }

    @Test
    void theBoarHitsHarderWhenItIsHurt() {
        Unit boar = have(Beast.BOAR);
        Unit enemy = foe(Kind.TROLL);
        int healthy = realm.might.damage(boar, enemy);
        boar.hp = 5;
        assertTrue(realm.might.damage(boar, enemy) > healthy);
    }

    @Test
    void theLynxSeesFarForTheSquad() {
        Unit soldier = realm.add(P, Kind.MILITIA, hero.x, hero.y);
        soldier.squad = hero.squad = 1;
        assertEquals(0, realm.stable.knacks.sight(soldier));
        have(Beast.LYNX);
        assertEquals(2, realm.stable.knacks.sight(soldier));
        assertEquals(2, realm.stable.knacks.sight(hero));
        soldier.squad = 2;
        assertEquals(0, realm.stable.knacks.sight(soldier));
    }

    @Test
    void theTortoiseTakesAPartOfTheHits() {
        int before = hero.hp;
        realm.battle().hit(hero, 20, null, Realm.WILD, 0);
        assertEquals(before - 20, hero.hp);
        Unit tortoise = have(Beast.TORTOISE);
        before = hero.hp = hero.maxHp();
        int shell = tortoise.hp;
        realm.battle().hit(hero, 20, null, Realm.WILD, 0);
        assertEquals(before - 15, hero.hp);
        assertEquals(shell - 5, tortoise.hp);
    }

    @Test
    void theToadPoisons() {
        Unit toad = have(Beast.TOAD);
        Unit troll = foe(Kind.TROLL);
        realm.stable.knacks.bite(toad, troll);
        int before = troll.hp;
        realm.stable.knacks.check(lord);
        assertEquals(before - 2, troll.hp);
        run(Knacks.POISON_TICKS * 2);
        toad.pet.victimUntil = 0;
        before = troll.hp;
        realm.stable.knacks.check(lord);
        assertEquals(before, troll.hp);
    }

    @Test
    void theRamBreaksWalls() {
        Site theirs = realm.sites.values().stream().filter(s -> s.owner == 1).findFirst().orElseThrow();
        int without = realm.might.damage(hero, theirs);
        have(Beast.RAM);
        assertTrue(realm.might.damage(hero, theirs) > without);
    }

    @Test
    void theGolemRepairs() {
        centre.hp = 100;
        run(10);
        assertEquals(100, centre.hp);
        Unit golem = have(Beast.GOLEM);
        golem.x = centre.centreX();
        golem.y = centre.centreY();
        realm.stable.knacks.check(lord);
        assertTrue(centre.hp > 100);
    }

    @Test
    void theFoxBringsThePowerBack() {
        Hero one = lord.heroes.getFirst();
        assertEquals(100, realm.stable.knacks.rest(lord, one, 100));
        have(Beast.FOX);
        assertEquals(85, realm.stable.knacks.rest(lord, one, 100));
    }

    @Test
    void theSerpentSlowsEnemies() {
        Unit wolf = foe(Kind.WOLF);
        double without = realm.might.speed(wolf);
        have(Beast.SERPENT);
        wolf.x = hero.x;
        wolf.y = hero.y;
        assertEquals(without * .8, realm.might.speed(wolf), 1e-9);
        assertEquals(Kind.HERO.speed, realm.might.speed(hero), .1);
    }

    @Test
    void theUnicornGivesArmour() {
        int without = realm.might.armour(hero);
        have(Beast.UNICORN);
        assertEquals(without + 1, realm.might.armour(hero));
    }

    @Test
    void thePhoenixLiftsItsHeroOneTime() {
        Unit phoenix = have(Beast.PHOENIX);
        realm.battle().hit(hero, 10_000, null, Realm.WILD, 0);
        assertTrue(realm.units.containsKey(hero.id));
        assertEquals(hero.maxHp() * 30 / 100, hero.hp);
        assertFalse(realm.units.containsKey(phoenix.id), "It rests");
        realm.battle().hit(hero, 10_000, null, Realm.WILD, 0);
        assertFalse(realm.units.containsKey(hero.id));
    }

    @Test
    void theGrumblerStopsEnemies() {
        Unit troll = foe(Kind.TROLL);
        realm.stable.knacks.check(lord);
        assertEquals(0, troll.frozenUntil);
        Unit grumbler = have(Beast.GRUMBLER);
        troll.x = grumbler.x;
        troll.y = grumbler.y;
        grumbler.pet.burpAt = 0;
        realm.stable.knacks.check(lord);
        assertTrue(troll.frozenUntil > realm.ticks());
    }

    @Test
    void eachCategoryHasAnimalsAndEggsGiveEachOne() {
        assertEquals(21, Beast.values().length);
        assertFalse(Beast.of(Beast.SOOT.rarity).contains(Beast.SOOT), "the hearth cat comes only from the story");
        int egg = 0;
        for (Rarity rarity : new Rarity[] {Rarity.COMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY}) {
            List<Beast> all = Beast.of(rarity);
            assertTrue(all.size() >= 4, rarity.toString());
            for (int i = 0; i <= all.size(); i++) {
                lord.eggs.add(new Egg(++egg, rarity, 0));
                assertTrue(realm.execute(P, new Order.Hatch(egg)).ok());
            }
            assertTrue(all.stream().allMatch(b -> lord.pet(b) != null), rarity.toString());
            assertEquals(1, all.stream().filter(b -> lord.pet(b).level > 1).count(), "One more egg teaches one of them");
        }
        assertEquals(Beast.values().length - 1, lord.pets.size());
        assertTrue(Arrays.stream(Beast.values()).allMatch(b -> b.kind.isTame() && b.effects().size() == 3));
    }

    @Test
    void aSecondEggTeachesTheOneThatIsBehind() {
        for (Beast beast : Beast.of(Rarity.EPIC)) realm.stable.join(lord, beast);
        for (int i = 0; i < 2; i++) {
            lord.eggs.add(new Egg(i, Rarity.EPIC, 0));
            realm.execute(P, new Order.Hatch(i));
        }
        assertEquals(2, Beast.of(Rarity.EPIC).stream().filter(b -> lord.pet(b).level > 1).count());
    }

    @Test
    void aRivalGetsNothingFromACompanion() {
        Unit villager = realm.add(1, Kind.VILLAGER, hero.x, hero.y);
        int pace = realm.might.pace(villager, Stuff.FOOD, 1000);
        have(Beast.BADGER);
        villager.x = hero.x;
        villager.y = hero.y;
        assertEquals(pace, realm.might.pace(villager, Stuff.FOOD, 1000));
        assertTrue(realm.lords.get(1).pets.isEmpty());
    }

    @Test
    void anOldGameOpensAndTakesTheNewAnimals(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v9.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Storage storage = new Storage(folder);
        Realm old = storage.loadRealm().orElseThrow();
        for (Beast beast : Beast.values()) old.stable.join(old.lords.getFirst(), beast);
        storage.saveRealm(old);
        Realm again = storage.loadRealm().orElseThrow();
        for (int i = 0; i < 1000; i++) again.advance();
        assertEquals(Beast.values().length, again.lords.getFirst().pets.size());
        assertNotNull(RealmView.state(again, P, 0).get("pets"));
    }
}
