package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The ship of the player in the unknown sea, from its dock to its dock. */
class ExpeditionTest extends SeaScene {
    private List<Unit> squad() {
        return realm.quests.units(lord, 1);
    }

    @Test
    void anExpeditionLeavesWithAGalleonPeopleAndFood() {
        int people = realm.people(P);
        int score = realm.score(lord);
        does(new SeaOrder.Depart(1, 5, mark(1, 0).id, false));
        assertEquals(List.of(1500, 0, 0, 0), stock());
        assertEquals("SAILING", shown().get("phase").toString());
        assertEquals(MINUTE, shown().get("left"));
        assertEquals(5, shown().get("barrels"));
        assertEquals(List.of(1, 11), shown().get("people"));
        assertEquals(mark(1, 0).id, shown().get("target"));
        assertTrue(squad().isEmpty());
        assertNull(realm.units.get(ship.id));
        assertFalse(realm.census.units(P).contains(ship));
        assertEquals(people, realm.people(P));
        assertEquals(score, realm.score(lord));
    }

    @Test
    void anExpeditionWithLessThanThreeBarrelsIsRefused() {
        assertEquals("Load 3 to 8 barrels.", order(new SeaOrder.Depart(1, 2, mark(1, 0).id, false)));
        assertEquals("Load 3 to 8 barrels.", order(new SeaOrder.Depart(1, 9, mark(1, 0).id, false)));
        assertEquals(List.of(2000, 0, 0, 0), stock());
        assertSame(ship, realm.units.get(ship.id));
        assertEquals(11, squad().size());
        assertNull(sea());
        does(new SeaOrder.Depart(1, 8, mark(1, 0).id, false));
        assertEquals(1200, stock().getFirst());
    }

    @Test
    void theShipFindsAPointAndTheChartShowsTheNextOnes() {
        Mark first = mark(1, 1);
        first.lines.clear();
        first.lines.addAll(List.of(mark(2, 1).id, mark(2, 2).id));
        does(new SeaOrder.Depart(1, 5, first.id, false));
        assertNull(shown(mark(2, 1)));
        run(MINUTE - 1);
        assertFalse(first.isFound);
        run(1);
        assertTrue(first.isFound);
        assertEquals(4, shown().get("barrels"));
        assertNotNull(shown(first).get("label"));
        for (Mark next : List.of(mark(2, 1), mark(2, 2))) {
            assertEquals(next.sign, shown(next).get("sign"));
            assertNull(shown(next).get("label"), "only the sign");
            assertEquals(MINUTE, ways().get(next.id));
        }
        assertNull(shown(mark(2, 0)));
        run(5 * MINUTE);
        assertEquals("WAITING", shown().get("phase").toString());
        assertEquals(first.id, shown().get("mark"));
        assertEquals(4, sea().barrels);
    }

    @Test
    void thePlayerCallsTheShipHome() {
        Mark mark = mark(4, Mark.Sign.ISLAND);
        Expedition one = at(mark, 2);
        one.goods[1] = 900;
        one.goods[2] = 600;
        one.chests = 1;
        stock(0, 0, 0, 0);
        int prizes = lord.prize;
        does(new SeaOrder.GoHome());
        assertEquals(2 * MINUTE, shown().get("left"));
        run(2 * MINUTE - 1);
        assertNotNull(sea());
        run(1);
        assertNull(sea());
        assertNull(view().get("ship"));
        assertEquals(11, squad().size());
        for (Unit unit : squad()) assertTrue(Math.hypot(unit.x - dock.centreX(), unit.y - dock.centreY()) < 12);
        assertEquals(realm.quests.units(lord, 1).stream().filter(u -> u.hero != null).findFirst().orElseThrow().id, lord.heroes.getFirst().unit);
        Unit back = realm.units.values().stream().filter(u -> u.kind == Kind.GALLEON).findFirst().orElseThrow();
        assertTrue(Realm.gap(back, dock.x, dock.y, dock.structure.size) <= 6);
        assertEquals(back.maxHp(), back.hp);
        List<Prize> shown = lord.prizes.stream().filter(p -> p.number() > prizes).toList();
        assertEquals(2, shown.size());
        assertEquals(new Price(200, 900, 600, 0), shown.getFirst().loot());
        assertEquals(List.of(200, 900, 600 + shown.getLast().gold(), 0), stock());
        assertTrue(hasNews("Squad 1 is back from the unknown sea."));
        assertTrue(ways().containsKey(mark.lines.getFirst()), "the next ship can go on from here");
    }

    @Test
    void theNextShipSailsFastOverKnownPointsAndWithoutABarrel() {
        Mark mark = mark(4, Mark.Sign.ISLAND);
        at(mark, 2);
        does(new SeaOrder.GoHome());
        run(2 * MINUTE);
        ship = realm.units.values().stream().filter(u -> u.kind == Kind.GALLEON).findFirst().orElseThrow();
        assertEquals(40 * SECOND, ways().get(mark.id));
        assertEquals(40 * SECOND + 3 * MINUTE, ways().get(mark.lines.getFirst()));
        bringHome();
        stock(300, 0, 0, 0);
        does(new SeaOrder.Depart(1, 3, mark.id, false));
        run(40 * SECOND);
        assertEquals(mark.id, sea().mark);
        assertEquals(3, sea().barrels);
    }

    @Test
    void aTownOnAMapWithoutASeaBorrowsAShip() {
        use(new Realm(5));
        assertEquals(0, realm.sea.size());
        stock(2000, 0, 1000, 0);
        assertEquals("Build a dock first.", order(new SeaOrder.Depart(1, 5, mark(1, 0).id, false)));
        int people = realm.people(P);
        does(new SeaOrder.Depart(1, 5, mark(1, 0).id, true));
        assertEquals(List.of(1500, 0, 600, 0), stock());
        assertEquals(MINUTE, shown().get("left"));
        assertEquals(5, shown().get("barrels"));
        assertEquals(100L, shown().get("hull"));
        assertEquals(people, realm.people(P));
        does(new SeaOrder.GoHome());
        run(30 * SECOND);
        assertNull(sea());
        assertEquals(11, squad().size());
        assertTrue(realm.quests.isHome(lord, squad()));
        assertTrue(realm.units.values().stream().noneMatch(u -> u.kind == Kind.GALLEON), "the ship goes back to the harbour master");
        assertEquals(List.of(2000, 0, 600, 0), stock());
    }

    // --- Who can go

    private void bringHome() {
        for (Unit unit : squad()) {
            unit.stand();
            unit.x = realm.centre(P).x - 1.5;
            unit.y = realm.centre(P).y + 4.5;
        }
    }

    private String depart(boolean isBorrowed) {
        return order(new SeaOrder.Depart(1, 3, mark(1, 0).id, isBorrowed));
    }

    @Test
    void aShipLeavesOnlyFromADockWithAnEmptyGalleon() {
        ship.x += 20;
        assertEquals("Bring an empty galleon to your dock first.", depart(false));
        ship.x -= 20;
        ship.crew = new Crew();
        ship.crew.people.add(hero);
        assertEquals("Bring an empty galleon to your dock first.", depart(false));
        ship.crew.people.clear();
        dock.isReady = false;
        assertEquals("Build a dock first.", depart(false));
        assertEquals("Build a dock first.", depart(true), "there is a sea near this town");
        dock.isReady = true;
        assertEquals("You need 400 more gold.", depart(true));
        stock(300, 0, 400, 0);
        assertEquals("", depart(true));
        assertSame(ship, realm.units.get(ship.id), "the own galleon stays");
        assertEquals("Your ship is at sea already.", depart(false));
    }

    @Test
    void theSeaWaitsForTheAgeOfCastles() {
        lord.age = Age.GUILDS;
        assertEquals("You need the Age of Castles.", depart(false));
        lord.age = Age.CASTLES;
        assertEquals("", depart(false));
    }

    /** The squad stands on the far side of the dock, so the town center is out of reach. */
    private void standBehindTheDock(double gap) {
        Site centre = realm.centre(P);
        double x = dock.centreX() - centre.centreX();
        double y = dock.centreY() - centre.centreY();
        for (Unit unit : squad()) {
            unit.x = dock.centreX() + x / Math.hypot(x, y) * gap;
            unit.y = dock.centreY() + y / Math.hypot(x, y) * gap;
        }
    }

    @Test
    void aSquadAtTheDockCanSailAgain() {
        standBehindTheDock(16.5);
        assertEquals("Bring the squad to your town first.", depart(false));
        standBehindTheDock(15.5);
        dock.isReady = false;
        assertEquals("Bring the squad to your town first.", new Expeditions(realm, lord).obstacle(lord.squad(1)), "the dock is not ready");
        dock.isReady = true;
        assertEquals("", depart(false));
        does(new SeaOrder.GoHome());
        run(5 * MINUTE);
        assertNull(sea());
        stock(2000, 0, 0, 0);
        assertEquals("", depart(false), "the squad came home at the dock");
    }

    @Test
    void aSquadNeedsAHeroAndFiveSoldiersAtHome() {
        hero.squad = 0;
        assertEquals("A hero must lead the squad.", depart(false));
        hero.squad = 1;
        List<Unit> soldiers = squad().stream().filter(u -> u.hero == null).toList();
        soldiers.stream().skip(4).forEach(u -> u.squad = 0);
        assertEquals("Take at least 5 soldiers.", depart(false));
        soldiers.forEach(u -> u.squad = 1);
        soldiers.getFirst().task = Task.FIGHT;
        assertEquals("This squad fights now.", depart(false));
        soldiers.getFirst().task = Task.IDLE;
        double x = soldiers.getFirst().x;
        soldiers.getFirst().x += 30;
        assertEquals("Bring the squad to your town first.", depart(false));
        soldiers.getFirst().x = x;
        soldiers(90, 1);
        assertEquals("The ship has room for 100 people.", depart(false));
        squad().stream().filter(u -> u.hero == null).limit(1).forEach(u -> u.squad = 0);
        assertEquals("", depart(false));
        assertEquals(100, sea().people.size());
    }

    @Test
    void anEmptySquadAndOneOnAMissionDoNotGo() {
        assertEquals("There is no such squad.", order(new SeaOrder.Depart(5, 3, mark(1, 0).id, false)));
        assertEquals("Nobody is in this squad.", order(new SeaOrder.Depart(2, 3, mark(1, 0).id, false)));
        lord.squad(1).journey = new Squad.Journey(null, List.of(), 0);
        assertEquals("This squad is on a mission.", depart(false));
    }

    @Test
    void foodAndTheWayAreChecked() {
        stock(299, 0, 0, 0);
        assertEquals("You need 1 more food.", depart(false));
        stock(300, 0, 0, 0);
        assertEquals("The ship does not know the way.", order(new SeaOrder.Depart(1, 3, mark(2, 0).id, false)));
        assertEquals("The ship does not know the way.", order(new SeaOrder.Depart(1, 3, 999, false)));
        assertEquals("", depart(false));
        assertEquals(0, stock().getFirst());
    }

    // --- Who is at sea is away

    @Test
    void aSquadAtSeaIsAwayForAllOtherWork() {
        Site hall = realm.place(P, Structure.HERO_HALL, realm.centre(P).x + 8, realm.centre(P).y);
        hall.finish();
        Hero odo = lord.heroes.getFirst();
        realm.lords.get(1).heroes.add(new Hero(Champion.ODO));
        lord.fellowship.clan = new Clan(1, "Oaken Shield", ClanScene.BANNER, List.of(1));
        lord.fellowship.chase = new Chase(1, Behemoth.BARROWBACK, 1000, 7, 0, 0);
        lord.fellowship.left.put(P, 1);
        depart(3);
        assertEquals(Hero.AWAY, odo.unit);
        assertEquals("This squad is at sea.", realm.execute(P, new Order.Form(1, List.of())).text());
        assertEquals("This squad is at sea.", realm.execute(P, new Order.PickBest(1, 10)).text());
        assertEquals("This squad is at sea.", realm.execute(P, new Order.Send(1, 1)).text());
        assertEquals("This squad is at sea.", realm.execute(P, new Order.Challenge(1, 1, null)).text());
        assertEquals("This squad is at sea.", realm.execute(P, new ClanOrder.Assail(1, List.of())).text());
        assertEquals("This hero is away.", realm.execute(P, new Order.Appoint(2, Champion.ODO, true)).text());
        assertEquals("This hero is on the map already.", realm.execute(P, new Order.Summon(Champion.ODO)).text());
        assertEquals(1, new Muster(realm, lord).squadOf(odo));
        assertTrue(realm.missing(lord, lord.squad(1)).isEmpty(), "nobody is missing");
        Map<?, ?> squad = (Map<?, ?>) ((List<?>) RealmView.state(realm, P, 0).get("squads")).getFirst();
        assertEquals(11, squad.get("count"));
        assertEquals(false, squad.get("isHome"));
        assertNull(lord.away(2));
    }

    @Test
    void theShipComesToTheNearestCoastWhenTheDockIsGone() {
        depart(3);
        sea().hull = .5;
        realm.remove(dock);
        does(new SeaOrder.GoHome());
        run(30 * SECOND);
        Unit back = realm.units.values().stream().filter(u -> u.kind == Kind.GALLEON).findFirst().orElseThrow();
        assertEquals(150, back.hp, 2);
        assertTrue(realm.isWater(back.tileX(), back.tileY()));
        assertEquals(11, squad().size());
        assertTrue(realm.quests.isHome(lord, squad()));
        assertEquals(2000, stock().getFirst());
    }

    @Test
    void aHurtGalleonKeepsItsHealthAtSea() {
        ship.hp = 120;
        depart(3);
        assertEquals(40L, shown().get("hull"));
    }

    @Test
    void theHealthiestGalleonLeaves() {
        ship.hp = 120;
        Unit second = galleon();
        depart(3);
        assertSame(second, sea().ship);
    }

    // --- The ways

    @Test
    void newPointsTakeLongerFartherAway() {
        List<Integer> minutes = List.of(1, 1, 2, 2, 3, 3);
        for (int row = 2; row <= Charts.ROWS; row++) {
            Mark mark = mark(row, 1);
            Mark before = atlas().marks.stream().filter(m -> m.lines.contains(mark.id)).findFirst().orElseThrow();
            at(before, 3);
            if (before.isBlocked()) before.isDone = true;
            mark.isSeen = true;
            assertEquals(minutes.get(row - 1) * MINUTE, ways().get(mark.id), "row " + row);
            atlas().marks.forEach(m -> m.isFound = false);
        }
    }

    @Test
    void theWayHomeTakesFourMinutesAtMost() {
        assertEquals(30 * SECOND, Charts.home(mark(1, 0)));
        assertEquals(30 * SECOND, Charts.home(null));
        assertEquals(3 * MINUTE, Charts.home(mark(6, 0)));
        assertEquals(4 * MINUTE, Charts.home(new Mark(99, 2, 2, 0, Mark.Sign.CALM)));
        assertEquals(4 * MINUTE, Charts.home(new Mark(99, 4, 2, 0, Mark.Sign.CALM)));
    }

    @Test
    void aShipWithoutABarrelSailsOnlyOverKnownPoints() {
        Mark mark = mark(2, 1);
        at(mark, 0);
        Mark before = atlas().marks.stream().filter(m -> m.isFound && m.row == 1).findFirst().orElseThrow();
        assertEquals("The ship has no barrel for a new point.", order(new SeaOrder.Steer(mark.lines.getFirst())));
        assertEquals("The ship does not know the way.", order(new SeaOrder.Steer(mark.id)));
        does(new SeaOrder.Steer(before.id));
        assertEquals(10 * SECOND, sea().left);
        assertEquals("The ship is on its way.", order(new SeaOrder.Steer(mark.id)));
        run(10 * SECOND);
        assertEquals(before.id, sea().mark);
        assertEquals(0, sea().barrels);
    }

    @Test
    void sailsALighthouseAndASignalFireMakeTheWaysShorter() {
        lord.estate.sail = .1;
        lord.studies[Research.NEW_SAILS.ordinal()] = 1;
        double part = 1.1 + lord.gain(Research.NEW_SAILS);
        assertEquals(part, new Expeditions(realm, lord).speed(), 1e-9);
        depart(3);
        // Works counts again each second.
        assertEquals(Math.round(60 / part) * SECOND, sea().left);
    }

    @Test
    void aShipOnItsWayCanTurnHome() {
        depart(4);
        run(30 * SECOND);
        does(new SeaOrder.GoHome());
        assertEquals("The ship is on its way home.", order(new SeaOrder.GoHome()));
        run(30 * SECOND);
        assertNull(sea());
        assertEquals(2000, stock().getFirst(), "no barrel was used");
        assertFalse(mark(1, 0).isFound);
        assertEquals("You have no ship at sea.", order(new SeaOrder.GoHome()));
        assertEquals("You have no ship at sea.", order(new SeaOrder.Steer(1)));
    }

    @Test
    void onlyThePlayerSails() {
        assertEquals("Only your town can do this.", realm.execute(1, new SeaOrder.GoHome()).text());
        assertTrue(realm.lords.get(1).atlas.marks.isEmpty());
    }
}
