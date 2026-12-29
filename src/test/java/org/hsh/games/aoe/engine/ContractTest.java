package org.hsh.games.aoe.engine;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

class ContractTest {
    /** Takes a construction contract: it is always open in phase 1. */
    private static TestWorld withBuildContract() {
        TestWorld t = new TestWorld(2);
        for (int i = 0; i < 4000; i++) {
            t.run(1);
            var offers = t.player(0).contracts().offers();
            for (int k = 0; k < offers.size(); k++) {
                if (offers.get(k).kind() == Contract.Kind.BUILD) {
                    assertTrue(t.send(0, new Command.TakeContract(k)).ok());
                    return t;
                }
            }
        }
        return fail("no construction contract");
    }

    @Test
    void aFinishedContractPaysAndLeavesRoomForTheNext() {
        TestWorld t = withBuildContract();
        ContractBoard board = t.player(0).contracts();
        Contract contract = board.active();
        assertFalse(t.send(0, new Command.TakeContract(0)).ok(), "one contract at a time");
        assertEquals(0, board.progress(t.player(0)), "older constructions do not count");
        ResourceType pay = contract.reward().amounts().keySet().iterator().next();
        t.stock(0, 0);
        t.player(0).stats().built += contract.amount();
        t.run(1);
        assertNull(board.active());
        assertEquals(1, t.player(0).stats().contracts());
        assertTrue(t.player(0).amount(pay) >= contract.reward().get(pay));
    }

    @Test
    void aLateContractFailsWithoutAReward() {
        TestWorld t = withBuildContract().run(ContractBoard.TIME_LIMIT);
        assertNull(t.player(0).contracts().active());
        assertEquals(0, t.player(0).stats().contracts());
    }

    @ParameterizedTest
    @EnumSource(value = TechPhase.class, names = "EXO_REALITY", mode = EnumSource.Mode.EXCLUDE)
    void offersOnlyAskForWhatThePlayerCanDo(TechPhase phase) {
        TestWorld t = new TestWorld(2).phase(0, phase);
        for (int i = 0; i < 3000; i++) {
            t.run(1);
            for (Contract offer : t.player(0).contracts().offers()) {
                assertTrue(offer.kind() != Contract.Kind.TRAIN && offer.kind() != Contract.Kind.RAID && offer.kind() != Contract.Kind.SELL, "no army, no market");
                assertTrue(offer.kind() != Contract.Kind.GATHER || offer.resource().unlockPhase <= phase.level());
                offer.reward().amounts().forEach((type, amount) -> assertTrue(type.unlockPhase <= phase.level() && amount > 0 && type != offer.resource()));
            }
        }
    }
}
