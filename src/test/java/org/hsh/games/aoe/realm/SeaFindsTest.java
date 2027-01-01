package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** What the ship finds: events, drifting things, islands and new peoples. */
class SeaFindsTest extends SeaScene {
    private static final double GOOD = 0;
    private static final double BAD = .99;

    private List<Integer> goods() {
        return Arrays.stream(sea().goods).boxed().toList();
    }

    // --- Events

    @Test
    void anAnswerToAnEventChangesTheExpedition() {
        Expedition one = event(Incident.BARREL_MAN, 3);
        Mark mark = atlas().mark(one.mark);
        int before = atlas().marks.size();
        Map<?, ?> event = (Map<?, ?>) view().get("event");
        assertEquals("The man in the barrel", event.get("label"));
        List<?> ways = (List<?>) event.get("ways");
        assertEquals("Take him on board", ((Map<?, ?>) ways.getFirst()).get("label"));
        assertEquals(List.of(List.of(Yield.Type.BARRELS, 1)), ((Map<?, ?>) ways.getFirst()).get("cost"));
        assertEquals("Wave to him", ((Map<?, ?>) ways.getLast()).get("label"));
        assertEquals(List.of(), ((Map<?, ?>) ways.getLast()).get("cost"));
        does(new SeaOrder.Choose(0));
        assertEquals(2, shown().get("barrels"));
        assertEquals(before + 1, atlas().marks.size());
        Mark wreck = atlas().marks.getLast();
        assertEquals(mark.row + 1, wreck.row);
        assertEquals("A wreck", shown(wreck).get("label"));
        assertEquals(MINUTE, ways().get(wreck.id));
        assertEquals(2, wreck.lines.stream().map(atlas()::mark).filter(m -> m.row == 3).limit(2).count());
        assertNull(view().get("event"));
        assertEquals(true, shown(mark).get("isDone"));
        assertEquals("Nobody waits for an answer here.", order(new SeaOrder.Choose(0)));
        luck(GOOD);
        does(new SeaOrder.Steer(wreck.id));
        run(MINUTE);
        assertEquals(List.of(0, 0, 570, 0), goods());
        assertEquals(1, sea().chests);
    }

    @Test
    void anAnswerWithoutItsPriceIsRefused() {
        event(Incident.BARREL_MAN, 0);
        assertEquals("The ship has no barrel for this.", order(new SeaOrder.Choose(0)));
        assertEquals("There is no such answer.", order(new SeaOrder.Choose(2)));
        assertEquals("There is no such answer.", order(new SeaOrder.Choose(-1)));
        does(new SeaOrder.Choose(1));
        assertEquals(List.of(230, 0, 0, 0), goods());
        atlas().mark(sea().mark).isDone = false;
        atlas().mark(sea().mark).incident = Incident.RACE;
        stock(0, 0, 299, 0);
        assertEquals("You need 1 more gold.", order(new SeaOrder.Choose(0)));
        assertEquals(299, stock().get(2));
    }

    /** The answer to an event with this luck. Returns the goods of the ship. */
    private List<Integer> answer(Incident incident, int way, double luck) {
        if (sea() != null) Arrays.fill(sea().goods, 0);
        Expedition one = event(incident, 3);
        atlas().mark(one.mark).isDone = false;
        one.haste = 1;
        one.late = 0;
        one.gems = one.chests = 0;
        one.hull = .5;
        luck(luck);
        does(new SeaOrder.Choose(way));
        return goods();
    }

    @Test
    void eachEventGivesWhatItPromises() {
        stock(0, 0, 0, 0);
        answer(Incident.BOTTLE, 0, GOOD);
        assertEquals(5, sea().gems);
        answer(Incident.BOTTLE, 0, BAD);
        assertEquals(30 * SECOND, sea().late);
        assertEquals(0, sea().gems);
        assertEquals(List.of(0, 0, 300, 0), answer(Incident.BOTTLE, 1, BAD));
        assertEquals(List.of(0, 0, 460, 0), answer(Incident.CAPTAINS, 0, BAD));
        assertEquals(List.of(0, 460, 460, 0), answer(Incident.CAPTAINS, 1, BAD));
        assertEquals(MINUTE, sea().late);
        answer(Incident.FOG, 1, BAD);
        assertEquals(0, sea().late);
        assertEquals(List.of(380, 0, 0, 0), answer(Incident.GULLS, 1, GOOD));
        assertEquals(List.of(0, 0, 0, 0), answer(Incident.GULLS, 1, BAD));
        answer(Incident.OFFENDED, 1, BAD);
        assertEquals(3, sea().gems);
        answer(Incident.RACE, 1, BAD);
        assertEquals(4, sea().barrels);
        assertEquals(List.of(0, 0, 380, 0), answer(Incident.LIBRARY, 1, BAD));
        answer(Incident.MOON, 1, BAD);
        assertEquals(.7, sea().hull, 1e-9);
        answer(Incident.COOK, 0, GOOD);
        assertEquals(5, sea().barrels);
        answer(Incident.COOK, 0, BAD);
        assertEquals(.4, sea().hull, 1e-9);
        assertEquals(List.of(0, 0, 380, 0), answer(Incident.COOK, 1, BAD));
        answer(Incident.WATER_DOOR, 0, GOOD);
        assertEquals(1, sea().chests);
        assertEquals(List.of(230, 0, 0, 0), answer(Incident.WATER_DOOR, 0, BAD));
        answer(Incident.WATER_DOOR, 1, BAD);
        assertEquals(3, sea().gems);
        assertEquals(List.of(0, 230, 0, 0), answer(Incident.SMALL_KING, 1, BAD));
        assertEquals(List.of(0, 0, 0, 0), stock());
    }

    @Test
    void theTownPaysForAnAnswer() {
        stock(300, 0, 300, 0);
        answer(Incident.GULLS, 0, BAD);
        assertEquals(List.of(0, 0, 300, 0), stock());
        assertEquals(.5, sea().haste);
        assertEquals(List.of(0, 0, 910, 0), answer(Incident.RACE, 0, GOOD));
        assertEquals(List.of(0, 0, 0, 0), stock());
        assertEquals("She wins. She wants to race again tomorrow.", raceIsLost());
    }

    private String raceIsLost() {
        stock(0, 0, 300, 0);
        assertEquals(List.of(0, 0, 0, 0), answer(Incident.RACE, 0, .65));
        return last(Report.Type.EVENT).text();
    }

    @Test
    void aFastAndASlowWayComeOnlyOneTime() {
        Expedition one = event(Incident.MOON, 5);
        does(new SeaOrder.Choose(0));
        int next = atlas().mark(one.mark).lines.getFirst();
        assertEquals(30 * SECOND, ways().get(next));
        one.late = 30 * SECOND;
        assertEquals(MINUTE, ways().get(next));
        does(new SeaOrder.Steer(next));
        assertEquals(MINUTE, one.left);
        assertEquals(1, one.haste);
        assertEquals(0, one.late);
    }

    @Test
    void theFogShowsOneMoreRow() {
        Expedition one = event(Incident.FOG, 3);
        Mark mark = atlas().mark(one.mark);
        assertTrue(atlas().marks.stream().filter(m -> m.row == 3).noneMatch(m -> m.isSeen));
        does(new SeaOrder.Choose(0));
        for (int near : mark.lines) for (int far : atlas().mark(near).lines) assertTrue(atlas().mark(far).isSeen);
        assertTrue(atlas().marks.stream().filter(m -> m.row == 4).noneMatch(m -> m.isSeen));
        assertFalse(ways().containsKey(atlas().mark(mark.lines.getFirst()).lines.getFirst()), "the ship cannot jump over a row");
    }

    @Test
    void theIslandThatWasNotThereComesOnTheChart() {
        Expedition one = event(Incident.OFFENDED, 3);
        Mark mark = atlas().mark(one.mark);
        does(new SeaOrder.Choose(0));
        Mark island = atlas().marks.getLast();
        assertEquals(mark.row, island.row);
        assertEquals(Mark.Sign.ISLAND, island.sign);
        assertEquals(1, island.land.kind.sea, "a kind of this sea");
        assertEquals(island.land.name, shown(island).get("label"));
        assertEquals(List.of(), ((Map<?, ?>) shown(island).get("land")).get("places"), "nobody was there yet");
        assertTrue(ways().containsKey(island.id));
        assertNotEquals(mark.column, island.column);
    }

    @Test
    void twoNewPointsNeverLieOnEachOther() {
        event(Incident.OFFENDED, 3);
        Mark mark = atlas().mark(sea().mark);
        Charts charts = new Charts(atlas());
        for (int i = 0; i < 4; i++) charts.addIsland(mark);
        List<Double> columns = atlas().marks.stream().filter(m -> m.sea == 1 && m.row == 1).map(m -> m.column).toList();
        assertEquals(columns.size(), columns.stream().distinct().count());
    }

    @Test
    void theSmallKingSendsAMonsterAwayThatThePlayerKnows() {
        stock(0, 0, 230, 0);
        Mark event = mark(2, Mark.Sign.EVENT);
        event.incident = Incident.SMALL_KING;
        at(event, 3);
        atlas().marks.stream().filter(m -> m.row > 2).forEach(m -> m.isSeen = false);
        assertEquals("No monster is near here.", order(new SeaOrder.Choose(0)));
        assertEquals("No monster is near here.", ((Map<?, ?>) ((List<?>) ((Map<?, ?>) view().get("event")).get("ways")).getFirst()).get("hold"));
        Mark far = mark(5, Mark.Sign.MONSTER);
        far.isSeen = true;
        assertEquals("No monster is near here.", order(new SeaOrder.Choose(0)));
        Mark near = mark(4, Mark.Sign.MONSTER);
        near.isSeen = true;
        does(new SeaOrder.Choose(0));
        assertEquals(List.of(0, 0, 0, 0), stock());
        assertEquals(Mark.Sign.CALM, shown(near).get("sign"));
        assertFalse(near.isBlocked());
        assertTrue(far.isBlocked());
    }

    @Test
    void aBookTeachesAllHeroesOnBoard() {
        event(Incident.LIBRARY, 3);
        does(new SeaOrder.Choose(0));
        Hero odo = lord.heroes.getFirst();
        int all = odo.experience;
        for (int level = 1; level < odo.level; level++) all += 30 + 25 * level;
        assertEquals(150, all);
        assertEquals(odo.hp(), sea().people.stream().filter(u -> u.hero != null).findFirst().orElseThrow().hp);
    }

    @Test
    void allTwelveEventsComeBeforeOneComesAgain() {
        Charts charts = new Charts(atlas());
        for (int round = 0; round < 3; round++) {
            Set<Incident> all = EnumSet.noneOf(Incident.class);
            for (int i = 0; i < 12; i++) all.add(charts.incident());
            assertEquals(12, all.size());
        }
    }

    @Test
    void anEventWithoutAnAnswerStaysOnTheChart() {
        Expedition one = event(Incident.BOTTLE, 3);
        Mark mark = atlas().mark(one.mark);
        does(new SeaOrder.Steer(mark.lines.getFirst()));
        run(MINUTE);
        assertNull(view().get("event") == null ? null : ((Map<?, ?>) view().get("event")).get("id") == Incident.BOTTLE ? "the old one" : null);
        does(new SeaOrder.Steer(mark.id));
        run(10 * SECOND);
        assertEquals(Incident.BOTTLE, ((Map<?, ?>) view().get("event")).get("id"));
    }

    // --- Things in the water

    @Test
    void eachFindGoesOnBoardOneTime() {
        Map<Flotsam, List<Integer>> loot = Map.of(Flotsam.WRECK, List.of(0, 0, 570, 0), Flotsam.LOGS, List.of(0, 760, 0, 0), Flotsam.NET, List.of(760, 0, 0, 0), Flotsam.RAFT, List.of(0, 0, 0, 460), Flotsam.SEA_CHEST, List.of(0, 0, 0, 0));
        Mark mark = mark(1, Mark.Sign.FIND);
        does(new SeaOrder.Depart(1, 8, mark.id, false));
        for (Flotsam flotsam : Flotsam.values()) {
            Arrays.fill(sea().goods, 0);
            sea().gems = 0;
            sea().chests = 0;
            mark.flotsam = flotsam;
            mark.isFound = mark.isDone = false;
            sea().phase = Expedition.Phase.SAILING;
            sea().left = SECOND;
            luck(.5);
            run(SECOND);
            assertEquals(loot.get(flotsam), goods(), flotsam.label);
            assertEquals(flotsam == Flotsam.SEA_CHEST ? 8 : 0, sea().gems);
            assertEquals(0, sea().chests);
            assertTrue(mark.isDone);
            assertEquals(flotsam.label, last(Report.Type.FIND).title());
        }
    }

    // --- Islands

    @Test
    void theLastPlaceOfAnIslandHasATreasure() {
        Mark mark = island(Isle.PALM, 3, 3);
        at(mark, 2);
        Map<?, ?> land = (Map<?, ?>) shown(mark).get("land");
        assertEquals("An X of white stones", ((List<?>) ((List<?>) land.get("places")).getLast()).getFirst());
        assertEquals("Explore all places of the island first.", ((Map<?, ?>) view().get("settle")).get("hold"));
        does(new SeaOrder.Explore(3));
        assertEquals("Your people explore the island.", order(new SeaOrder.Steer(mark.lines.getFirst())));
        run(30 * SECOND - 1);
        assertEquals(List.of(0, 0, 0, 0), goods());
        run(1);
        assertEquals(List.of(0, 0, 570, 0), goods());
        assertEquals(1, sea().chests);
        assertEquals(2, sea().barrels);
        assertEquals(4, ((Map<?, ?>) shown(mark).get("land")).get("count"));
        stock(2000, 2000, 0, 1000);
        assertNull(((Map<?, ?>) view().get("settle")).get("hold"), "the player can make a colony");
        assertEquals(List.of(800, 1000, 0, 500), ((Map<?, ?>) view().get("settle")).get("price"));
    }

    @Test
    void theOtherPlacesGiveGoodsOfTheIslandOrASmallSurprise() {
        Mark mark = island(Isle.BIRD, 0, 3);
        at(mark, 2);
        luck(.5);
        explore(0);
        assertEquals(List.of(230, 0, 0, 0), goods(), "food is the first good of a bird island");
        luck(.6);
        explore(1);
        assertEquals(List.of(230, 0, 0, 230), goods());
        luck(GOOD);
        explore(2);
        assertEquals(List.of(230, 0, 0, 230), goods());
        assertEquals(2, sea().gems);
        assertEquals("Your people know this place already.", order(new SeaOrder.Explore(2)));
        assertEquals("Your people know this place already.", order(new SeaOrder.Explore(4)));
        assertEquals(Nook.SOUP.text, last(Report.Type.PLACE).text());
        assertEquals(0, sea().chests);
    }

    private void explore(int place) {
        does(new SeaOrder.Explore(place));
        run(30 * SECOND);
    }

    @Test
    void onlyAnIslandHasPlaces() {
        event(Incident.FOG, 3);
        assertEquals("There is no island here.", order(new SeaOrder.Explore(0)));
        assertEquals("No monster is here.", order(new SeaOrder.Engage()));
        assertEquals("No monster is here.", order(new SeaOrder.TurnBack()));
        assertEquals("Your ship must be at an island.", order(new SeaOrder.Settle()));
    }

    @Test
    void thePlacesOfAnIslandWaitForTheNextShip() {
        Mark mark = island(Isle.PALM, 0, 3);
        at(mark, 2);
        explore(0);
        does(new SeaOrder.GoHome());
        run(MINUTE);
        assertEquals(1, mark.land.count());
        assertTrue(mark.isFound);
        assertTrue(ways().containsKey(mark.id));
    }

    // --- The new peoples

    private Mark people(Tribe tribe) {
        Mark mark = island(Isle.CORAL, 0, 3);
        mark.land.tribe = tribe;
        Mark before = atlas().marks.stream().filter(m -> m.lines.contains(mark.id)).findFirst().orElseThrow();
        at(before, 5);
        does(new SeaOrder.Steer(mark.id));
        run(MINUTE);
        return mark;
    }

    private Map<?, ?> tribe() {
        return (Map<?, ?>) ((List<?>) view().get("tribes")).getFirst();
    }

    @Test
    void aTradeMakesTheTrustOfANewPeopleGrow() {
        people(Tribe.PATCHWRIGHTS);
        assertEquals(20, tribe().get("trust"));
        assertEquals("Strangers", tribe().get("standing"));
        assertEquals(0, tribe().get("trades"), "the first trade has a show");
        stock(0, 1000, 0, 0);
        assertEquals(List.of(0, 760, 0, 0), tribe().get("asks"));
        assertEquals(List.of(0, 0, 680, 0), tribe().get("pays"));
        does(new SeaOrder.Barter(Tribe.PATCHWRIGHTS));
        assertEquals(List.of(0, 240, 680, 0), stock());
        assertEquals(30, tribe().get("trust"));
        assertEquals("Guests", tribe().get("standing"));
        assertEquals(1, tribe().get("trades"));
        assertEquals(50, tribe().get("next"));
        assertEquals(12 * MINUTE, tribe().get("left"));
        stock(0, 2000, 0, 0);
        assertEquals("The Patchwrights are not ready for the next trade.", order(new SeaOrder.Barter(Tribe.PATCHWRIGHTS)));
        does(new SeaOrder.GoHome());
        run(12 * MINUTE - SECOND);
        assertEquals(SECOND, tribe().get("left"));
        assertNotNull(tribe().get("hold"));
        run(SECOND);
        assertNull(tribe().get("hold"), "it needs no ship");
        assertEquals(List.of(0, 0, 780, 0), tribe().get("pays"), "guests get 15% more");
    }

    @Test
    void theFirstTradeNeedsTheShip() {
        assertEquals("You did not meet this people yet.", order(new SeaOrder.Barter(Tribe.PATCHWRIGHTS)));
        Mark mark = people(Tribe.PATCHWRIGHTS);
        stock(0, 759, 0, 0);
        assertEquals("You need 1 more wood.", order(new SeaOrder.Barter(Tribe.PATCHWRIGHTS)));
        stock(0, 760, 0, 0);
        does(new SeaOrder.Steer(atlas().marks.stream().filter(m -> m.isOpen() && m.row == 1).findFirst().orElseThrow().id));
        assertEquals("Your ship must be there.", order(new SeaOrder.Barter(Tribe.PATCHWRIGHTS)));
        assertEquals(mark.id, sea().mark);
    }

    /** Trades until the people has this trust. */
    private void befriend(Tribe tribe, int trust) {
        Kinship kinship = atlas().tribes.computeIfAbsent(tribe, t -> new Kinship());
        kinship.trust = trust - Barters.TRUST;
        kinship.left = 0;
        if (kinship.standing() == Standing.STRANGERS) return;
        Arrays.fill(lord.stock, 5000);
        does(new SeaOrder.Barter(tribe));
        assertEquals(trust, kinship.trust);
    }

    @Test
    void friendsHelpForEver() {
        assertFalse(atlas().isFriend(Tribe.SNAILHERDS));
        befriend(Tribe.SNAILHERDS, 40);
        assertFalse(atlas().isFriend(Tribe.SNAILHERDS));
        befriend(Tribe.SNAILHERDS, 50);
        assertTrue(atlas().isFriend(Tribe.SNAILHERDS));
        assertEquals(Tribe.SNAILHERDS.friend, last(Report.Type.FRIEND).text());
        stock(200, 0, 0, 0);
        depart(3);
        assertEquals(0, stock().getFirst(), "one barrel is free");
        assertEquals(3, sea().barrels);
    }

    @Test
    void theCorkkeepersShowTheSignsOneRowFarther() {
        Mark found = mark(1, 0);
        at(found, 3);
        Mark far = atlas().mark(atlas().mark(found.lines.getFirst()).lines.getFirst());
        assertFalse(far.isSeen);
        befriend(Tribe.CORKKEEPERS, 50);
        assertTrue(far.isSeen);
        int next = found.lines.getFirst();
        atlas().mark(next).sign = Mark.Sign.CALM;
        does(new SeaOrder.Steer(next));
        run(MINUTE);
        assertTrue(atlas().mark(atlas().mark(atlas().mark(next).lines.getFirst()).lines.getFirst()).isSeen);
    }

    @Test
    void aFamilyGivesARoyalChestOneTime() {
        int chests = lord.prize;
        befriend(Tribe.HUMFOLK, 100);
        assertEquals(chests + 1, lord.prize);
        assertEquals("Family", tribe().get("standing"));
        assertEquals(0, tribe().get("next"));
        atlas().tribes.get(Tribe.HUMFOLK).left = 0;
        does(new SeaOrder.Barter(Tribe.HUMFOLK));
        assertEquals(chests + 1, lord.prize);
        assertEquals(100, tribe().get("trust"), "trust has a limit");
    }

    @Test
    void eachPeopleHasItsPrice() {
        Map<Tribe, List<Price>> prices = Map.of(Tribe.PATCHWRIGHTS, List.of(new Price(0, 760, 0, 0), new Price(0, 0, 680, 0)), Tribe.HUMFOLK, List.of(new Price(760, 0, 0, 0), new Price(0, 0, 0, 630)),
                Tribe.SNAILHERDS, List.of(new Price(0, 0, 0, 760), new Price(910, 0, 0, 0)), Tribe.CORKKEEPERS, List.of(new Price(0, 0, 760, 0), new Price(0, 840, 0, 0)));
        Barters barters = new Barters(realm, lord);
        for (Tribe tribe : Tribe.values()) {
            atlas().tribes.put(tribe, new Kinship());
            assertEquals(prices.get(tribe), List.of(barters.asks(tribe), barters.pays(tribe)), tribe.label);
        }
        atlas().tribes.get(Tribe.PATCHWRIGHTS).trust = 50;
        assertEquals(880, barters.pays(Tribe.PATCHWRIGHTS).gold());
    }

    @Test
    void theTreasureOfAPeopleIsAnOrnamentForTheTown() {
        Mark mark = people(Tribe.HUMFOLK);
        mark.land.explored[3] = false;
        explore(3);
        assertEquals(570, sea().goods[2]);
        assertEquals(0, sea().chests);
        assertEquals(1, lord.decor.stored(Ornament.HUMMING_STONE));
        int gems = lord.gems;
        mark.land.explored[3] = false;
        explore(3);
        assertEquals(1, lord.decor.stored(Ornament.HUMMING_STONE));
        assertEquals(gems + 20, lord.gems);
        for (int i = 0; i < 3; i++) explore(i);
        assertEquals("The Humfolk live here already.", order(new SeaOrder.Settle()));
        assertNull(view().get("settle"));
    }
}
