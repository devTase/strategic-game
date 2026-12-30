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
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The powers of the heroes. */
class PowerTest {
    private static final int P = Realm.PLAYER;

    private Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private Lord lord = realm.lords.getFirst();
    private Site home;

    @BeforeEach
    void anEmptyTown() {
        realm.rivals.clear();
        realm.units.clear();
        home = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
        lord.known.fill();
        lord.view.fill();
        realm.taleAt = Integer.MAX_VALUE;
        realm.night.nextAt = Integer.MAX_VALUE;
    }

    private Unit hero(Champion champion) {
        Hero hero = new Hero(champion);
        lord.heroes.add(hero);
        Unit unit = add(P, Kind.HERO, 12, 12);
        unit.hero = hero;
        unit.hp = hero.hp();
        hero.unit = unit.id;
        return unit;
    }

    private Unit add(int owner, Kind kind, int dx, int dy) {
        int tile = realm.freeTile(home.x + dx, home.y + dy);
        return realm.add(owner, kind, tile % realm.size + .5, tile / realm.size + .5);
    }

    private Reply use(Champion champion) {
        return realm.execute(P, new Order.UsePower(champion));
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    @Test
    void noTwoHeroesAreTheSameAndOnlyMythicOnesHaveAPowerOfTheirOwn() {
        List<Champion> all = List.of(Champion.values());
        assertTrue(all.size() >= 48);
        assertEquals(all.size(), new HashSet<>(all.stream().map(c -> List.of(c.talent, c.power)).toList()).size());
        assertEquals(all.size(), new HashSet<>(all.stream().map(c -> c.label).toList()).size());
        for (Power power : Power.values()) {
            List<Champion> who = all.stream().filter(c -> c.power == power).toList();
            assertFalse(who.isEmpty(), power.label);
            if (who.stream().anyMatch(c -> c.rarity == Rarity.MYTHIC)) assertEquals(1, who.size(), power.label);
        }
    }

    @Test
    void theDawnBurnsEnemiesAndHealsFriends() {
        hero(Champion.AURELIA);
        Unit enemy = add(1, Kind.KNIGHT, 14, 13);
        Unit friend = add(P, Kind.KNIGHT, 13, 13);
        friend.hp = 10;
        assertTrue(use(Champion.AURELIA).ok());
        assertTrue(enemy.hp < enemy.maxHp());
        assertEquals(10 + Math.round(friend.maxHp() * .4), friend.hp);
    }

    @Test
    void theReapingGivesHalfOfTheDamageToTheHero() {
        Unit morwen = hero(Champion.MORWEN);
        morwen.hp = 100;
        Unit troll = add(1, Kind.TROLL, 13, 13);
        assertTrue(use(Champion.MORWEN).ok());
        assertEquals(100 + (troll.maxHp() - Math.max(0, troll.hp)) / 2, morwen.hp, 1);
    }

    @Test
    void theStarFallsAfterOneSecondOnPeopleAndBuildings() {
        hero(Champion.BRANOK);
        int tile = realm.freeTile(home.x + 15, home.y + 13);
        Unit enemy = realm.add(1, Kind.TROLL, tile % realm.size + .5, tile / realm.size + .5);
        Site house = realm.place(1, Structure.HOUSE, tile % realm.size + 1, tile / realm.size + 1);
        house.finish();
        assertTrue(use(Champion.BRANOK).ok());
        assertEquals(enemy.maxHp(), enemy.hp);
        run(11);
        assertTrue(enemy.hp < enemy.maxHp() - 60, "health " + enemy.hp);
        assertTrue(house.hp < house.most);
    }

    @Test
    void theRootsHoldAndHurtUntilTheyLetGo() {
        hero(Champion.LINNEA);
        Unit enemy = add(1, Kind.TROLL, 14, 13);
        assertTrue(use(Champion.LINNEA).ok());
        assertTrue(realm.powers.isHeld(enemy));
        run(15);
        int hp = enemy.hp;
        assertTrue(hp < enemy.maxHp());
        run(20);
        assertTrue(enemy.hp < hp);
        run(30);
        assertFalse(realm.powers.isHeld(enemy));
    }

    @Test
    void theDragonFireGoesWithTheHeroAndEndsWithIt() {
        Unit valdric = hero(Champion.VALDRIC);
        Unit enemy = add(1, Kind.TROLL, 13, 13);
        assertTrue(use(Champion.VALDRIC).ok());
        run(11);
        assertTrue(enemy.hp < enemy.maxHp());
        valdric.x += 3;
        run(1);
        assertEquals(valdric.x, realm.spells.getFirst().x, .5);
        valdric.hp = 0;
        realm.units.remove(valdric.id);
        run(1);
        assertTrue(realm.spells.isEmpty());
    }

    @Test
    void theHourglassStopsEnemiesAndWakesOtherHeroes() {
        hero(Champion.OPHIRA);
        Unit cedric = hero(Champion.CEDRIC);
        Unit enemy = add(1, Kind.TROLL, 14, 13);
        assertTrue(use(Champion.CEDRIC).ok());
        assertFalse(use(Champion.CEDRIC).ok());
        assertTrue(use(Champion.OPHIRA).ok());
        assertTrue(realm.powers.isFrozen(enemy));
        assertTrue(cedric.hero.powerAt <= realm.ticks());
        assertTrue(use(Champion.CEDRIC).ok());
        assertFalse(use(Champion.OPHIRA).ok());
    }

    @Test
    void aPowerNeedsAHeroOnTheMapAndTime() {
        assertFalse(use(Champion.CEDRIC).ok());
        lord.heroes.add(new Hero(Champion.WYNN));
        assertFalse(use(Champion.WYNN).ok(), "Wynn is in the hall");
        hero(Champion.GARRICK);
        assertTrue(use(Champion.GARRICK).ok());
        assertTrue(use(Champion.GARRICK).text().contains("60 more seconds"), use(Champion.GARRICK).text());
        run(Power.WALL.rest - 1);
        assertFalse(use(Champion.GARRICK).ok());
        run(1);
        assertTrue(use(Champion.GARRICK).ok());
    }

    @ParameterizedTest
    @EnumSource(value = Champion.class, names = {"HILDA", "ROWENA", "TANCRED", "ISOLDE", "ULRIC", "CEDRIC", "ANSELM", "BERTA", "ODO", "AURELIA", "MORWEN", "BRANOK", "LINNEA", "VALDRIC", "OPHIRA"})
    void aPowerWithoutATargetIsNotLost(Champion champion) {
        Unit unit = hero(champion);
        assertFalse(use(champion).ok());
        assertEquals(0, unit.hero.powerAt);
        assertTrue(realm.spells.isEmpty());
    }

    @ParameterizedTest
    @EnumSource(value = Champion.class, names = {"ROWENA", "TANCRED", "ISOLDE", "ULRIC", "CEDRIC"})
    void aPowerHurtsEnemiesAndNobodyElse(Champion champion) {
        hero(champion);
        Unit enemy = add(1, Kind.KNIGHT, 14, 13);
        Unit friend = add(P, Kind.MONK, 14, 13);
        Unit deer = add(Realm.WILD, Kind.DEER, 13, 13);
        assertTrue(use(champion).ok());
        run(1);
        if (champion == Champion.ROWENA) run(8);
        assertTrue(enemy.hp < enemy.maxHp());
        assertEquals(friend.maxHp(), friend.hp);
        assertTrue(realm.units.containsValue(deer));
    }

    @Test
    void aFriendIsNoTarget() {
        hero(Champion.CEDRIC);
        add(1, Kind.KNIGHT, 14, 13);
        realm.bond(P, 1).pact = Pact.TRUCE;
        assertFalse(use(Champion.CEDRIC).ok());
    }

    @Test
    void theStormHitsAMaximumOfSevenAndABossFirst() {
        hero(Champion.CEDRIC);
        for (int i = 0; i < 9; i++) add(1, Kind.KNIGHT, 13 + i % 3, 13 + i / 3);
        Unit bear = add(Realm.WILD, Kind.GREAT_BEAR, 15, 12);
        use(Champion.CEDRIC);
        assertTrue(bear.hp < bear.maxHp());
        assertEquals(7, realm.units.values().stream().filter(u -> u.owner != P && u.hp < u.maxHp()).count());
    }

    @Test
    void frozenPeopleDoNothingForAMomentAndABossIsFreeSooner() {
        hero(Champion.ISOLDE);
        Unit enemy = add(1, Kind.TROLL, 13, 13);
        Unit bear = add(Realm.WILD, Kind.GREAT_BEAR, 14, 12);
        assertTrue(use(Champion.ISOLDE).ok());
        double x = enemy.x;
        run(1);
        assertTrue(realm.powers.isFrozen(enemy) && realm.powers.isFrozen(bear));
        run(10);
        assertFalse(realm.powers.isFrozen(bear));
        assertTrue(realm.powers.isFrozen(enemy));
        assertEquals(x, enemy.x);
        run(Power.FROST.ticks);
        assertFalse(realm.powers.isFrozen(enemy));
    }

    @Test
    void nobodyWalksInASnareAndTheWayGoesOnAfterIt() {
        hero(Champion.HILDA).hp = 5000;
        Unit enemy = add(1, Kind.VILLAGER, 14, 13);
        realm.send(List.of(enemy), enemy.x + 12, enemy.y);
        run(3);
        assertTrue(use(Champion.HILDA).ok());
        double x = enemy.x;
        enemy.hp = 5000;
        run(Power.SNARE.ticks - 1);
        assertEquals(x, enemy.x);
        run(20);
        assertNotEquals(x, enemy.x);
    }

    @Test
    void theShieldWallTakesHalfOfAHit() {
        hero(Champion.GARRICK);
        Unit soldier = add(P, Kind.ROYAL_KNIGHT, 13, 13);
        Unit enemy = add(1, Kind.KNIGHT, 40, 40);
        realm.battle().hit(soldier, 40, enemy, 1, enemy.id);
        assertEquals(110, soldier.hp);
        use(Champion.GARRICK);
        realm.battle().hit(soldier, 40, enemy, 1, enemy.id);
        assertEquals(90, soldier.hp);
        run(Power.WALL.ticks);
        soldier.hp = 100;
        realm.battle().hit(soldier, 40, enemy, 1, enemy.id);
        assertEquals(60, soldier.hp);
    }

    @Test
    void theBannerTheWindAndTheHarvestHelpWhoIsNear() {
        Unit near = add(P, Kind.SWORDSMAN, 13, 13);
        Unit far = add(P, Kind.SWORDSMAN, 40, 13);
        Unit villager = add(P, Kind.VILLAGER, 13, 12);
        double hit = realm.might.blow(near, null);
        hero(Champion.MAERWYN);
        hit = realm.might.blow(near, null) / hit;
        hero(Champion.WYNN);
        double speed = realm.might.speed(near);
        hero(Champion.ODO);
        double before = realm.might.blow(near, null);
        double other = realm.might.blow(far, null);
        int pace = realm.might.pace(villager, Stuff.FOOD, 100);
        for (Champion c : List.of(Champion.MAERWYN, Champion.WYNN, Champion.ODO)) assertTrue(use(c).ok());
        assertTrue(hit > 1 && realm.might.blow(near, null) > before * 1.25);
        assertEquals(other, realm.might.blow(far, null));
        assertTrue(realm.might.speed(near) > speed * 1.4);
        assertTrue(realm.might.pace(villager, Stuff.FOOD, 100) < pace * .65);
        run(Power.HARVEST.ticks);
        assertEquals(before, realm.might.blow(near, null));
    }

    @Test
    void thePrayerHealsPeopleAndTheHammersRepairBuildings() {
        hero(Champion.ANSELM);
        Unit berta = hero(Champion.BERTA);
        berta.x = home.centreX() + 5;
        berta.y = home.centreY();
        Unit soldier = add(P, Kind.KNIGHT, 13, 13);
        soldier.hp = 10;
        home.hp = home.most / 2;
        assertTrue(use(Champion.ANSELM).ok());
        assertEquals(60, soldier.hp);
        assertTrue(use(Champion.BERTA).ok());
        assertEquals(home.most / 2 + Math.round(home.most * .35), home.hp, 1);
    }

    @Test
    void theGoldenStrikeBringsGoldForItsDamageOnly() {
        hero(Champion.TANCRED);
        Unit wolf = add(Realm.WILD, Kind.WOLF, 13, 13);
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        use(Champion.TANCRED);
        assertFalse(realm.units.containsKey(wolf.id));
        assertEquals(gold + 7 + Kind.WOLF.bounty(), lord.stock[Stuff.GOLD.ordinal()]);
    }

    @Test
    void theEarthquakeBreaksBuildingsOfAnEnemy() {
        hero(Champion.ULRIC);
        Site own = realm.sites.values().stream().filter(s -> s.owner == P).findFirst().orElseThrow();
        int tile = realm.freeTile(home.x + 14, home.y + 12);
        Site house = realm.place(1, Structure.HOUSE, tile % realm.size, tile / realm.size);
        house.finish();
        lord.seen.add(house.id);
        assertTrue(use(Champion.ULRIC).ok());
        assertTrue(house.hp < house.most * .75);
        assertEquals(own.most, own.hp);
    }

    @Test
    void aPowerStopsAtTheRingOfLight() {
        realm.rivals.clear();
        Unit enemy = add(1, Kind.HERO, 12, 12);
        enemy.hero = new Hero(Champion.CEDRIC);
        enemy.hero.unit = enemy.id;
        realm.lords.get(1).heroes.add(enemy.hero);
        realm.lords.get(1).view.fill();
        Unit villager = add(P, Kind.VILLAGER, 11, 12);
        lord.gems = 100;
        assertTrue(realm.execute(P, new Order.RaiseWard()).ok());
        villager.x = home.centreX() + 3;
        villager.y = home.centreY();
        enemy.x = home.centreX() + 5;
        enemy.y = home.centreY();
        assertFalse(realm.execute(1, new Order.UsePower(Champion.CEDRIC)).ok());
        assertEquals(villager.maxHp(), villager.hp);
    }

    @Test
    void aRivalUsesAPowerOnlyAgainstManyEnemies() {
        Unit hero = hero(Champion.CEDRIC);
        add(1, Kind.KNIGHT, 13, 13);
        assertFalse(realm.powers.isWorth(hero.hero));
        add(1, Kind.KNIGHT, 14, 13);
        add(1, Kind.KNIGHT, 13, 14);
        assertTrue(realm.powers.isWorth(hero.hero));
        use(Champion.CEDRIC);
        assertFalse(realm.powers.isWorth(hero.hero));
    }

    @Test
    void aRivalWhoGetsANewHeroFromABossGoesOn() {
        Rival rival = new Rival(P, Level.HARD);
        for (Champion c : List.of(Champion.CEDRIC, Champion.ULRIC)) hero(c);
        Site hall = realm.place(P, Structure.HERO_HALL, home.x + 8, home.y);
        hall.finish();
        Unit bear = add(Realm.WILD, Kind.GREAT_BEAR, 13, 13);
        bear.hp = 1;
        realm.rivals.add(rival);
        run(rival.level().pause + 1);
        assertFalse(realm.units.containsKey(bear.id));
    }

    @Test
    void theComputerPlayersUsePowersInTheirWars() {
        Realm map = new Realm(4, Realm.SIZE, 3, Level.HARD);
        HashSet<Integer> owners = new HashSet<>();
        for (int i = 0; i < 24_000; i++) {
            map.advance();
            for (Spell spell : map.spells) owners.add(spell.owner);
        }
        assertFalse(owners.isEmpty());
        assertFalse(owners.contains(P));
    }

    @Test
    void aSaveKeepsThePowersAndThePageSeesThem() throws IOException, ClassNotFoundException {
        hero(Champion.MAERWYN);
        use(Champion.MAERWYN);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(realm);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            realm = (Realm) in.readObject();
        }
        lord = realm.lords.getFirst();
        run(5);
        Map<String, Object> state = RealmView.state(realm, P, 0);
        Map<?, ?> spell = (Map<?, ?>) ((List<?>) state.get("spells")).getFirst();
        assertEquals(Power.BANNER, spell.get("power"));
        assertEquals(List.of(5, 100), spell.get("time"));
        assertEquals(695, ((Map<?, ?>) ((List<?>) state.get("heroes")).getLast()).get("wait"));
    }

    @Test
    void thePlaceOfAPowerMovesWithNewLand() {
        hero(Champion.ROWENA);
        Unit enemy = add(1, Kind.TROLL, 15, 13);
        use(Champion.ROWENA);
        Spell spell = realm.spells.getFirst();
        double x = spell.x;
        realm.stretch(80, 0, realm.size + 80);
        assertEquals(x + 80, spell.x);
        assertEquals(enemy.x, spell.x, 1);
    }
}
