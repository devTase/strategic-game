package org.hsh.games.aoe.engine;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WarTest {
    private static final Map<UnitType, Integer> DRONES = Map.of(UnitType.DRONE, 30);

    private static TestWorld ready() {
        return new TestWorld(3).noShields().units(0, UnitType.DRONE, 30);
    }

    @Test
    void aStrongRaidWinsAndBringsLootHome() {
        TestWorld t = ready().stock(1, 500).stock(0, 0);
        assertTrue(t.send(0, new Command.RaidPlayer(1, DRONES)).ok());
        assertEquals(0, t.player(0).unitsHome(UnitType.DRONE));
        assertEquals(1, t.view(1).threats().size());
        t.run(Rules.RAID_TICKS);
        assertEquals(1, t.player(0).stats().raidsWon());
        assertTrue(t.player(1).amount(ResourceType.CRYPTO) < 500);
        assertEquals(0, t.player(0).amount(ResourceType.CRYPTO), "the loot is still on its way");
        t.run(Rules.RAID_TICKS);
        assertTrue(t.player(0).amount(ResourceType.CRYPTO) > 0);
        assertTrue(t.player(0).unitsHome(UnitType.DRONE) >= 27);
        assertEquals(0, t.player(0).unitsAway(UnitType.DRONE));
    }

    @Test
    void aHopelessRaidLosesUnits() {
        TestWorld t = new TestWorld(2).noShields().units(0, UnitType.RUNNER, 2).units(1, UnitType.SENTINEL, 20);
        t.send(0, new Command.RaidPlayer(1, Map.of(UnitType.RUNNER, 2)));
        t.run(2 * Rules.RAID_TICKS);
        assertEquals(1, t.player(1).stats().raidsRepelled());
        assertTrue(t.player(0).unitsHome(UnitType.RUNNER) < 2);
        assertEquals(0, t.player(0).unitsAway(UnitType.RUNNER));
    }

    @Test
    void protectionStopsNewRaidsAndAnAttackerLosesItsOwn() {
        TestWorld t = new TestWorld(3).units(0, UnitType.DRONE, 30);
        assertFalse(t.send(0, new Command.RaidPlayer(1, DRONES)).ok());
        t.player(1).shieldUntil = 0;
        assertTrue(t.send(0, new Command.RaidPlayer(1, DRONES)).ok());
        assertEquals(0, t.view(1).rivals().stream().filter(r -> r.id() == 0).findFirst().orElseThrow().shieldTicks());
        t.run(Rules.RAID_TICKS);
        t.units(2, UnitType.DRONE, 30);
        assertFalse(t.send(2, new Command.RaidPlayer(1, DRONES)).ok(), "a raided player has protection");
    }

    @Test
    void onlyUnitsAtHomeCanLeave() {
        TestWorld t = ready();
        assertFalse(t.send(0, new Command.RaidPlayer(1, Map.of())).ok());
        assertFalse(t.send(0, new Command.RaidPlayer(1, Map.of(UnitType.DRONE, 31))).ok());
        assertFalse(t.send(0, new Command.RaidPlayer(1, Map.of(UnitType.DRONE, -1))).ok());
        assertFalse(t.send(0, new Command.RaidPlayer(0, DRONES)).ok(), "not against yourself");
        assertEquals(30, t.player(0).unitsHome(UnitType.DRONE));
    }

    @Test
    void aDistrictPaysItsNewOwner() {
        TestWorld t = ready();
        t.send(0, new Command.SeizeDistrict(2, DRONES));
        t.run(2 * Rules.RAID_TICKS);
        assertEquals(1, t.view(0).districtCount());
        assertTrue(t.view(0).netPerTick(ResourceType.COMPONENTS) > 0);
        assertFalse(t.send(0, new Command.SeizeDistrict(2, Map.of(UnitType.DRONE, 1))).ok());
    }

    @Test
    void aSpyShowsTheArmyAndASabotageStopsABuilding() {
        TestWorld t = new TestWorld(2).noShields().phase(0, TechPhase.POST_SINGULARITY).level(0, BuildingType.COMM_RELAY, 8)
                .units(1, UnitType.SENTINEL, 4).level(1, BuildingType.RESOURCE_DEPOT, 1).stock(0, 1000);
        assertNull(t.view(0).intelOn(1));
        for (int i = 0; i < 5 && t.view(0).intelOn(1) == null; i++) {
            t.send(0, new Command.Spy(1));
            t.run(Rules.SPY_TICKS);
        }
        assertEquals(4, t.view(0).intelOn(1).unitsHome().get(UnitType.SENTINEL));
        for (int i = 0; i < 5 && t.player(1).offlineUntil(BuildingType.RESOURCE_DEPOT) == 0; i++) {
            t.send(0, new Command.Sabotage(1));
            t.run(Rules.SPY_TICKS);
        }
        assertEquals(0, Economy.incomePerTick(t.world, t.player(1), ResourceType.ENERGY));
        t.run(Rules.SABOTAGE_TICKS);
        assertTrue(Economy.incomePerTick(t.world, t.player(1), ResourceType.ENERGY) > 0);
    }

    @Test
    void membersOfACellCannotAttackEachOther() {
        TestWorld t = ready().phase(0, TechPhase.NEURAL_NEXUS).phase(1, TechPhase.NEURAL_NEXUS).phase(2, TechPhase.NEURAL_NEXUS);
        double alone = t.view(0).defence();
        assertTrue(t.send(0, new Command.FoundCell("Zero")).ok());
        assertTrue(t.send(0, new Command.Invite(1)).ok());
        assertTrue(t.send(1, new Command.AnswerInvite(true)).ok());
        assertFalse(t.send(0, new Command.RaidPlayer(1, DRONES)).ok());
        assertTrue(t.view(0).defence() > alone);
        assertFalse(t.send(0, new Command.Invite(2)).ok(), "one player always stays outside");
        t.send(0, new Command.LeaveCell());
        assertEquals(1, t.view(1).cell().leader());
        assertTrue(t.send(0, new Command.RaidPlayer(1, DRONES)).ok());
    }

    @Test
    void aCellGivesNoPeaceWithThePlayerThatControlsTheCity() {
        TestWorld t = ready().phase(0, TechPhase.NEURAL_NEXUS).phase(1, TechPhase.NEURAL_NEXUS);
        t.send(0, new Command.FoundCell("Zero"));
        t.send(0, new Command.Invite(1));
        t.send(1, new Command.AnswerInvite(true));
        for (int i = 0; i < Rules.DISTRICTS_TO_DOMINATE; i++) t.world.districts.get(i).owner = 1;
        assertTrue(t.view(0).places().getFirst().peace());
        t.run(1);
        assertFalse(t.view(0).places().getFirst().peace());
        assertTrue(t.send(0, new Command.RaidPlayer(1, DRONES)).ok());
    }

    @Test
    void aSecondArmyOfTheOwnerIsNoThreat() {
        TestWorld t = ready();
        t.send(0, new Command.SeizeDistrict(0, Map.of(UnitType.DRONE, 15)));
        t.run(10);
        t.send(0, new Command.SeizeDistrict(0, Map.of(UnitType.DRONE, 15)));
        t.run(Rules.RAID_TICKS - 10);
        assertEquals(0, t.world.districts.getFirst().owner());
        assertTrue(t.view(0).threats().isEmpty());
        t.run(2 * Rules.RAID_TICKS);
        assertTrue(t.player(0).unitsHome(UnitType.DRONE) >= 26);
    }

    @Test
    void anArmyTurnsBackWhenTheTargetBecomesAnAlly() {
        TestWorld t = ready().phase(0, TechPhase.NEURAL_NEXUS).phase(1, TechPhase.NEURAL_NEXUS);
        t.send(0, new Command.RaidPlayer(1, DRONES));
        t.send(1, new Command.FoundCell("Zero"));
        t.send(1, new Command.Invite(0));
        t.send(0, new Command.AnswerInvite(true));
        t.run(2 * Rules.RAID_TICKS);
        assertEquals(30, t.player(0).unitsHome(UnitType.DRONE));
        assertEquals(0, t.player(1).stats().raidsSuffered());
    }

    @Test
    void aBountyGoesToTheNextWinner() {
        TestWorld t = ready().stock(2, 500).stock(1, 0).stock(0, 0);
        assertFalse(t.send(2, new Command.PlaceBounty(2)).ok());
        assertTrue(t.send(2, new Command.PlaceBounty(1)).ok());
        int bounty = t.player(1).bounty();
        assertEquals(500 - bounty, t.player(2).amount(ResourceType.ENERGY));
        t.send(0, new Command.RaidPlayer(1, DRONES));
        t.run(Rules.RAID_TICKS);
        assertEquals(0, t.player(1).bounty());
        assertTrue(t.world.raids.getFirst().loot.get(ResourceType.ENERGY) >= bounty);
    }

    @Test
    void aSabotageOpensTheDefenceForAShortTime() {
        TestWorld t = ready().units(1, UnitType.SENTINEL, 10);
        int full = t.view(1).defence();
        t.player(1).weakUntil = t.world.tick() + Rules.SABOTAGE_TICKS;
        assertTrue(t.view(1).defence() < full * 0.7);
        t.run(Rules.SABOTAGE_TICKS);
        assertEquals(full, t.view(1).defence());
    }

    @Test
    void secretsOfTheSameRivalPayOneTime() {
        TestWorld t = new TestWorld(2).phase(0, TechPhase.POST_SINGULARITY).level(0, BuildingType.COMM_RELAY, 8).stock(1, 0);
        int before = t.player(0).amount(ResourceType.DATA);
        while (t.player(0).stats().spySuccesses < 1) spy(t);
        int first = t.player(0).amount(ResourceType.DATA) - before;
        while (t.player(0).stats().spySuccesses < 2) spy(t);
        assertTrue(first >= Rules.secrets(t.player(0), t.player(1)));
        assertTrue(t.player(0).amount(ResourceType.DATA) - before - first < Rules.secrets(t.player(0), t.player(1)));
    }

    private static void spy(TestWorld t) {
        t.send(0, new Command.Spy(1));
        t.run(Rules.SPY_TICKS);
    }
}
