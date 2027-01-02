package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/** The soldiers who live in the castle and come out when the player calls them. */
class KeepTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(7);
    private final Lord lord = realm.lords.getFirst();
    private Site castle;
    private Site barracks;

    @BeforeEach
    void build() {
        lord.age = Age.KNIGHTS;
        Arrays.fill(lord.stock, 1_000_000);
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        castle = raise(Structure.CASTLE);
        barracks = raise(Structure.BARRACKS);
    }

    private Site raise(Structure structure) {
        Site centre = realm.centre(P);
        for (int far = 7; far < 30; far++) for (int i = 0; i < 60; i++) {
            int x = (int) (centre.centreX() + Math.cos(i) * far);
            int y = (int) (centre.centreY() + Math.sin(i) * far);
            int side = structure.size + 4;
            if (IntStream.range(0, side * side).allMatch(n -> realm.isOpen(x - 2 + n % side, y - 2 + n / side))) return realm.raise(P, structure, x, y);
        }
        return fail("no place");
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply give(Order order) {
        return realm.execute(P, order);
    }

    private long onMap(Kind kind) {
        return realm.units.values().stream().filter(u -> u.owner == P && u.kind == kind).count();
    }

    private List<Integer> numbers(int squad) {
        return realm.units.values().stream().filter(u -> u.owner == P && u.squad == squad).map(u -> u.id).toList();
    }

    @Test
    @DisplayName("A new soldier goes into the castle and needs no house")
    void aNewSoldierGoesIntoTheCastle() {
        while (realm.people(P) < realm.room(P)) realm.add(P, Kind.VILLAGER, castle.x - 1, castle.y - 1);
        int people = realm.people(P);
        assertTrue(give(new Order.Train(barracks.id, Kind.SPEARMAN)).ok());
        run(Kind.SPEARMAN.ticks + 5);
        assertEquals(1, lord.quarters.count(Kind.SPEARMAN));
        assertEquals(0, onMap(Kind.SPEARMAN));
        assertEquals(people, realm.people(P));
        assertFalse(barracks.isWaitingForRoom);
    }

    @Test
    @DisplayName("Without a castle, for a squad or with a flag, a new soldier is on the map")
    void otherSoldiersStayOnTheMap() {
        give(new Order.Enlist(1, Kind.SPEARMAN, 1));
        give(new Order.Refill(1));
        run(Kind.SPEARMAN.ticks + 5);
        assertEquals(1, onMap(Kind.SPEARMAN));
        lord.places = 50;
        realm.remove(castle);
        give(new Order.Train(barracks.id, Kind.SPEARMAN));
        run(Kind.SPEARMAN.ticks + 5);
        assertEquals(2, onMap(Kind.SPEARMAN));
        assertEquals(0, lord.quarters.total());
    }

    @Test
    @DisplayName("Ten thousand soldiers train in groups and are no units on the map")
    void tenThousandSoldiers() {
        int units = realm.units.size();
        double food = lord.stock[0];
        for (int i = 0; i < 10; i++) assertTrue(give(new CastleOrder.Drill(barracks.id, Kind.SPEARMAN, 1000)).ok());
        assertEquals(food - 10_000.0 * Kind.SPEARMAN.price.of(Stuff.FOOD), lord.stock[0], 1);
        for (int i = 0; i < 10; i++) {
            assertEquals((int) (Kind.SPEARMAN.ticks * Math.sqrt(1000)), barracks.queue.getFirst().ticks());
            barracks.progress = barracks.queue.getFirst().ticks() - 1;
            run(1);
        }
        assertEquals(10_000, lord.quarters.count(Kind.SPEARMAN));
        assertEquals(0, onMap(Kind.SPEARMAN));
        assertTrue(realm.units.size() <= units + 20);
    }

    @Test
    @DisplayName("What is refused changes nothing")
    void whatIsRefused() {
        assertEquals("Only soldiers can train in groups of 10 or more.", give(new CastleOrder.Drill(barracks.id, Kind.SPEARMAN, 7)).text());
        assertEquals("This building does not train that unit.", give(new CastleOrder.Drill(castle.id, Kind.SPEARMAN, 10)).text());
        assertEquals("The castle has nobody for this squad.", give(new CastleOrder.CallOut(1)).text());
        assertEquals("There is no such squad.", give(new CastleOrder.CallOut(9)).text());
        assertEquals("The castle has no soldier on foot.", give(new CastleOrder.ManWalls(castle.id, 5)).text());
        Unit villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        assertEquals("Only soldiers can go into the castle.", give(new CastleOrder.GoIn(List.of(villager.id))).text());
        Unit soldier = realm.add(P, Kind.SPEARMAN, castle.x - 1, castle.y - 1);
        realm.remove(castle);
        assertEquals("You have no castle.", give(new CastleOrder.GoIn(List.of(soldier.id))).text());
        assertEquals("You need a castle for so many soldiers.", give(new CastleOrder.Drill(barracks.id, Kind.SPEARMAN, 10)).text());
        assertTrue(barracks.queue.isEmpty());
    }

    @Test
    @DisplayName("The player calls soldiers into a squad, and not more than the map can have")
    void theyComeOutForASquad() {
        lord.quarters.add(Kind.SPEARMAN, 500, 0);
        int people = realm.people(P);
        assertTrue(give(new Order.Enlist(1, Kind.SPEARMAN, 40)).ok());
        assertEquals(40, numbers(1).size());
        assertEquals(460, lord.quarters.count(Kind.SPEARMAN));
        assertEquals(people, realm.people(P), "they need no house");
        give(new Order.Enlist(2, Kind.SPEARMAN, 40));
        give(new Order.Enlist(3, Kind.SPEARMAN, 40));
        assertEquals(Keep.MOST_OUT, onMap(Kind.SPEARMAN));
        assertEquals("So many soldiers are out already.", give(new CastleOrder.CallOut(3)).text());
        for (int id : numbers(3)) assertTrue(realm.units.get(id).isCalled);
    }

    @Test
    @DisplayName("A squad goes into the castle, rests there and comes out again")
    void aSquadGoesHomeAndComesBack() {
        lord.quarters.add(Kind.SPEARMAN, 10, 0);
        give(new Order.Enlist(1, Kind.SPEARMAN, 10));
        List<Integer> squad = numbers(1);
        for (int id : squad) realm.units.get(id).hp = 1;
        assertTrue(give(new CastleOrder.GoIn(squad)).ok());
        run(200);
        assertEquals(0, onMap(Kind.SPEARMAN));
        assertEquals(10, lord.quarters.count(Kind.SPEARMAN));
        assertTrue(give(new CastleOrder.CallOut(1)).ok());
        int hp = realm.units.get(numbers(1).getFirst()).hp;
        assertTrue(hp < Kind.SPEARMAN.hp / 2, "wounds do not go away at the door: " + hp);
        give(new CastleOrder.GoIn(numbers(1)));
        run(3000);
        give(new CastleOrder.CallOut(1));
        assertEquals(10, numbers(1).size());
        assertEquals(Kind.SPEARMAN.hp, realm.units.get(numbers(1).getFirst()).hp);
    }

    @Test
    @DisplayName("The best squad takes soldiers from the castle")
    void theBestSquadComesFromTheCastle() {
        lord.quarters.add(Kind.SPEARMAN, 50, 0);
        lord.quarters.add(Kind.ARCHER, 50, 0);
        assertTrue(give(new Order.PickBest(1, 20)).ok());
        assertEquals(20, numbers(1).stream().filter(id -> realm.units.get(id).hero == null).count());
        assertTrue(onMap(Kind.ARCHER) >= 6 && onMap(Kind.SPEARMAN) >= 9, "three of ten have a bow, and half of them stand in front");
    }

    @Test
    @DisplayName("Soldiers from the castle go to its top, archers first, and go in again")
    void theyGoUpFromTheCastle() {
        lord.quarters.add(Kind.SPEARMAN, 50, 0);
        lord.quarters.add(Kind.ARCHER, 5, 0);
        int people = realm.people(P);
        assertTrue(give(new CastleOrder.ManWalls(castle.id, 100)).ok());
        run(60);
        assertEquals(12, castle.guards.size());
        assertEquals(5, castle.guards.stream().filter(u -> u.kind == Kind.ARCHER).count());
        assertEquals(people, realm.people(P));
        assertEquals("All places up there are taken.", give(new CastleOrder.ManWalls(castle.id, 1)).text());
        assertTrue(give(new Order.Leave(castle.id, 0)).ok());
        run(60);
        assertEquals(55, lord.quarters.total());
    }

    @Test
    @DisplayName("When the castle falls, the soldiers wait for the call at the town center")
    void theCastleFalls() {
        lord.quarters.add(Kind.SPEARMAN, 30, 0);
        realm.remove(castle);
        assertTrue(give(new Order.Enlist(1, Kind.SPEARMAN, 5)).ok());
        Unit first = realm.units.get(numbers(1).getFirst());
        assertTrue(Math.hypot(first.x - realm.centre(P).centreX(), first.y - realm.centre(P).centreY()) < 8);
        assertEquals(25, lord.quarters.total());
    }

    @Test
    void thePageOffersTheSameGroupsAndShowsFewOfThem() throws Exception {
        assertTrue(page("castle.js").contains("SIZES: " + Keep.GROUPS), "the button goes through the groups of the engine");
        assertTrue(page("patrol.js").contains("const MOST = 24, MOST_ON_PHONE = 12;"), "more walkers make the picture slower");
    }

    private static String page(String file) throws Exception {
        try (var in = KeepTest.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }
}
