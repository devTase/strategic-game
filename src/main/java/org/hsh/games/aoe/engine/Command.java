package org.hsh.games.aoe.engine;

import java.util.List;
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

    // --- The living city ---

    /** Orders that exist only in the living city, see {@link Mode#LIVING}. */
    sealed interface Living extends Command {
    }

    enum Work { BUILD, TRAINING, RESEARCH }

    enum Goal { DISTRICT, RIVAL, BOSS }

    /** The player comes or goes. The server and the bots send it, never the page. */
    record Presence(boolean here) implements Living {}

    record CloseReport() implements Living {}

    /** Adds the next level of a building to the plan. The city builds it when it has the resources and a free team. */
    record Plan(BuildingType building) implements Living {}

    record Unplan(int index) implements Living {}

    record AutoCrew(boolean on) implements Living {}

    /** Makes a work shorter. Without an item it takes diamonds and finishes the work. The operative is only for BUILD. */
    record Hurry(Work work, int operativeId, Booster with) implements Living {}

    record Draw(int count) implements Living {}

    record LevelHero(HeroType hero, int times) implements Living {}

    record StarHero(HeroType hero) implements Living {}

    record CityHero(HeroType hero) implements Living {}

    record Equip(HeroType hero, int gearId) implements Living {}

    record Unequip(int gearId) implements Living {}

    record AutoEquip() implements Living {}

    record UpgradeGear(int gearId) implements Living {}

    record ScrapGear(int gearId) implements Living {}

    record ScrapAll(Rarity upTo) implements Living {}

    record SetSquad(int squad, List<HeroType> heroes) implements Living {}

    record AutoSquads() implements Living {}

    /** Sends a squad with the best units. The id is a district or a rival. */
    record March(int squad, Goal goal, int id) implements Living {}

    record Expedition(int squad, int hours) implements Living {}

    record EndExpedition(int squad) implements Living {}

    record Fight(int squad) implements Living {}

    record CollectSpoils() implements Living {}

    record OpenCache(Cache cache, int count) implements Living {}

    record UseBooster(Booster booster) implements Living {}

    record ClaimFreeCache() implements Living {}

    record ClaimGift() implements Living {}

    record ClaimQuest(int index) implements Living {}

    record ClaimDay() implements Living {}

    record ClaimStory() implements Living {}

    record ClaimSeason() implements Living {}

    /** Buys an offer. The index -1 is the short one. */
    record BuyDeal(int index) implements Living {}

    record Buy(Shop.Item item) implements Living {}

    record OfferSwap(int targetId, ResourceType give, int giveAmount, ResourceType want, int wantAmount) implements Living {}

    record AnswerSwap(boolean accept) implements Living {}

    /** Begins the city again with one more star. */
    record Ascend() implements Living {}
}
