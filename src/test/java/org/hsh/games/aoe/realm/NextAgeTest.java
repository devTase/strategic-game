package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The step to the next age in the list of all buildings. */
class NextAgeTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = realm.centre(P);

    @BeforeEach
    void theLastLevelOfTheDarkAge() {
        realm.rivals.clear();
        realm.taleAt = Integer.MAX_VALUE;
        centre.level = Upgrades.last(Age.DARK);
        realm.raise(P, Structure.MILL, centre.x + 8, centre.y + 8);
        food(500);
    }

    private void food(int amount) {
        Arrays.fill(lord.stock, 0);
        lord.stock[0] = amount;
    }

    private Site lumberCamp() {
        return realm.raise(P, Structure.LUMBER_CAMP, centre.x - 6, centre.y + 8);
    }

    private Map<?, ?> step() {
        return (Map<?, ?>) LevelView.with(new LinkedHashMap<>(), realm, P).get("step");
    }

    @Test
    void thereIsNoStepWhileTheTownCenterHasMoreLevels() {
        centre.level--;
        assertNull(step());
    }

    @Test
    void thereIsNoStepAfterTheLastAge() {
        lord.age = Age.values()[Age.values().length - 1];
        centre.level = Upgrades.MOST;
        assertNull(step());
    }

    @Test
    void theLineOfTheTownCenterStartsTheNextAge() {
        lumberCamp();
        assertEquals(Map.of("site", centre.id, "hold", List.of()), step());
        assertTrue(realm.execute(P, new Order.Advance(centre.id)).ok());
        assertEquals(0, lord.stock[0]);
        assertEquals(Map.of("site", centre.id, "part", 0.0), step());
        while (centre.progress * 2 < centre.queue.getFirst().ticks()) realm.advance();
        assertEquals(.5, (double) step().get("part"), .01);
    }

    @Test
    void theLineOfTheNextAgeSaysWhatIsMissing() {
        food(400);
        assertEquals(List.of(1, "You need two of these: mill, lumber camp, mining camp, barracks."), step().get("hold"));
        assertEquals("You need two of these: mill, lumber camp, mining camp, barracks.", realm.execute(P, new Order.Advance(centre.id)).text());
        lumberCamp();
        assertEquals(List.of(0, "You need 100 more food."), step().get("hold"));
    }

    @Test
    void theStepWaitsBehindAVillager() {
        lumberCamp();
        food(1000);
        assertTrue(realm.execute(P, new Order.Train(centre.id, Kind.VILLAGER)).ok());
        for (int i = 0; i < 20; i++) realm.advance();
        assertTrue(realm.execute(P, new Order.Advance(centre.id)).ok());
        assertEquals(0.0, step().get("part"));
        assertEquals("Your town prepares for the next age already.", realm.execute(P, new Order.Advance(centre.id)).text());
    }

    @Test
    void anAgeNeedsTheLastLevelAndOnlyATownCenterCanStartIt() {
        Site camp = lumberCamp();
        assertEquals("Only a town center can do this.", realm.execute(P, new Order.Advance(camp.id)).text());
        centre.level--;
        assertEquals("Your town center needs level 3 first.", realm.execute(P, new Order.Advance(centre.id)).text());
        assertEquals(500, lord.stock[0]);
    }
}
