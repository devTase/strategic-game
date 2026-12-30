package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The hunt for treasures, the museum and the medals. */
class TreasureTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private Unit hero;

    @BeforeEach
    void aHeroIsOnTheMap() {
        realm.rivals.clear();
        Site centre = realm.sites.values().stream().filter(s -> s.owner == P).findFirst().orElseThrow();
        lord.heroes.add(new Hero(Champion.values()[0]));
        realm.summon(lord.heroes.getFirst(), centre);
        hero = realm.units.get(lord.heroes.getFirst().unit);
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    /** Brings the hero to the place and waits. */
    private void dig() {
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        hero.stand();
        hero.task = Task.IDLE;
        hero.x = lord.hunt.x + .5;
        hero.y = lord.hunt.y + .5;
        run(10);
        // The guards of the last place are for a different test.
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        hero.stand();
        hero.task = Task.IDLE;
        run(10 * Treasure.DIG);
    }

    @Test
    void aMapNeedsAllItsPieces() {
        lord.pieces = Treasure.PIECES - 1;
        assertFalse(realm.execute(P, new Order.ReadMap()).ok());
        realm.treasure.piece(lord, -1, -1);
        assertTrue(realm.execute(P, new Order.ReadMap()).ok());
        assertEquals(0, lord.pieces);
        assertNotNull(lord.hunt);
        lord.pieces = Treasure.PIECES;
        assertFalse(realm.execute(P, new Order.ReadMap()).ok(), "One hunt at a time");
    }

    @Test
    void theCircleHidesThePlace() {
        for (int i = 0; i < 30; i++) {
            lord.hunt = null;
            lord.pieces = Treasure.PIECES;
            assertTrue(realm.execute(P, new Order.ReadMap()).ok());
            Hunt hunt = lord.hunt;
            assertTrue(Math.hypot(hunt.circleX - hunt.x - .5, hunt.circleY - hunt.y - .5) <= Treasure.CIRCLE);
            assertTrue(realm.isOpen(hunt.x, hunt.y));
            assertNull(((java.util.Map<?, ?>) RealmView.state(realm, P, 0).get("hunt")).get("spot"));
        }
    }

    @Test
    void threePlacesLeadToAFind() {
        lord.pieces = Treasure.PIECES;
        realm.execute(P, new Order.ReadMap());
        for (int step = 1; step <= Hunt.STEPS; step++) {
            assertEquals(step, lord.hunt.step);
            dig();
        }
        assertNull(lord.hunt);
        assertEquals(1, lord.finds.size());
        assertEquals(lord.finds.getFirst(), lord.prizes.stream().filter(p -> p.find() != null).findFirst().orElseThrow().find());
    }

    @Test
    void somebodyGuardsTheTreasure() {
        lord.pieces = Treasure.PIECES;
        realm.execute(P, new Order.ReadMap());
        dig();
        dig();
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        hero.x = lord.hunt.x + 3.5;
        hero.y = lord.hunt.y + .5;
        run(10);
        assertTrue(lord.hunt.isSeen);
        assertTrue(realm.units.values().stream().filter(u -> u.owner == Realm.WILD && Math.hypot(u.x - hero.x, u.y - hero.y) < 10).count() >= 2);
    }

    @Test
    void theHuntMovesWithTheLand() {
        lord.pieces = Treasure.PIECES;
        realm.execute(P, new Order.ReadMap());
        int x = lord.hunt.x;
        double circle = lord.hunt.circleY;
        realm.stretch(80, 80, realm.size + 80);
        assertEquals(x + 80, lord.hunt.x);
        assertEquals(circle + 80, lord.hunt.circleY, .001);
    }

    @Test
    void aCompleteCollectionHelpsOnlyWithAMuseum() {
        Unit soldier = realm.add(P, Kind.MILITIA, hero.x, hero.y);
        double before = realm.might.speed(soldier);
        lord.finds.addAll(Trove.TRAVELLERS.finds());
        assertEquals(before, realm.might.speed(soldier), 1e-9);
        int tile = realm.freeTile(hero.tileX() + 8, hero.tileY() + 8);
        realm.raise(P, Structure.MUSEUM, tile % realm.size, tile / realm.size);
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        run(100);
        assertTrue(realm.might.speed(soldier) > before * 1.05);
        assertTrue(lord.stock[Stuff.GOLD.ordinal()] >= gold + 2, "Visitors pay");
    }

    @Test
    void aMedalPaysOneTimeForEachLevel() {
        assertFalse(realm.execute(P, new Order.TakeMedal(Medal.BUILDER)).ok());
        lord.did(Duty.BUILD, 60);
        int gems = lord.gems;
        assertTrue(realm.execute(P, new Order.TakeMedal(Medal.BUILDER)).ok());
        assertTrue(realm.execute(P, new Order.TakeMedal(Medal.BUILDER)).ok());
        assertFalse(realm.execute(P, new Order.TakeMedal(Medal.BUILDER)).ok());
        assertEquals(gems + Medal.GEMS[0] + Medal.GEMS[1], lord.gems);
    }

    @Test
    void aBuildingOnThePlaceMovesTheTreasure() {
        lord.pieces = Treasure.PIECES;
        realm.execute(P, new Order.ReadMap());
        int x = lord.hunt.x;
        int y = lord.hunt.y;
        realm.raise(P, Structure.WATCH_TOWER, x, y);
        run(10);
        assertEquals(1, lord.hunt.step);
        assertTrue(lord.hunt.x != x || lord.hunt.y != y);
    }
}
