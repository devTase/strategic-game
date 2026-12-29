package org.hsh.games.aoe.engine;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Programs, megaprojects, dilemmas, truces, walls, corporate strikes and modes. */
class OpsTest {
    private static final Map<UnitType, Integer> DRONES = Map.of(UnitType.DRONE, 30);

    private static TestWorld rich(int players) {
        TestWorld t = new TestWorld(players).noShields();
        for (int i = 0; i < players; i++) {
            t.phase(i, TechPhase.values()[6]).level(i, BuildingType.RESOURCE_DEPOT, 10).stock(i, 9000);
        }
        return t;
    }

    @Test
    void aProgramCostsDataAndNeedsTimeBeforeItRunsAgain() {
        TestWorld t = rich(1);
        int data = t.player(0).amount(ResourceType.DATA);
        t.send(0, new Command.Gather(t.player(0).operatives().getFirst().id(), ResourceType.ENERGY));
        double normal = t.view(0).gatherPerTick(ResourceType.ENERGY);
        assertTrue(t.send(0, new Command.RunProgram(Program.OVERCLOCK)).ok());
        assertTrue(t.player(0).amount(ResourceType.DATA) < data);
        assertEquals(1.5 * normal, t.view(0).gatherPerTick(ResourceType.ENERGY), 1e-9);
        assertFalse(t.send(0, new Command.RunProgram(Program.OVERCLOCK)).ok());
        t.run(Program.OVERCLOCK.cooldown);
        assertTrue(t.send(0, new Command.RunProgram(Program.OVERCLOCK)).ok());
    }

    @Test
    void aProgramWithoutATargetIsRefusedAndCostsNothing() {
        TestWorld t = rich(2);
        int data = t.player(0).amount(ResourceType.DATA);
        for (Program program : new Program[]{Program.EMP, Program.BLITZ, Program.OVERTIME}) {
            assertFalse(t.send(0, new Command.RunProgram(program)).ok(), program.label);
        }
        assertEquals(data, t.player(0).amount(ResourceType.DATA));
        assertEquals(0, t.player(0).readyAt(Program.EMP));
    }

    @Test
    void anEmpHurtsTheArmyOnItsWayAndNoUnitIsCountedTwice() {
        TestWorld t = rich(2).units(0, UnitType.DRONE, 30);
        t.send(0, new Command.RaidPlayer(1, DRONES));
        assertTrue(t.send(1, new Command.RunProgram(Program.EMP)).ok());
        t.run(2 * Rules.RAID_TICKS + 2);
        assertTrue(t.player(0).unitsHome(UnitType.DRONE) < 25);
        assertEquals(0, t.player(0).unitsAway(UnitType.DRONE));
    }

    @Test
    void blitzBringsTheArmyFaster() {
        TestWorld t = rich(2).units(0, UnitType.DRONE, 30);
        t.send(0, new Command.RaidPlayer(1, DRONES));
        int before = t.view(0).myRaids().getFirst().remaining();
        assertTrue(t.send(0, new Command.RunProgram(Program.BLITZ)).ok());
        assertEquals(before / 3, t.view(0).myRaids().getFirst().remaining());
    }

    @Test
    void onlyTheFirstPlayerGetsAMegaprojectAndTheOtherGetsMoneyBack() {
        TestWorld t = rich(2);
        int slots = Rules.operativeSlots(t.player(0));
        assertTrue(t.send(0, new Command.BuildProject(Megaproject.ARCOLOGY)).ok());
        t.run(5);
        assertTrue(t.send(1, new Command.BuildProject(Megaproject.ARCOLOGY)).ok());
        int left = t.player(1).amount(ResourceType.COMPONENTS);
        t.run(Megaproject.ARCOLOGY.ticks);
        assertEquals("Player0", t.view(1).ownerOf(Megaproject.ARCOLOGY));
        assertEquals(slots + 2, Rules.operativeSlots(t.player(0)));
        assertTrue(t.player(1).amount(ResourceType.COMPONENTS) > left);
        assertFalse(t.player(1).isBuilding(Megaproject.ARCOLOGY));
        assertFalse(t.send(1, new Command.BuildProject(Megaproject.ARCOLOGY)).ok());
        Cost second = Megaproject.DATA_HAVEN.cost(t.player(0));
        assertTrue(second.get(ResourceType.DATA) > Megaproject.DATA_HAVEN.cost(t.player(1)).get(ResourceType.DATA));
    }

    @Test
    void eachDilemmaTakesBothAnswers() {
        for (Dilemma dilemma : Dilemma.values()) {
            for (boolean accept : new boolean[]{true, false}) {
                for (int i = 0; i < 12; i++) {
                    TestWorld t = rich(3).run(i);
                    t.player(0).dilemma = dilemma;
                    t.player(0).dilemmaUntil = t.world.tick() + 9;
                    assertTrue(t.send(0, new Command.AnswerDilemma(accept)).ok(), dilemma.name());
                    assertNull(t.player(0).dilemma());
                    assertFalse(t.send(0, new Command.AnswerDilemma(accept)).ok());
                }
            }
        }
    }

    @Test
    void aDilemmaNeedsItsPriceAndEndsAlone() {
        TestWorld t = new TestWorld(1).stock(0, 0);
        t.player(0).dilemma = Dilemma.RACE;
        t.player(0).dilemmaUntil = 5;
        assertFalse(t.send(0, new Command.AnswerDilemma(true)).ok());
        assertEquals(Dilemma.RACE, t.player(0).dilemma());
        t.run(6);
        assertNull(t.player(0).dilemma());
    }

    @Test
    void aTruceStopsRaidsUntilItEnds() {
        TestWorld t = rich(3).units(0, UnitType.DRONE, 30);
        assertTrue(t.send(1, new Command.OfferTruce(0)).ok());
        assertEquals(1, t.view(0).truceOfferFrom());
        assertTrue(t.send(0, new Command.AnswerTruce(true)).ok());
        assertFalse(t.send(0, new Command.RaidPlayer(1, DRONES)).ok());
        assertFalse(t.send(0, new Command.Sabotage(1)).ok());
        t.run(Rules.TRUCE_TICKS).noShields();
        assertTrue(t.send(0, new Command.RaidPlayer(1, Map.of(UnitType.DRONE, 1))).ok());
    }

    @Test
    void wallsProtectADistrictAndFallWithIt() {
        TestWorld t = rich(2).units(1, UnitType.DRONE, 60).run(Rules.PEACE_TICKS);
        assertFalse(t.send(0, new Command.Fortify(0)).ok(), "not my district");
        District district = t.world.districts.getFirst();
        district.owner = 0;
        int before = t.view(1).places().getFirst().defence();
        for (int i = 0; i < Rules.MAX_FORT; i++) assertTrue(t.send(0, new Command.Fortify(0)).ok());
        assertFalse(t.send(0, new Command.Fortify(0)).ok());
        assertTrue(t.view(1).places().getFirst().defence() >= before + Rules.MAX_FORT * Rules.FORT_DEFENCE - 1);
        t.send(1, new Command.SeizeDistrict(0, Map.of(UnitType.DRONE, 60)));
        t.run(Rules.RAID_TICKS + 1);
        assertEquals(1, district.owner());
        assertEquals(0, district.fort());
    }

    @Test
    void aCorporateStrikeTakesStockOrLeavesScrap() {
        TestWorld weak = rich(1);
        weak.world.corporation.start(weak.world, 0, 5000);
        assertEquals(5000, weak.view(0).threats().getFirst().power());
        int before = weak.player(0).amount(ResourceType.CRYPTO);
        weak.run(61);
        assertTrue(weak.player(0).amount(ResourceType.CRYPTO) < before);

        TestWorld strong = rich(1).units(0, UnitType.TURRET, 20);
        strong.world.corporation.start(strong.world, 0, 50);
        strong.run(61);
        assertEquals(1, strong.player(0).stats().strikesRepelled);
        assertTrue(strong.view(0).threats().isEmpty());
    }

    @Test
    void aModeChangesTheStart() {
        World classic = new World(1, 0, Mode.CLASSIC);
        World rush = new World(1, 0, Mode.GOLD_RUSH);
        World war = new World(1, 0, Mode.WARZONE);
        for (World world : new World[]{classic, rush, war}) {
            world.addPlayer("A", true, Origin.NOMAD);
            world.addPlayer("B", false, Origin.NOMAD);
        }
        assertEquals(2 * classic.faction(0).amount(ResourceType.ENERGY), rush.faction(0).amount(ResourceType.ENERGY));
        war.faction(0).addUnits(UnitType.RUNNER, 5);
        assertTrue(war.execute(0, new Command.RaidPlayer(1, Map.of(UnitType.RUNNER, 5))).ok());
    }
}
