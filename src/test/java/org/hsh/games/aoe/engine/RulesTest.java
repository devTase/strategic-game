package org.hsh.games.aoe.engine;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

/** These tests find dead ends: a price or a goal that no player can ever reach. */
class RulesTest {
    @ParameterizedTest
    @EnumSource(BuildingType.class)
    void aBuildingOnlyCostsResourcesOfItsPhase(BuildingType type) {
        assertFalse(type.baseCost.amounts().isEmpty());
        type.baseCost.amounts().keySet().forEach(resource ->
                assertTrue(resource.unlockPhase <= type.unlockPhase, type + " needs " + resource + " too early"));
    }

    @ParameterizedTest
    @EnumSource(UnitType.class)
    void aUnitOnlyCostsResourcesOfItsPhase(UnitType unit) {
        // The facility can be one level ahead of the phase, so a level N facility exists from phase N-1.
        int phase = Math.max(unit.facility.unlockPhase, unit.facilityLevel - 1);
        unit.cost.amounts().keySet().forEach(resource ->
                assertTrue(resource.unlockPhase <= phase + 1, unit + " needs " + resource + " too early"));
    }

    @ParameterizedTest
    @EnumSource(value = TechPhase.class, names = "EXO_REALITY", mode = EnumSource.Mode.EXCLUDE)
    void thePlayerCanStoreThePriceOfEachPhaseGoal(TechPhase phase) {
        TestWorld t = new TestWorld(2).phase(0, phase);
        Faction f = t.player(0);
        phase.requirements().forEach((type, level) -> {
            assertTrue(type.unlockPhase <= phase.level(), type + " is a goal before it unlocks");
            assertTrue(level <= Rules.levelCap(f, type), type + " cannot reach level " + level);
            t.level(0, type, level - 1);
        });
        phase.requirements().keySet().forEach(type -> Rules.buildCost(f, type).amounts().forEach((resource, amount) ->
                assertTrue(amount <= Rules.storageCap(f), type + " costs " + amount + " " + resource + ", storage is " + Rules.storageCap(f))));
    }

    @Test
    void anUpgradeOfOnePlayerDoesNotChangeThePriceOfAnother() {
        TestWorld t = new TestWorld(2);
        Cost before = Rules.buildCost(t.player(1), BuildingType.COMMAND_CENTER);
        t.level(0, BuildingType.COMMAND_CENTER, 5);
        assertEquals(before.amounts(), Rules.buildCost(t.player(1), BuildingType.COMMAND_CENTER).amounts());
        assertTrue(Rules.buildCost(t.player(0), BuildingType.COMMAND_CENTER).value() > before.value());
    }

    @Test
    void costsAreImmutable() {
        Cost cost = Cost.of(ResourceType.DATA, 10);
        cost.and(ResourceType.DATA, 5);
        cost.times(3);
        assertEquals(10, cost.get(ResourceType.DATA));
        assertThrows(UnsupportedOperationException.class, () -> cost.amounts().put(ResourceType.DATA, 1));
    }
}
