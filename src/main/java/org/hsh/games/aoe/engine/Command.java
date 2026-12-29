package org.hsh.games.aoe.engine;

import java.util.Map;

/** All that a player can do. The console and the bots send the same commands to {@link World#execute}. */
public sealed interface Command {
    /** Gives an operative a standing order. */
    record Gather(int operativeId, ResourceType resource) implements Command {}

    /** Cancels the gathering and the standing order of an operative. */
    record Recall(int operativeId) implements Command {}

    record Recruit() implements Command {}

    /** Builds level 1 or the next level. */
    record Build(BuildingType building) implements Command {}

    record Train(UnitType unit, int count) implements Command {}

    record Learn(SkillType skill) implements Command {}

    record RaidPlayer(int targetId, Map<UnitType, Integer> army) implements Command {}

    record SeizeDistrict(int districtId, Map<UnitType, Integer> army) implements Command {}

    /** Takes one of the offers. The index is its position in {@link ContractBoard#offers()}. */
    record TakeContract(int index) implements Command {}

    /** Pays energy to the next player who raids the target. */
    record PlaceBounty(int targetId) implements Command {}

    record Spy(int targetId) implements Command {}

    record Sabotage(int targetId) implements Command {}

    record Trade(ResourceType sell, int amount, ResourceType buy) implements Command {}

    record FoundCell(String name) implements Command {}

    record Invite(int targetId) implements Command {}

    record AnswerInvite(boolean accept) implements Command {}

    record LeaveCell() implements Command {}

    record Donate(ResourceType resource, int amount) implements Command {}

    /** Claims the daily crypto drop. The day comes from the caller, so the engine has no clock of its own. */
    record ClaimDrop(long epochDay) implements Command {}

    record RunProgram(Program program) implements Command {}

    /** Starts a building that exists one time in the city. */
    record BuildProject(Megaproject project) implements Command {}

    /** Answers the open {@link Dilemma}. */
    record AnswerDilemma(boolean accept) implements Command {}

    /** Offers a time without attacks between two players. */
    record OfferTruce(int targetId) implements Command {}

    record AnswerTruce(boolean accept) implements Command {}

    record Fortify(int districtId) implements Command {}

    record Say(String text) implements Command {}
}
