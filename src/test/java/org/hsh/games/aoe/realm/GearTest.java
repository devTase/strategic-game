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
import java.util.stream.IntStream;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The inventory: buffs, the best things for the heroes, the smith and the materials. */
class GearTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(7);
    private final Lord lord = realm.lords.getFirst();

    private Reply order(Order order) {
        return realm.execute(P, order);
    }

    private Hero hero(Champion champion) {
        Hero hero = new Hero(champion);
        lord.heroes.add(hero);
        return hero;
    }

    private Gear thing(int id, Slot slot, Rarity rarity, int power, Trait... traits) {
        Gear gear = new Gear(id, slot, rarity, power, List.of(traits));
        lord.bag.add(gear);
        return gear;
    }

    private void refused(String words, Order order) {
        List<Gear> bag = List.copyOf(lord.bag);
        int[] parts = lord.parts.clone();
        double gold = gold();
        int heroes = lord.heroes.size();
        Reply reply = order(order);
        assertFalse(reply.ok());
        assertTrue(reply.text().contains(words), reply.text());
        assertEquals(bag, lord.bag);
        assertArrayEquals(parts, lord.parts);
        assertEquals(gold, gold());
        assertEquals(heroes, lord.heroes.size());
    }

    private double gold() {
        return lord.stock[Stuff.GOLD.ordinal()];
    }

    private int part(Part part) {
        return lord.parts[part.ordinal()];
    }

    private void smith() {
        Site centre = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
        realm.raise(P, Structure.BLACKSMITH, centre.x + 6, centre.y + 2);
    }

    @Test
    void theRarestAndStrongestHeroGetsTheBestThings() {
        Hero odo = hero(Champion.ODO);
        Hero berta = hero(Champion.BERTA);
        berta.level = 9;
        Hero rare = hero(first(Rarity.LEGENDARY));
        Gear best = thing(1, Slot.WEAPON, Rarity.LEGENDARY, 12);
        Gear good = thing(2, Slot.WEAPON, Rarity.EPIC, 8);
        Gear poor = thing(3, Slot.WEAPON, Rarity.COMMON, 2);
        assertTrue(order(new Order.EquipBest(null)).ok());
        assertEquals(best, rare.gear.get(Slot.WEAPON));
        assertEquals(good, berta.gear.get(Slot.WEAPON));
        assertEquals(poor, odo.gear.get(Slot.WEAPON));
        assertTrue(lord.bag.isEmpty());
        Gear better = thing(4, Slot.WEAPON, Rarity.LEGENDARY, 13);
        assertTrue(order(new Order.EquipBest(null)).ok());
        assertEquals(List.of(better, best, good), List.of(rare.gear.get(Slot.WEAPON), berta.gear.get(Slot.WEAPON), odo.gear.get(Slot.WEAPON)), "what one hero puts back is for the next one");
        assertEquals(List.of(poor), lord.bag);
        refused("nothing better", new Order.EquipBest(null));
    }

    @Test
    void theBestThingsForOneHeroStayAwayFromTheOthers() {
        Hero odo = hero(Champion.ODO);
        Hero berta = hero(Champion.BERTA);
        berta.gear.put(Slot.BOOTS, new Gear(1, Slot.BOOTS, Rarity.LEGENDARY, 12));
        refused("nothing better", new Order.EquipBest(Champion.ODO));
        refused("not in your town", new Order.EquipBest(Champion.CEDRIC));
        Gear plain = thing(2, Slot.CHARM, Rarity.RARE, 5);
        Gear strong = thing(3, Slot.CHARM, Rarity.RARE, 4, new Trait(Buff.ATTACK, 7));
        assertTrue(order(new Order.EquipBest(Champion.ODO)).ok());
        assertEquals(strong, odo.gear.get(Slot.CHARM), "the buffs count too");
        assertEquals(List.of(plain), lord.bag);
        assertEquals(1, berta.gear.size());
    }

    @Test
    void aBuffHelpsOnlyAgainstItsMonsters() {
        Site centre = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
        realm.raise(P, Structure.HERO_HALL, centre.x + 6, centre.y + 2);
        Hero odo = hero(Champion.ODO);
        assertTrue(order(new Order.Summon(Champion.ODO)).ok());
        Unit unit = realm.units.get(odo.unit);
        odo.level = Hero.MAX_LEVEL;
        Unit wolf = realm.add(Realm.WILD, Kind.WOLF, 5, 5);
        Unit bandit = realm.add(Realm.WILD, Kind.BANDIT, 5, 5);
        int before = realm.might.damage(unit, wolf);
        double inDungeon = realm.might.blow(unit, Kind.SPIDER_QUEEN);
        thing(1, Slot.CHARM, Rarity.EPIC, 7, new Trait(Buff.BEASTS, 50));
        assertTrue(order(new Order.Equip(Champion.ODO, 1)).ok());
        assertEquals(before * 1.5, realm.might.damage(unit, wolf), 1);
        assertEquals(before, realm.might.damage(unit, bandit));
        assertEquals(inDungeon * 1.5, realm.might.blow(unit, Kind.SPIDER_QUEEN), .01);
    }

    @Test
    void eachBossAndEachEnemyHasABuffAndAMaterial() {
        for (Boss boss : Boss.values()) assertTrue(Buff.BOSSES.isAgainst(boss.kind));
        for (Kind kind : Kind.values()) {
            if (kind.home != null || kind.isTame() || kind == Kind.HERO || kind == Kind.DEER || kind == Kind.LURKER) continue;
            assertTrue(Arrays.stream(Buff.values()).anyMatch(b -> b.isAgainst(kind)), kind + " has no buff");
        }
        assertFalse(Buff.BEASTS.isAgainst(Kind.VILLAGER) || Buff.SOLDIERS.isAgainst(Kind.WOLF));
    }

    @Test
    void theNumbersOfAHeroGrowWithTheBuffs() {
        Hero odo = hero(Champion.ODO);
        int hp = odo.hp();
        int attack = odo.attack();
        int armour = odo.armour();
        double speed = odo.speed();
        odo.gear.put(Slot.CHARM, new Gear(1, Slot.CHARM, Rarity.LEGENDARY, 11, List.of(new Trait(Buff.HEALTH, 20), new Trait(Buff.ATTACK, 20), new Trait(Buff.ARMOUR, 2), new Trait(Buff.SPEED, 10))));
        assertEquals(hp * 1.2, odo.hp(), 1);
        assertEquals(attack * 1.2, odo.attack(), 1);
        assertEquals(armour + 2, odo.armour());
        assertEquals(speed * 1.1, odo.speed(), .001);
    }

    @Test
    void aRarerThingHasMoreAndStrongerBuffs() {
        for (Rarity rarity : List.of(Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY)) {
            for (int i = 0; i < 200; i++) {
                List<Trait> traits = Trait.roll(rarity, realm.random);
                assertEquals(Trait.sure(rarity), traits.stream().map(Trait::buff).distinct().count());
            }
        }
        long some = IntStream.range(0, 1000).filter(i -> !Trait.roll(Rarity.COMMON, realm.random).isEmpty()).count();
        assertTrue(some > 380 && some < 520, "common things with a buff " + some);
        for (Buff buff : Buff.values()) assertTrue(buff.amount(Rarity.LEGENDARY, .5) > buff.amount(Rarity.COMMON, .5), buff.name());
    }

    @Test
    void theSmithMakesAThingFromMaterials() {
        Order iron = new Order.Forge(Slot.WEAPON, Rarity.RARE);
        refused("blacksmith", iron);
        smith();
        refused(Part.IRON.label, iron);
        int[] price = Smithy.parts(Slot.WEAPON, Rarity.RARE);
        System.arraycopy(price, 0, lord.parts, 0, price.length);
        lord.stock[Stuff.GOLD.ordinal()] = Smithy.gold(Rarity.RARE) - 1;
        refused("1 more gold", iron);
        lord.stock[Stuff.GOLD.ordinal()] = Smithy.gold(Rarity.RARE);
        fill();
        refused("full", iron);
        lord.bag.clear();
        refused("Nobody can", new Order.Forge(Slot.WEAPON, Rarity.MYTHIC));
        assertTrue(order(iron).ok());
        Gear made = lord.bag.getFirst();
        assertEquals(List.of(Slot.WEAPON, Rarity.RARE, 1), List.of(made.slot(), made.rarity(), made.traits().size()));
        assertEquals(0, Arrays.stream(lord.parts).sum());
        assertEquals(0, gold());
    }

    private void fill() {
        while (lord.bag.size() < Fortune.BAG) thing(1000 + lord.bag.size(), Slot.CHARM, Rarity.COMMON, 1);
    }

    @Test
    void fourThingsBecomeABetterOne() {
        for (int i = 1; i <= 4; i++) thing(i, i == 3 ? Slot.BOOTS : Slot.WEAPON, Rarity.EPIC, 7);
        thing(5, Slot.WEAPON, Rarity.RARE, 5);
        refused("Choose 4", new Order.Fuse(List.of(1, 2, 3)));
        refused("Choose 4", new Order.Fuse(List.of(1, 2, 3, 3)));
        refused("Choose 4", new Order.Fuse(List.of(1, 2, 3, 99)));
        refused("same category", new Order.Fuse(List.of(1, 2, 3, 5)));
        fill();
        assertTrue(order(new Order.Fuse(List.of(3, 1, 2, 4))).ok(), "a full inventory has room for it");
        Gear made = lord.bag.getLast();
        assertEquals(List.of(Slot.BOOTS, Rarity.LEGENDARY, 3), List.of(made.slot(), made.rarity(), made.traits().size()));
        assertEquals(Fortune.BAG - 3, lord.bag.size());
        for (int i = 10; i < 14; i++) thing(i, Slot.WEAPON, Rarity.LEGENDARY, 11);
        refused("no better category", new Order.Fuse(List.of(10, 11, 12, 13)));
    }

    @Test
    void starDustChangesTheBuffs() {
        Gear old = thing(1, Slot.WEAPON, Rarity.COMMON, 3);
        refused(Part.DUST.label, new Order.Reforge(1));
        refused("not in your inventory", new Order.Reforge(2));
        lord.parts[Part.DUST.ordinal()] = 1;
        assertTrue(order(new Order.Reforge(1)).ok());
        Gear fresh = lord.bag.getFirst();
        assertEquals(List.of(1, old.power(), 1), List.of(fresh.id(), fresh.power(), fresh.traits().size()));
        assertEquals(0, part(Part.DUST));
    }

    @Test
    void someHeroesBecomeOneOfTheNextCategory() {
        Hero odo = hero(Champion.ODO);
        Hero berta = hero(Champion.BERTA);
        odo.level = 11;
        odo.stars = 1;
        lord.face = "hero:ODO";
        berta.gear.put(Slot.CHARM, new Gear(1, Slot.CHARM, Rarity.RARE, 5));
        Pet pet = new Pet(Beast.WOLF);
        pet.master = Champion.ODO;
        lord.pets.add(pet);
        assertEquals(3, odo.allCards(), "the first card and two for the star");
        assertTrue(order(new Order.Recycle(List.of(Champion.ODO, Champion.BERTA))).ok());
        assertNull(lord.hero(Champion.ODO));
        assertNull(lord.hero(Champion.BERTA));
        Hero fresh = lord.heroes.getFirst();
        assertEquals(Rarity.RARE, fresh.champion.rarity);
        assertEquals(5, fresh.level);
        assertEquals(1, lord.bag.size(), "the things stay in the town");
        assertNull(pet.master);
        assertTrue(order(new Order.Introduce("Rose", "hero:ODO")).ok(), "the player keeps the picture");
        for (int i = 0; i < 50; i++) realm.advance();
    }

    @Test
    void recyclingIsRefusedWithAReason() {
        Hero odo = hero(Champion.ODO);
        Hero berta = hero(Champion.BERTA);
        List<Champion> both = List.of(Champion.ODO, Champion.BERTA);
        refused("do not have", new Order.Recycle(List.of()));
        refused("do not have", new Order.Recycle(List.of(Champion.ODO, Champion.CEDRIC)));
        refused("4 cards", new Order.Recycle(both));
        refused("4 cards", new Order.Recycle(List.of(Champion.ODO, Champion.ODO, Champion.ODO, Champion.ODO)));
        odo.stars = 2;
        for (int away : new int[]{5, Hero.AWAY}) {
            berta.unit = away;
            refused("hall first", new Order.Recycle(both));
        }
        berta.unit = 0;
        Hero rare = hero(first(Rarity.RARE));
        refused("same category", new Order.Recycle(List.of(Champion.ODO, rare.champion)));
        Hero mythic = hero(first(Rarity.MYTHIC));
        refused("mythic", new Order.Recycle(List.of(mythic.champion)));
        fill();
        berta.gear.put(Slot.CHARM, new Gear(1, Slot.CHARM, Rarity.RARE, 5));
        refused("full", new Order.Recycle(both));
        lord.bag.clear();
        for (Champion champion : Champion.values()) if (champion.rarity == Rarity.RARE && lord.hero(champion) == null) hero(champion);
        for (Hero one : lord.heroes) if (one.champion.rarity == Rarity.RARE) one.stars = 5;
        refused("all stars", new Order.Recycle(both));
        rare.stars = 4;
        assertTrue(order(new Order.Recycle(both)).ok());
        assertEquals(1, rare.cards, "the only one who can get a card");
    }

    @Test
    void aHeroInTheArenaCannotLeave() {
        Realm map = new Realm(3, Realm.SMALL, 1, Level.EASY);
        Lord town = map.lords.getFirst();
        Hero odo = new Hero(Champion.ODO);
        odo.stars = 3;
        town.heroes.add(odo);
        Duel.Side side = new Duel.Side(P, new ArrayList<>(), 0);
        town.duel = new Duel(1, false, side, side, 0, 10);
        Reply reply = map.execute(P, new Order.Recycle(List.of(Champion.ODO)));
        assertTrue(reply.text().contains("arena"), reply.text());
        assertEquals(1, town.heroes.size());
    }

    @Test
    void allThingsAndAllMaterialsBecomeGold() {
        refused("not in your inventory", new Order.SellMany(List.of(1)));
        refused("no materials", new Order.SellParts(null));
        thing(1, Slot.WEAPON, Rarity.COMMON, 2);
        thing(2, Slot.WEAPON, Rarity.EPIC, 7);
        Gear left = thing(3, Slot.BOOTS, Rarity.RARE, 4);
        double before = gold();
        assertTrue(order(new Order.SellMany(List.of(1, 2, 2, 77))).ok());
        assertEquals(before + Rarity.COMMON.gold + Rarity.EPIC.gold, gold());
        assertEquals(List.of(left), lord.bag);
        lord.parts[Part.BONE.ordinal()] = 3;
        lord.parts[Part.HEART.ordinal()] = 1;
        before = gold();
        assertTrue(order(new Order.SellParts(Part.BONE)).ok());
        assertEquals(before + 3 * Part.BONE.gold, gold());
        assertTrue(order(new Order.SellParts(null)).ok());
        assertEquals(before + 3 * Part.BONE.gold + Part.HEART.gold, gold());
        assertEquals(0, Arrays.stream(lord.parts).sum());
    }

    /** Nobody makes gold without work: a thing costs more than it gives. */
    @Test
    void theSmithIsNoMint() {
        for (Slot slot : Slot.values()) {
            for (Rarity rarity : Rarity.values()) {
                if (rarity == Rarity.MYTHIC) continue;
                int[] parts = Smithy.parts(slot, rarity);
                int price = Smithy.gold(rarity) + Arrays.stream(Part.values()).mapToInt(p -> p.gold * parts[p.ordinal()]).sum();
                assertTrue(price > rarity.gold, slot + " " + rarity);
                if (rarity != Rarity.LEGENDARY) assertTrue(Smithy.FUSE * rarity.gold > Rarity.values()[rarity.ordinal() + 1].gold);
            }
        }
    }

    @Test
    void onlyThePlayerFindsMaterialsAndBuffs() {
        Realm map = new Realm(9, Realm.SMALL, 1, Level.NORMAL);
        for (Lord town : map.lords) {
            for (int i = 0; i < 40; i++) {
                new Battle(map).hit(map.add(Realm.WILD, Kind.BANDIT, 5, 5), 1000, null, town.id, 0);
                map.fortune.open(town, true, -1, -1);
            }
        }
        Lord player = map.lords.getFirst();
        Lord rival = map.lords.get(1);
        int iron = player.parts[Part.IRON.ordinal()];
        assertTrue(iron > 10 && iron < 35, "iron " + iron);
        assertTrue(player.bag.stream().noneMatch(g -> g.traits().isEmpty()));
        assertEquals(0, Arrays.stream(rival.parts).sum());
        assertTrue(rival.bag.stream().allMatch(g -> g.traits().isEmpty()));
        assertEquals(24, IntStream.range(0, 100).map(i -> { map.fortune.open(rival, true, -1, -1); return rival.bag.size(); }).max().orElseThrow());
    }

    @Test
    void aBossLeavesMaterialsForEachPartOfTheWork() {
        Realm map = new Realm(9, Realm.SMALL, 1, Level.NORMAL);
        Lord player = map.lords.getFirst();
        Unit titan = map.add(Realm.WILD, Kind.TREANT, 5, 5);
        titan.harm(P, 1000);
        new Battle(map).hit(titan, 5000, null, 1, 0);
        assertEquals(1, player.parts[Part.HEART.ordinal()], "a friend hits last");
        assertTrue(player.parts[Part.DUST.ordinal()] > 0);
        new Battle(map).hit(map.add(Realm.WILD, Kind.TREANT, 5, 5), 5000, null, 1, 0);
        assertEquals(1, player.parts[Part.HEART.ordinal()], "the player did nothing");
    }

    @Test
    void theThingsOfAnOldSaveGetBuffs(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v9.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Storage storage = new Storage(folder);
        Realm old = storage.loadRealm().orElseThrow();
        List<Gear> own = things(old.lords.getFirst());
        assertFalse(own.isEmpty());
        assertTrue(own.stream().filter(g -> g.rarity() != Rarity.COMMON).noneMatch(g -> g.traits().isEmpty()));
        for (Lord rival : old.lords.subList(1, old.lords.size())) {
            assertTrue(things(rival).stream().allMatch(g -> g.traits().isEmpty()));
            assertEquals(Part.values().length, rival.parts.length);
        }
        for (int i = 0; i < 100; i++) old.advance();
        List<Gear> kept = things(old.lords.getFirst());
        storage.saveRealm(old);
        assertEquals(kept, things(storage.loadRealm().orElseThrow().lords.getFirst()), "they do not change again");
    }

    private static List<Gear> things(Lord lord) {
        List<Gear> all = new ArrayList<>(lord.bag);
        for (Hero hero : lord.heroes) all.addAll(hero.gear.values());
        return all;
    }

    private static Champion first(Rarity rarity) {
        return Arrays.stream(Champion.values()).filter(c -> c.rarity == rarity).findFirst().orElseThrow();
    }
}
