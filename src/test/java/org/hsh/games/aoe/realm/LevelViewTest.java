package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** What the list of all buildings gets from the engine. */
class LevelViewTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();

    @BeforeEach
    void rich() {
        realm.rivals.clear();
        Arrays.fill(lord.stock, 100_000);
        realm.taleAt = Integer.MAX_VALUE;
    }

    private Map<?, ?> holds() {
        return (Map<?, ?>) LevelView.with(new LinkedHashMap<>(), realm, P).get("holds");
    }

    private Site house() {
        return realm.raise(P, Structure.HOUSE, centre.x + 8, centre.y + 8);
    }

    @Test
    void aBuildingThatCanGoUpHasNoHold() {
        assertNull(holds().get(centre.id));
    }

    @Test
    void aRuleStopsABuilding() {
        Site house = house();
        assertEquals(List.of(1, "Raise the level of your town center first."), holds().get(house.id));
    }

    @Test
    void thePriceStopsABuilding() {
        Arrays.fill(lord.stock, 0);
        List<?> hold = (List<?>) holds().get(centre.id);
        assertEquals(0, hold.getFirst());
        assertTrue(((String) hold.getLast()).startsWith("You need "));
    }

    @Test
    void theTownsOfOthersAreNotThere() {
        Site theirs = realm.sites.values().stream().filter(s -> s.owner != P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
        Arrays.fill(lord.stock, 0);
        assertFalse(holds().containsKey(theirs.id));
    }

    /** The list sends the lowest level first, so the goods end at the highest one. */
    @Test
    void theLevelsInTheOrderStopWithTheGoods() {
        centre.level = 3;
        Site low = house();
        Site high = house();
        high.level = 2;
        Price price = Upgrades.price(low, lord.age);
        Arrays.setAll(lord.stock, i -> price.of(Stuff.values()[i]));
        assertTrue(realm.execute(P, new Order.Improve(List.of(low.id, high.id))).ok());
        assertTrue(low.levelAt > 0);
        assertEquals(0, high.levelAt);
    }

    private Site building(Structure structure, int dx) {
        Site site = realm.raise(P, structure, centre.x + dx, centre.y + 12);
        site.level = 1;
        return site;
    }

    private void wood(int amount) {
        centre.level = 3;
        Arrays.fill(lord.stock, 0);
        lord.stock[Stuff.WOOD.ordinal()] = amount;
    }

    @Test
    void raiseAllSkipsABuildingThatIsTooExpensive() {
        Site mill = building(Structure.MILL, 0);
        Site house = building(Structure.HOUSE, 5);
        wood(10);
        assertTrue(realm.execute(P, new Order.Improve(List.of(mill.id, house.id))).ok());
        assertEquals(0, mill.levelAt);
        assertTrue(house.levelAt > 0);
        assertEquals(0, lord.stock[Stuff.WOOD.ordinal()]);
    }

    @Test
    void raiseAllIsRefusedWhenTheTownCanPayNothing() {
        Site mill = building(Structure.MILL, 0);
        Site camp = building(Structure.LUMBER_CAMP, 5);
        wood(5);
        Reply reply = realm.execute(P, new Order.Improve(List.of(mill.id, camp.id)));
        assertFalse(reply.ok());
        assertEquals("You need 25 more wood.", reply.text());
        assertEquals(0, mill.levelAt + camp.levelAt);
        assertEquals(5, lord.stock[Stuff.WOOD.ordinal()]);
    }

    @Test
    void thePriceIsTheReasonAlsoAfterABuildingThatARuleStops() {
        Site mill = building(Structure.MILL, 0);
        Site high = building(Structure.HOUSE, 5);
        high.level = 3;
        wood(5);
        assertEquals("You need 25 more wood.", realm.execute(P, new Order.Improve(List.of(mill.id, high.id))).text());
        assertEquals("Raise the level of your town center first.", realm.execute(P, new Order.Improve(List.of(high.id))).text());
    }

    @Test
    void theTownPaysOneTimeForABuildingThatIsTwoTimesInTheOrder() {
        Site house = building(Structure.HOUSE, 5);
        wood(100);
        assertTrue(realm.execute(P, new Order.Improve(List.of(house.id, house.id))).ok());
        assertEquals(90, lord.stock[Stuff.WOOD.ordinal()]);
    }

    @Test
    void anOrderWithoutABuildingIsRefused() {
        assertEquals("This has no levels.", realm.execute(P, new Order.Improve(List.of())).text());
    }
}
