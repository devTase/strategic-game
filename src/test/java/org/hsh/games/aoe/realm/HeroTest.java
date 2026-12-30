package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/** Heroes, their things and the chests. */
class HeroTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(7);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
    private final Site hall = realm.raise(P, Structure.HERO_HALL, centre.x + 6, centre.y + 2);

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply order(Order order) {
        return realm.execute(P, order);
    }

    private Unit call(Champion champion) {
        lord.heroes.add(new Hero(champion));
        assertTrue(order(new Order.Summon(champion)).ok());
        return realm.units.get(lord.hero(champion).unit);
    }

    @Test
    void theFirstHeroComesWithTheHall() {
        Steward steward = new Steward(new Realm(7));
        steward.lord().stock[Stuff.GOLD.ordinal()] = 100;
        assertTrue(steward.build(Structure.HERO_HALL, centre.x - 7, centre.y).ok());
        for (int i = 0; i < 1500; i++) steward.realm.advance();
        assertEquals(1, steward.lord().heroes.size());
        assertEquals(Rarity.COMMON, steward.lord().heroes.getFirst().champion.rarity);
    }

    @Test
    void onlyAsManyHeroesAsTheAgeAllowsAreOnTheMap() {
        int people = realm.people(P);
        call(Champion.ODO);
        lord.heroes.add(new Hero(Champion.BERTA));
        assertFalse(order(new Order.Summon(Champion.ODO)).ok());
        assertFalse(order(new Order.Summon(Champion.BERTA)).ok());
        assertFalse(order(new Order.Summon(Champion.CEDRIC)).ok(), "this hero is not in the town");
        lord.age = Age.GUILDS;
        assertTrue(order(new Order.Summon(Champion.BERTA)).ok());
        assertEquals(people, realm.people(P), "a hero needs no house");
    }

    @Test
    void aHeroWhoFallsRestsAndKeepsLevelAndThings() {
        Unit unit = call(Champion.GARRICK);
        Hero hero = unit.hero;
        hero.level = 5;
        Gear sword = new Gear(1, Slot.WEAPON, Rarity.RARE, 5);
        lord.bag.add(sword);
        assertTrue(order(new Order.Equip(Champion.GARRICK, 1)).ok());
        realm.remove(unit);
        assertEquals(0, hero.unit);
        assertFalse(order(new Order.Summon(Champion.GARRICK)).ok());
        run(901);
        assertTrue(order(new Order.Summon(Champion.GARRICK)).ok());
        assertEquals(5, hero.level);
        assertEquals(sword, hero.gear.get(Slot.WEAPON));
    }

    @Test
    void aHeroLearnsFromAFightAndGetsStronger() {
        Unit unit = call(Champion.GARRICK);
        Hero hero = unit.hero;
        int hp = hero.hp();
        int attack = hero.attack();
        for (int i = 0; i < 8; i++) {
            Unit bandit = realm.add(Realm.WILD, Kind.BANDIT, unit.x + 1, unit.y);
            bandit.hp = 1;
            run(40);
        }
        assertTrue(hero.level > 1 || hero.experience > 0);
        hero.learn(500);
        assertTrue(hero.level > 1 && hero.hp() > hp && hero.attack() > attack);
        hero.learn(1_000_000);
        assertEquals(Hero.MAX_LEVEL, hero.level);
    }

    @Test
    void cardsOfAKnownHeroGiveStars() {
        Hero hero = new Hero(Champion.WYNN);
        int hp = hero.hp();
        assertFalse(hero.addCard());
        assertTrue(hero.addCard());
        assertEquals(1, hero.stars);
        assertTrue(hero.hp() > hp);
        for (int i = 0; i < 100; i++) hero.addCard();
        assertEquals(5, hero.stars);
        assertEquals(0, hero.cardsNeeded());
    }

    @Test
    void onlyAHeroOpensAChest() {
        Unit unit = call(Champion.HILDA);
        Node chest = realm.grow(Growth.CHEST, centre.x + 4, centre.y - 2);
        int villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow().id;
        assertFalse(order(new Order.Gather(List.of(villager), chest.id)).ok());
        assertTrue(order(new Order.Move(List.of(unit.id), chest.x + .5, chest.y + .5)).ok());
        run(300);
        assertFalse(realm.nodes.containsKey(chest.id));
        assertEquals(1, lord.chests);
        assertEquals(1, lord.prizes.size());
        assertTrue(lord.gems > 0);
    }

    @Test
    void chestsCostGoldOrGemsAndARoyalOneIsAlwaysRareOrBetter() {
        assertFalse(order(new Order.OpenChest(true)).ok());
        lord.stock[Stuff.GOLD.ordinal()] = Fortune.CHEST.gold() - 1;
        assertFalse(order(new Order.OpenChest(false)).ok());
        for (int i = 0; i < 200; i++) {
            lord.gems = Fortune.ROYAL_CHEST;
            assertTrue(order(new Order.OpenChest(true)).ok());
            Prize prize = lord.prizes.getLast();
            assertNotEquals(Rarity.COMMON, prize.hero() != null ? prize.hero().rarity : prize.gear().rarity());
        }
        assertEquals(Fortune.BAG, lord.bag.size(), "a full bag sells what does not fit");
        realm.remove(hall);
        lord.gems = Fortune.ROYAL_CHEST;
        assertFalse(order(new Order.OpenChest(true)).ok());
    }

    @Test
    void aNewThingChangesPlacesWithTheOldOne() {
        Unit unit = call(Champion.ODO);
        int hp = unit.hero.hp();
        Gear thin = new Gear(1, Slot.ARMOUR, Rarity.COMMON, 2);
        Gear thick = new Gear(2, Slot.ARMOUR, Rarity.EPIC, 8);
        lord.bag.addAll(List.of(thin, thick));
        assertTrue(order(new Order.Equip(Champion.ODO, 1)).ok());
        assertTrue(order(new Order.Equip(Champion.ODO, 2)).ok());
        assertEquals(List.of(thin), lord.bag);
        assertEquals(hp + thick.hp(), unit.hero.hp());
        assertEquals(unit.hero.hp(), unit.hp);
        assertFalse(order(new Order.SellGear(2)).ok(), "a hero wears it");
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        assertTrue(order(new Order.SellGear(1)).ok());
        assertEquals(gold + Rarity.COMMON.gold, lord.stock[Stuff.GOLD.ordinal()]);
    }

    @Test
    void aHeroGivesAThingBack() {
        Unit unit = call(Champion.ODO);
        int hp = unit.hero.hp();
        Gear coat = new Gear(1, Slot.ARMOUR, Rarity.EPIC, 8);
        lord.bag.add(coat);
        assertFalse(order(new Order.TakeOff(Champion.ODO, Slot.ARMOUR)).ok(), "the hero wears nothing");
        assertTrue(order(new Order.Equip(Champion.ODO, 1)).ok());
        unit.hp = unit.hero.hp() / 2;
        assertTrue(order(new Order.TakeOff(Champion.ODO, Slot.ARMOUR)).ok());
        assertEquals(List.of(coat), lord.bag);
        assertTrue(unit.hero.gear.isEmpty());
        assertEquals(hp, unit.hero.hp());
        assertEquals(hp / 2.0, unit.hp, 1, "the same part of the health");
        assertTrue(order(new Order.Equip(Champion.ODO, 1)).ok());
        assertEquals(unit.hero.hp() / 2.0, unit.hp, 2, "clothes do not heal");
        while (lord.bag.size() < Fortune.BAG) lord.bag.add(new Gear(10 + lord.bag.size(), Slot.CHARM, Rarity.COMMON, 1));
        assertFalse(order(new Order.TakeOff(Champion.ODO, Slot.ARMOUR)).ok(), "the bag is full");
        assertEquals(coat, unit.hero.gear.get(Slot.ARMOUR));
    }

    @Test
    void theChancesOfAllChestsAreComplete() {
        assertEquals(100, Arrays.stream(Rarity.values()).mapToInt(r -> r.normal).sum());
        assertEquals(100, Arrays.stream(Rarity.values()).mapToInt(r -> r.royal).sum());
        for (Rarity rarity : Rarity.values()) assertTrue(Arrays.stream(Champion.values()).anyMatch(c -> c.rarity == rarity));
    }

    @Test
    void aMythicHeroIsVeryRareAndOnlyForThePlayer() {
        Realm map = new Realm(9, Realm.SMALL, 1, Level.NORMAL);
        int[] mythic = new int[2];
        for (Lord town : map.lords) {
            for (int i = 0; i < 12_000; i++) {
                int before = town.heroes.stream().filter(h -> h.champion.rarity == Rarity.MYTHIC).mapToInt(h -> 1 + h.stars * 100 + h.cards).sum();
                map.fortune.open(town, true, -1, -1);
                if (town.heroes.stream().filter(h -> h.champion.rarity == Rarity.MYTHIC).mapToInt(h -> 1 + h.stars * 100 + h.cards).sum() != before) mythic[town.id]++;
            }
        }
        assertTrue(mythic[0] > 60 && mythic[0] < 140, "mythic heroes " + mythic[0]);
        assertEquals(0, mythic[1]);
        assertEquals(6, map.lords.getFirst().heroes.stream().filter(h -> h.champion.rarity == Rarity.MYTHIC).count());
        assertTrue(map.lords.getFirst().bag.stream().noneMatch(g -> g.rarity() == Rarity.MYTHIC));
    }

    @Test
    void enoughRunesCallANewMythicHeroEachTime() {
        Realm map = new Realm(9, Realm.SMALL, 1, Level.NORMAL);
        Lord town = map.lords.getFirst();
        Runes.find(map, town, Runes.NEED - 1, -1, -1);
        assertTrue(town.heroes.isEmpty());
        for (int i = 1; i <= 6; i++) {
            Runes.dungeon(map, town, -1, -1);
            assertEquals(i, town.heroes.stream().filter(h -> h.champion.rarity == Rarity.MYTHIC).count());
            Runes.find(map, town, Runes.NEED - 1, -1, -1);
        }
        assertEquals(Runes.NEED - 1, town.runes);
        Runes.dungeon(map, map.lords.get(1), -1, -1);
        assertEquals(0, map.lords.get(1).runes);
    }

    @Test
    void theLandHidesNewChestsButNotWithoutEnd() {
        Realm large = new Realm(3, Realm.SIZE, 0, Level.EASY);
        long start = large.nodes.values().stream().filter(n -> n.growth == Growth.CHEST).count();
        assertTrue(start >= 10, "chests " + start);
        IntStream.range(0, 60_000).forEach(i -> large.advance());
        long later = large.nodes.values().stream().filter(n -> n.growth == Growth.CHEST).count();
        assertTrue(later >= Realm.SIZE / 8 && later <= Math.max(start, Realm.SIZE / 8), "chests " + later);
    }
}
