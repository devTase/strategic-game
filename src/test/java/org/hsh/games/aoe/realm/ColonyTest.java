package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The colonies of the town on the islands of the unknown sea. */
class ColonyTest extends SeaScene {
    private Colony colony(Isle kind) {
        Mark mark = new Mark(1, 1, 2, 0, Mark.Sign.ISLAND);
        mark.land = new Land(kind, "Crumb", List.of(), 0);
        Colony colony = new Colony(++atlas().lastColony, mark, 1_000_000);
        colony.left = 0;
        atlas().colonies.add(colony);
        return colony;
    }

    private Colony colony(Isle kind, Hut hut, int level) {
        Colony colony = colony(kind);
        colony.levels[hut.ordinal()] = level;
        return colony;
    }

    /** The town center has this level, and the town the age for it. */
    private void town(int level) {
        for (Age age : Age.values()) if (Upgrades.first(age) <= level) lord.age = age;
        realm.centre(P).level = level;
    }

    private Map<?, ?> shown(int number) {
        return (Map<?, ?>) ((List<?>) view().get("colonies")).get(number);
    }

    private Map<?, ?> hut(Hut hut) {
        return (Map<?, ?>) ((List<?>) shown(0).get("huts")).get(hut.ordinal());
    }

    private Object settleHold() {
        return ((Map<?, ?>) view().get("settle")).get("hold");
    }

    // --- The start

    @Test
    void theFirstColonySendsGoodsToTheTown() {
        Mark mark = island(Isle.PALM, 4, 0);
        at(mark, 2);
        stock(2000, 2000, 0, 1000);
        does(new SeaOrder.Settle());
        assertEquals(List.of(1200, 1000, 0, 500), stock());
        assertEquals(3 * MINUTE, shown(0).get("left"));
        assertEquals(mark.id, shown(0).get("mark"));
        assertEquals("Crumb", shown(0).get("name"));
        assertEquals("Your colony is here already.", settleHold());
        assertEquals("Your colony is here already.", order(new SeaOrder.Settle()));
        run(3 * MINUTE - SECOND);
        assertEquals(List.of(1200, 1000, 0, 500), stock());
        assertEquals(List.of(0L, 0L, 0L, 0L), shown(0).get("goods"));
        run(SECOND);
        assertEquals("Your colony is ready. The first flag is a shirt.", last(Report.Type.COLONY).text());
        assertEquals(List.of(1200, 1000, 0, 500), stock());
        assertEquals(List.of(6L, 4L, 0L, 0L), shown(0).get("goods"));
        run(MINUTE);
        assertEquals(List.of(1206, 1004, 0, 500), stock());
    }

    @Test
    void theNextColoniesCostMore() {
        town(32);
        Colonies colonies = new Colonies(realm, lord);
        assertEquals(new Price(800, 1000, 0, 500), colonies.price());
        colony(Isle.PALM);
        assertEquals(new Price(1200, 1500, 0, 750), colonies.price());
        colony(Isle.PALM);
        assertEquals(1800, colonies.price().food());
        at(island(Isle.CORAL, 4, 0), 2);
        stock(1799, 9999, 0, 9999);
        assertEquals("You need 1 more food.", order(new SeaOrder.Settle()));
        assertEquals(2, atlas().colonies.size());
    }

    @Test
    void theLevelOfTheTownCenterLimitsTheColonies() {
        int[][] limits = {{10, 1}, {24, 1}, {25, 2}, {27, 2}, {28, 3}, {31, 3}, {32, 4}};
        for (int[] limit : limits) {
            town(limit[0]);
            assertEquals(limit[1], view().get("most"), "level " + limit[0]);
        }
        at(island(Isle.CORAL, 4, 0), 2);
        stock(9000, 9000, 9000, 9000);
        colony(Isle.PALM);
        town(24);
        assertEquals("Your town can have only 1 colony. One more at level 25.", order(new SeaOrder.Settle()));
        colony(Isle.PALM);
        town(27);
        assertEquals("Your town can have only 2 colonies. One more at level 28.", order(new SeaOrder.Settle()));
        assertEquals("Your town can have only 2 colonies. One more at level 28.", settleHold());
        assertEquals(List.of(9000, 9000, 9000, 9000), stock());
        assertEquals(2, atlas().colonies.size());
        colony(Isle.PALM);
        colony(Isle.PALM);
        town(32);
        assertEquals("Your town can have only 4 colonies.", order(new SeaOrder.Settle()));
    }

    // --- The buildings

    private int trip() {
        Site market = realm.place(P, Structure.MARKET, realm.centre(P).x + 8, realm.centre(P).y + 8);
        market.finish();
        Site other = realm.centre(1);
        Unit cart = realm.add(P, Kind.CART, other.x - 1, other.y - 1);
        try {
            var load = Caravans.class.getDeclaredMethod("load", Unit.class, Site.class);
            load.setAccessible(true);
            load.invoke(realm.caravans, cart, other);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        realm.remove(market);
        realm.remove(cart);
        return cart.amount;
    }

    @Test
    void theWorkshopOfAColonyGivesTheGoodOfItsIsland() {
        colony(Isle.CORAL);
        int before = trip();
        assertNull(shown(0).get("good"));
        assertEquals("Trade carts bring 2% more gold", hut(Hut.WORKSHOP).get("next"));
        assertNull(hut(Hut.WORKSHOP).get("effect"));
        assertEquals(List.of(0, 300, 150, 150), hut(Hut.WORKSHOP).get("price"));
        stock(0, 300, 149, 150);
        assertEquals("You need 1 more gold.", order(new SeaOrder.Raise(1, Hut.WORKSHOP)));
        stock(0, 300, 150, 150);
        does(new SeaOrder.Raise(1, Hut.WORKSHOP));
        assertEquals(List.of(0, 0, 0, 0), stock());
        assertEquals(2 * MINUTE, shown(0).get("workLeft"));
        assertEquals(Hut.WORKSHOP, shown(0).get("work"));
        assertEquals("The colony works on a building already.", order(new SeaOrder.Raise(1, Hut.WALL)));
        run(2 * MINUTE - SECOND);
        assertEquals(0, hut(Hut.WORKSHOP).get("level"));
        run(SECOND);
        assertTrue(hasNews("Crumb: workshop level 1 is ready."));
        assertEquals("Pearls", shown(0).get("good"));
        assertEquals("Trade carts bring 2% more gold", shown(0).get("effect"));
        assertNull(shown(0).get("work"));
        assertEquals(Math.round(before * 1.02), trip(), 1);
        assertTrue(trip() > before);
        assertEquals(.02, atlas().good(Isle.CORAL), 1e-9);
    }

    @Test
    void aBuildingHasFiveLevels() {
        Colony colony = colony(Isle.PALM, Hut.CAMP, 4);
        stock(0, 1500, 750, 750);
        does(new SeaOrder.Raise(1, Hut.CAMP));
        assertEquals(10 * MINUTE, colony.workLeft);
        assertEquals(List.of(0, 0, 0, 0), stock());
        colony.workLeft = SECOND;
        run(SECOND);
        assertEquals(List.of(30L, 20L, 0L, 0L), shown(0).get("goods"));
        assertEquals("50 goods each minute", hut(Hut.CAMP).get("effect"));
        assertNull(hut(Hut.CAMP).get("next"));
        assertEquals(List.of(), hut(Hut.CAMP).get("price"));
        assertEquals("This is the best level.", order(new SeaOrder.Raise(1, Hut.CAMP)));
        assertEquals("You have no such colony.", order(new SeaOrder.Raise(2, Hut.CAMP)));
        colony.left = 5;
        assertEquals("The colony is not ready.", order(new SeaOrder.Raise(1, Hut.WALL)));
    }

    /** One number of the town that the good of this island changes. */
    private double number(Isle kind) {
        Unit knight = new Unit(900, P, Kind.KNIGHT, 1, 1);
        return switch (kind) {
            case PALM -> work(Stuff.FOOD);
            case CORAL -> trip();
            case MUSHROOM -> new Academy(realm, lord).speed();
            case BIRD -> realm.might.speed(knight);
            case ICE -> 1 / tired();
            case DROWNED -> realm.centre(P).most;
            case FIRE -> realm.might.blow(lord, knight, null);
            case TURTLE -> 1.0 / realm.upgrades.ticks(realm.centre(P), lord, realm.ticks());
        };
    }

    /** How fast a villager works. */
    private double work(Stuff stuff) {
        return 1e6 / realm.might.pace(new Unit(903, P, Kind.VILLAGER, 1, 1), stuff, 1_000_000);
    }

    private double tired() {
        Hero one = new Hero(Champion.values()[1]);
        Unit unit = realm.add(P, Kind.HERO, 5, 5);
        unit.hero = one;
        realm.remove(unit);
        realm.tire(unit);
        return one.readyAt - realm.ticks();
    }

    @Test
    void eachGoodChangesItsOwnNumber() {
        for (Isle kind : Isle.values()) {
            atlas().colonies.clear();
            run(SECOND);
            double before = number(kind);
            Colony colony = colony(kind, Hut.WORKSHOP, 5);
            run(SECOND);
            double part = kind.percent * 5 / 100.0;
            double after = number(kind) / before - 1;
            assertTrue(after > part * .45 && after < part * 1.05, kind + " " + after + " for " + part);
            colony.stormLeft = MINUTE;
            run(SECOND);
            assertEquals(before, number(kind), before * 1e-6, kind + " in a storm");
        }
    }

    @Test
    void goodsHelpOnlyWhomTheyName() {
        Unit villager = new Unit(900, P, Kind.VILLAGER, 1, 1);
        Unit galley = new Unit(901, P, Kind.GALLEY, 1, 1);
        Unit cart = new Unit(902, P, Kind.CART, 1, 1);
        double[] before = {realm.might.speed(villager), realm.might.speed(galley), realm.might.speed(cart), work(Stuff.WOOD)};
        for (Isle kind : Isle.values()) colony(kind, Hut.WORKSHOP, 5);
        assertArrayEquals(before, new double[]{realm.might.speed(villager), realm.might.speed(galley), realm.might.speed(cart), work(Stuff.WOOD)}, 1e-9);
        assertEquals(realm.might.speed(new Unit(1, 1, Kind.KNIGHT, 1, 1)) * 1.05, realm.might.speed(new Unit(2, P, Kind.KNIGHT, 1, 1)), 1e-4);
    }

    @Test
    void twoColoniesOfOneKindGiveOnlyTheBetterGood() {
        colony(Isle.FIRE, Hut.WORKSHOP, 2);
        colony(Isle.FIRE, Hut.WORKSHOP, 3);
        assertEquals(.03, atlas().good(Isle.FIRE), 1e-9);
        assertEquals(0, atlas().good(Isle.ICE));
    }

    @Test
    void oldBronzeKeepsTheHealthOfEachBuildingAndGoesAway() {
        Site house = realm.place(P, Structure.HOUSE, realm.centre(P).x + 8, realm.centre(P).y);
        house.finish();
        run(SECOND);
        double most = house.most;
        Colony colony = colony(Isle.DROWNED, Hut.WORKSHOP, 5);
        run(SECOND);
        assertEquals(most * 1.05, house.most, 1);
        assertEquals(house.most, house.hp(), 1);
        does(new SeaOrder.GiveUp(colony.number));
        assertEquals(most, house.most, 1);
        assertEquals(List.of(), view().get("colonies"));
        assertEquals("You have no such colony.", order(new SeaOrder.GiveUp(colony.number)));
    }

    @Test
    void theBestSignalFireMakesTheWaysFaster() {
        colony(Isle.PALM, Hut.SIGNAL, 2);
        colony(Isle.PALM, Hut.SIGNAL, 5);
        assertEquals(1.2, new Expeditions(realm, lord).speed(), 1e-9);
        assertEquals("All ways at sea are 20% faster", ((Map<?, ?>) ((List<?>) shown(1).get("huts")).get(3)).get("effect"));
        depart(3);
        assertEquals(50 * SECOND, sea().left);
    }

    // --- Storms

    @Test
    void aStormStopsTheWorkOfAColonyForTenMinutes() {
        Colony colony = colony(Isle.PALM, Hut.WORKSHOP, 1);
        colony.stormIn = SECOND;
        stock(0, 0, 0, 0);
        run(SECOND);
        assertTrue(hasNews("A storm stops the work on Crumb for 10 minutes."));
        assertEquals(10 * MINUTE, shown(0).get("storm"));
        stock(0, 0, 0, 0);
        assertEquals(0, atlas().good(Isle.PALM));
        run(10 * MINUTE - SECOND);
        assertEquals(List.of(0, 0, 0, 0), stock());
        assertEquals(0, atlas().good(Isle.PALM));
        run(SECOND);
        assertTrue(hasNews("The storm on Crumb is over."));
        assertEquals(.01, atlas().good(Isle.PALM));
        assertEquals(List.of(0, 0, 0, 0), stock());
        run(MINUTE);
        assertEquals(List.of(6, 4, 0, 0), stock());
        assertEquals(1, colony.level(Hut.CAMP));
        assertEquals(1, colony.level(Hut.WORKSHOP));
        assertTrue(colony.stormIn >= 39 * MINUTE && colony.stormIn <= 60 * MINUTE, "the next storm");
    }

    @Test
    void aStormWallMakesStormsShorter() {
        List<String> words = List.of("10 minutes", "8.5 minutes", "7 minutes", "5.5 minutes", "4 minutes", "2.5 minutes");
        for (int level = 0; level <= 5; level++) assertEquals(words.get(level), Colony.words(Colony.storm(level)));
        Colony colony = colony(Isle.PALM, Hut.WALL, 5);
        assertEquals("A storm stops the work for 2.5 minutes", hut(Hut.WALL).get("effect"));
        colony.stormIn = SECOND;
        run(SECOND);
        assertEquals(1500, colony.stormLeft);
        colony.levels[Hut.SIGNAL.ordinal()] = 1;
        assertEquals(.04, colony.signal(), "the fire burns in each storm");
    }

    // --- Without the player

    @Test
    void coloniesSendGoodsWhileThePlayerIsAway() {
        Colony colony = colony(Isle.PALM, Hut.CAMP, 3);
        colony.stormIn = MINUTE;
        Arrays.fill(lord.income, 0);
        stock(0, 0, 0, 0);
        realm.rest(10 * 3600);
        assertEquals(List.of(270, 180, 0, 0), stock());
        assertEquals(0, colony.stormLeft);
        assertEquals(MINUTE, colony.stormIn);
        stock(0, 0, 0, 0);
        realm.rest(8 * 3600);
        assertEquals(List.of(270, 180, 0, 0), stock());
    }

    @Test
    void workAndStormsGoOnWhileThePlayerIsAway() {
        Colony colony = colony(Isle.PALM);
        colony.left = MINUTE;
        colony.work = null;
        Arrays.fill(lord.income, 0);
        stock(0, 0, 0, 0);
        realm.rest(33 * 60);
        assertEquals(0, colony.left);
        assertEquals(6, stock().getFirst(), "32 minutes of work, and one minute for the colony itself");
        colony.stormLeft = MINUTE;
        colony.work = Hut.WALL;
        colony.workLeft = 2 * MINUTE;
        realm.rest(90);
        assertEquals(0, colony.stormLeft);
        assertEquals(30 * SECOND, colony.workLeft);
        realm.rest(60);
        assertEquals(1, colony.level(Hut.WALL));
    }

    @Test
    void anExpeditionGoesOnWhileThePlayerIsAway() {
        Mark mark = mark(1, Mark.Sign.EVENT);
        does(new SeaOrder.Depart(1, 3, mark.id, false));
        realm.rest(3600);
        assertEquals(mark.id, sea().mark);
        assertEquals(Expedition.Phase.WAITING, sea().phase);
        assertNotNull(view().get("event"), "the choice waits");
        does(new SeaOrder.GoHome());
        realm.rest(31);
        assertNull(sea());
        assertEquals(11, realm.quests.units(lord, 1).size());
    }

    @Test
    void aFightAndTheNextTradeWaitInTheSameWay() {
        atlas().tribes.put(Tribe.HUMFOLK, new Kinship());
        atlas().tribes.get(Tribe.HUMFOLK).left = 12 * MINUTE;
        at(monster(Leviathan.BURBLEBACK), 2);
        does(new SeaOrder.Engage());
        run(100);
        int tick = sea().fight.tick;
        realm.rest(600);
        assertEquals(tick, sea().fight.tick);
        assertEquals(12 * MINUTE - 100 - 600 * SECOND, atlas().tribes.get(Tribe.HUMFOLK).left);
    }

    // --- The balance

    @Test
    void fourColoniesSendTwoHundredGoodsInOneMinute() {
        double[] sent = new double[5];
        for (int count = 1; count <= 4; count++) {
            colony(Isle.values()[count], Hut.CAMP, 5);
            double sum = 0;
            for (Stuff stuff : Stuff.values()) sum += new Colonies(realm, lord).sent(stuff, 60);
            sent[count] = sum;
        }
        assertArrayEquals(new double[]{0, 50, 100, 150, 200}, sent, 1e-6);
    }
}
