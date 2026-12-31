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
}
