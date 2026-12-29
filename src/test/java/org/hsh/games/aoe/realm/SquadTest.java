package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Squads, their missions, and the town while its player is away. */
class SquadTest {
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

    /** Numbers of new soldiers near the town center. */
    private List<Integer> soldiers(Kind kind, int count) {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) ids.add(realm.add(P, kind, centre.x - .5, centre.y + 1.5).id);
        return ids;
    }

    private Unit squad(int number, int count) {
        Unit hero = call(Champion.values()[number]);
        List<Integer> ids = soldiers(Kind.MILITIA, count);
        ids.add(hero.id);
        assertTrue(order(new Order.Form(number, ids)).ok());
        return hero;
    }

    private Offer offer(Mission.Length length) {
        return lord.offers.stream().filter(o -> o.mission().length == length).findFirst().orElseThrow();
    }

    @Test
    void aUnitIsInOneSquadOnly() {
        List<Integer> ids = soldiers(Kind.MILITIA, 4);
        assertTrue(order(new Order.Form(1, ids)).ok());
        assertTrue(order(new Order.Form(2, ids.subList(0, 1))).ok());
        assertEquals(3, realm.quests.units(lord, 1).size());
        assertEquals(1, realm.quests.units(lord, 2).size());
        assertEquals(Map.of(Kind.MILITIA, 3), lord.squad(1).wish);
        assertTrue(realm.missing(lord, lord.squad(1)).isEmpty(), "who changes the squad is not missing");
        assertTrue(order(new Order.Form(1, List.of())).ok());
        assertTrue(realm.quests.units(lord, 1).isEmpty());
        int villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow().id;
        assertFalse(order(new Order.Form(1, List.of(villager))).ok());
        assertFalse(order(new Order.Form(0, ids)).ok());
        assertFalse(order(new Order.Form(5, ids)).ok());
    }

    @Test
    void aSquadWalksWithTheSpeedOfTheSlowestOne() {
        List<Integer> ids = soldiers(Kind.MILITIA, 1);
        ids.addAll(soldiers(Kind.KNIGHT, 1));
        Unit knight = realm.units.get(ids.getLast());
        order(new Order.Move(ids, centre.x - 6, centre.y + 1));
        assertEquals(0, knight.pace, "a normal group has no pace");
        order(new Order.Form(3, ids));
        order(new Order.Move(ids, centre.x - 6, centre.y + 1));
        assertEquals(Kind.MILITIA.speed, knight.pace);
        order(new Order.Move(List.of(knight.id), centre.x - 6, centre.y + 1));
        assertEquals(0, knight.pace, "alone it is fast again");
    }

    @Test
    void theHeroOfTheSquadMakesItsSoldiersStronger() {
        Unit hero = squad(1, 1);
        Unit soldier = realm.quests.units(lord, 1).stream().filter(u -> u.hero == null).findFirst().orElseThrow();
        Unit enemy = realm.add(Realm.WILD, Kind.DEER, 5, 5);
        soldier.x = hero.x;
        soldier.y = hero.y;
        lord.crafts[Craft.BLADES.ordinal()] = 4;
        int led = realm.might.damage(soldier, enemy);
        soldier.squad = 0;
        assertTrue(led > realm.might.damage(soldier, enemy));
    }

    @Test
    void theTownTrainsWhoIsMissingAndTheyJoinTheSquad() {
        realm.raise(P, Structure.BARRACKS, centre.x - 6, centre.y + 6);
        realm.raise(P, Structure.HOUSE, centre.x - 6, centre.y - 4);
        realm.raise(P, Structure.HOUSE, centre.x - 9, centre.y - 4);
        order(new Order.Form(1, soldiers(Kind.MILITIA, 3)));
        assertFalse(order(new Order.Refill(1)).ok(), "nobody is missing");
        realm.quests.units(lord, 1).subList(0, 2).forEach(realm::remove);
        assertEquals(Map.of(Kind.MILITIA, 2), realm.missing(lord, lord.squad(1)));
        assertTrue(order(new Order.Refill(1)).ok());
        assertTrue(realm.missing(lord, lord.squad(1)).isEmpty(), "both are in the queue");
        assertFalse(order(new Order.Refill(1)).ok());
        run(600);
        assertEquals(3, realm.quests.units(lord, 1).size());
    }

    @Test
    void aHeroWhoFellComesBackToItsSquad() {
        Unit hero = squad(1, 2);
        realm.remove(hero);
        run(901);
        assertTrue(order(new Order.Summon(hero.hero.champion)).ok());
        assertEquals(1, realm.units.get(hero.hero.unit).squad);
    }

    @Test
    void theBoardHasOneMissionOfEachLength() {
        assertTrue(lord.offers.isEmpty());
        run(10);
        assertEquals(List.of(Mission.Length.values()), lord.offers.stream().map(o -> o.mission().length).toList());
        int first = lord.offers.getFirst().id();
        run(6100);
        assertTrue(lord.offers.getFirst().id() > first, "the board changes");
        for (Mission.Length length : Mission.Length.values()) assertTrue(Arrays.stream(Mission.values()).filter(m -> m.length == length).count() > 1);
    }

    @Test
    void onlyAStrongSquadWithAHeroLeavesFromTheTown() {
        run(10);
        Offer offer = offer(Mission.Length.SHORT);
        assertFalse(order(new Order.Send(1, offer.id())).ok(), "nobody is there");
        List<Integer> ids = soldiers(Kind.MILITIA, 5);
        order(new Order.Form(1, ids));
        assertFalse(order(new Order.Send(1, offer.id())).ok(), "no hero");
        Unit hero = squad(2, 5);
        assertFalse(order(new Order.Send(2, 9999)).ok(), "no such mission");
        double x = hero.x;
        hero.x = Math.abs(x - 60);
        assertFalse(order(new Order.Send(2, offer.id())).ok(), "too far away");
        hero.x = x;
        for (Unit unit : realm.quests.units(lord, 2)) unit.hp = 1;
        assertFalse(order(new Order.Send(2, offer.id())).ok(), "too weak");
        for (Unit unit : realm.quests.units(lord, 2)) unit.hp = unit.maxHp();
        assertTrue(order(new Order.Send(2, offer.id())).ok());
        assertFalse(order(new Order.Send(2, offer(Mission.Length.LONG).id())).ok(), "it is away");
        assertFalse(order(new Order.Form(2, ids)).ok(), "it is away");
        assertFalse(order(new Order.Summon(hero.hero.champion)).ok(), "it is away");
        assertEquals(3, lord.offers.size(), "a new mission comes at once");
    }

    @Test
    void aSquadComesHomeWithItsPrize() {
        run(10);
        Unit hero = squad(1, 9);
        int people = realm.people(P);
        Offer offer = offer(Mission.Length.SHORT);
        assertEquals(100, Quests.chance(realm.quests.strength(lord, realm.quests.units(lord, 1)), offer));
        double[] stock = lord.stock.clone();
        assertTrue(order(new Order.Send(1, offer.id())).ok());
        assertTrue(realm.quests.units(lord, 1).isEmpty());
        assertEquals(people, realm.people(P), "the houses stay full");
        run(offer.mission().length.ticks + 10);
        assertEquals(10, realm.quests.units(lord, 1).size());
        assertSame(hero.hero, realm.units.get(hero.hero.unit).hero);
        for (Stuff stuff : Stuff.values()) assertEquals(stock[stuff.ordinal()] + offer.loot().of(stuff), lord.stock[stuff.ordinal()]);
        assertEquals(offer, lord.prizes.getLast().offer());
        assertTrue(lord.gems >= offer.gems());
        assertTrue(hero.hero.level > 1 || hero.hero.experience > 0);
    }

    @Test
    void aSquadThatThePlayerCallsBackBringsNoPrize() {
        run(10);
        assertFalse(order(new Order.Recall(1)).ok());
        Unit hero = squad(1, 9);
        int prizes = lord.prizes.size();
        assertTrue(order(new Order.Send(1, offer(Mission.Length.LONG).id())).ok());
        assertTrue(order(new Order.Recall(1)).ok());
        assertFalse(order(new Order.Recall(1)).ok());
        run(210);
        assertEquals(10, realm.quests.units(lord, 1).size());
        assertEquals(prizes, lord.prizes.size());
        assertEquals(1, hero.hero.level);
        assertTrue(order(new Order.Send(1, offer(Mission.Length.SHORT).id())).ok(), "it can leave again");
        assertFalse(lord.squad(1).isRecalled);
    }

    @Test
    void aWeakSquadCanLoseSoldiersButNeverItsHero() {
        run(10);
        int defeats = 0;
        int fallen = 0;
        for (int i = 0; i < 30; i++) {
            realm.units.values().removeIf(u -> u.owner == P && u.kind != Kind.VILLAGER);
            lord.heroes.clear();
            Unit hero = squad(1, 3);
            Offer offer = new Offer(9000 + i, Mission.FORT, 90, new Price(0, 0, 100, 0), 1, 10);
            lord.offers.set(1, offer);
            double gold = lord.stock[Stuff.GOLD.ordinal()];
            assertTrue(order(new Order.Send(1, offer.id())).ok());
            realm.rest(offer.mission().length.ticks);
            Prize prize = lord.prizes.getLast();
            assertNotNull(realm.units.get(hero.hero.unit));
            assertEquals(3 - prize.fallen(), realm.quests.units(lord, 1).size() - 1);
            if (!prize.isLost()) continue;
            defeats++;
            fallen += prize.fallen();
            assertEquals(gold, lord.stock[Stuff.GOLD.ordinal()]);
        }
        assertTrue(defeats > 5 && defeats < 28, "defeats " + defeats);
        assertTrue(fallen > 0);
    }

    @Test
    void theTownWorksSlowlyWhileThePlayerIsAway() {
        Steward steward = new Steward(realm);
        steward.play(3000);
        double[] income = lord.income.clone();
        assertTrue(income[Stuff.FOOD.ordinal()] > 0);
        double food = lord.stock[Stuff.FOOD.ordinal()];
        int tick = realm.ticks();
        Away away = realm.rest(3600);
        assertEquals(food + income[0] * 3600 / 32, lord.stock[0], .01);
        assertEquals(Math.round(income[0] * 3600 / 32), away.stock().getFirst().longValue());
        assertEquals(tick, realm.ticks(), "no enemy moves");
        double[] day = lord.stock.clone();
        realm.rest(1_000_000_000L);
        assertEquals(day[0] + income[0] * 900, lord.stock[0], .01, "the work has an end");
    }

    @Test
    void aSquadAndItsMissionAreInTheSave() throws Exception {
        run(10);
        squad(1, 9);
        Offer offer = offer(Mission.Length.LONG);
        assertTrue(order(new Order.Send(1, offer.id())).ok());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(realm);
        }
        Realm copy;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            copy = (Realm) in.readObject();
        }
        for (Realm map : List.of(realm, copy)) {
            assertNotNull(map.lords.getFirst().squad(1).journey);
            map.rest(4 * 3600);
            assertNull(map.lords.getFirst().squad(1).journey);
        }
        assertEquals(RealmView.state(realm, P, 0).toString(), RealmView.state(copy, P, 0).toString());
    }

    @Test
    void aMissionContinuesWhenTheTownMovesToTheLargeLand() {
        run(10);
        Unit hero = squad(1, 9);
        assertTrue(order(new Order.Send(1, offer(Mission.Length.LONG).id())).ok());
        Realm large = realm.widen(3, Realm.SIZE, 1, Level.EASY);
        Lord mayor = large.lords.getFirst();
        assertNotNull(mayor.squad(1).journey);
        assertTrue(mayor.squad(1).endsAt > large.ticks());
        large.rest(4 * 3600);
        assertNotNull(large.units.get(hero.hero.unit));
        assertTrue(large.quests.units(mayor, 1).size() >= 5);
    }

    @Test
    void aTownThatFallsLosesTheSquadsThatAreAway() {
        run(10);
        squad(1, 9);
        assertTrue(order(new Order.Send(1, offer(Mission.Length.SHORT).id())).ok());
        realm.remove(centre);
        run(4000);
        assertTrue(lord.isFallen);
        assertTrue(realm.units.values().stream().noneMatch(u -> u.owner == P));
        assertNotNull(hall);
    }
}
