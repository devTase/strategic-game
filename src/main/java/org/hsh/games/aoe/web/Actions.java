package org.hsh.games.aoe.web;

import org.hsh.games.aoe.engine.Booster;
import org.hsh.games.aoe.engine.BuildingType;
import org.hsh.games.aoe.engine.Cache;
import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.HeroType;
import org.hsh.games.aoe.engine.Megaproject;
import org.hsh.games.aoe.engine.Program;
import org.hsh.games.aoe.engine.Rarity;
import org.hsh.games.aoe.engine.ResourceType;
import org.hsh.games.aoe.engine.Shop;
import org.hsh.games.aoe.engine.SkillType;
import org.hsh.games.aoe.engine.UnitType;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Reads a command from the parts of an address, for example {@code build/TRADE_HUB} or {@code seize/4/RUNNER-3,DRONE-2}. */
final class Actions {
    private static final int MAX_COUNT = 1_000_000_000;

    private Actions() {
    }

    /** @throws IllegalArgumentException if the page asks for something that does not exist */
    static Command parse(List<String> parts) {
        try {
            return switch (parts.getFirst()) {
                case "build" -> new Command.Build(BuildingType.valueOf(parts.get(1)));
                case "train" -> new Command.Train(UnitType.valueOf(parts.get(1)), count(parts.get(2)));
                case "learn" -> new Command.Learn(SkillType.valueOf(parts.get(1)));
                case "gather" -> new Command.Gather(count(parts.get(1)), ResourceType.valueOf(parts.get(2)));
                case "recall" -> new Command.Recall(count(parts.get(1)));
                case "recruit" -> new Command.Recruit();
                case "seize" -> new Command.SeizeDistrict(count(parts.get(1)), army(parts.get(2)));
                case "raid" -> new Command.RaidPlayer(count(parts.get(1)), army(parts.get(2)));
                case "spy" -> new Command.Spy(count(parts.get(1)));
                case "sabotage" -> new Command.Sabotage(count(parts.get(1)));
                case "bounty" -> new Command.PlaceBounty(count(parts.get(1)));
                case "truce" -> new Command.OfferTruce(count(parts.get(1)));
                case "invite" -> new Command.Invite(count(parts.get(1)));
                case "found" -> new Command.FoundCell(parts.get(1));
                case "leave-cell" -> new Command.LeaveCell();
                case "give" -> new Command.Donate(ResourceType.valueOf(parts.get(1)), count(parts.get(2)));
                case "trade" -> new Command.Trade(ResourceType.valueOf(parts.get(1)), count(parts.get(2)), ResourceType.valueOf(parts.get(3)));
                case "contract" -> new Command.TakeContract(count(parts.get(1)));
                case "program" -> new Command.RunProgram(Program.valueOf(parts.get(1)));
                case "project" -> new Command.BuildProject(Megaproject.valueOf(parts.get(1)));
                case "say" -> new Command.Say(parts.get(1));
                case "fortify" -> new Command.Fortify(count(parts.get(1)));
                case "answer" -> answer(parts.get(1), parts.get(2).equals("yes"));
                default -> living(parts);
            };
        } catch (IndexOutOfBoundsException e) {
            throw new IllegalArgumentException("A part of the command is missing", e);
        }
    }

    /** Orders that exist only in the living city. */
    private static Command living(List<String> parts) {
        return switch (parts.getFirst()) {
            case "close-report" -> new Command.CloseReport();
            case "plan" -> new Command.Plan(BuildingType.valueOf(parts.get(1)));
            case "unplan" -> new Command.Unplan(count(parts.get(1)));
            case "auto-crew" -> new Command.AutoCrew(parts.get(1).equals("on"));
            case "hurry" -> new Command.Hurry(Command.Work.valueOf(parts.get(1)), count(parts.get(2)), parts.get(3).equals("diamonds") ? null : Booster.valueOf(parts.get(3)));
            case "draw" -> new Command.Draw(count(parts.get(1)));
            case "level" -> new Command.LevelHero(HeroType.valueOf(parts.get(1)), count(parts.get(2)));
            case "star" -> new Command.StarHero(HeroType.valueOf(parts.get(1)));
            case "city-hero" -> new Command.CityHero(HeroType.valueOf(parts.get(1)));
            case "equip" -> new Command.Equip(HeroType.valueOf(parts.get(1)), count(parts.get(2)));
            case "unequip" -> new Command.Unequip(count(parts.get(1)));
            case "auto-equip" -> new Command.AutoEquip();
            case "upgrade" -> new Command.UpgradeGear(count(parts.get(1)));
            case "scrap" -> new Command.ScrapGear(count(parts.get(1)));
            case "scrap-all" -> new Command.ScrapAll(Rarity.valueOf(parts.get(1)));
            case "squad" -> new Command.SetSquad(count(parts.get(1)), Arrays.stream(parts.get(2).split(",")).filter(h -> !h.equals("none")).map(HeroType::valueOf).toList());
            case "auto-squads" -> new Command.AutoSquads();
            case "march" -> new Command.March(count(parts.get(1)), Command.Goal.valueOf(parts.get(2)), count(parts.get(3)));
            case "expedition" -> new Command.Expedition(count(parts.get(1)), count(parts.get(2)));
            case "end-expedition" -> new Command.EndExpedition(count(parts.get(1)));
            case "fight" -> new Command.Fight(count(parts.get(1)));
            case "spoils" -> new Command.CollectSpoils();
            case "open" -> new Command.OpenCache(Cache.valueOf(parts.get(1)), count(parts.get(2)));
            case "use" -> new Command.UseBooster(Booster.valueOf(parts.get(1)));
            case "free-cache" -> new Command.ClaimFreeCache();
            case "gift" -> new Command.ClaimGift();
            case "quest" -> new Command.ClaimQuest(count(parts.get(1)));
            case "day" -> new Command.ClaimDay();
            case "story" -> new Command.ClaimStory();
            case "season" -> new Command.ClaimSeason();
            case "deal" -> new Command.BuyDeal(parts.get(1).equals("flash") ? -1 : count(parts.get(1)));
            case "buy" -> new Command.Buy(Shop.Item.valueOf(parts.get(1)));
            case "swap" -> new Command.OfferSwap(count(parts.get(1)), ResourceType.valueOf(parts.get(2)), count(parts.get(3)), ResourceType.valueOf(parts.get(4)), count(parts.get(5)));
            case "ascend" -> new Command.Ascend();
            default -> throw new IllegalArgumentException("Unknown command: " + parts.getFirst());
        };
    }

    private static Command answer(String question, boolean yes) {
        return switch (question) {
            case "dilemma" -> new Command.AnswerDilemma(yes);
            case "truce" -> new Command.AnswerTruce(yes);
            case "invite" -> new Command.AnswerInvite(yes);
            case "swap" -> new Command.AnswerSwap(yes);
            default -> throw new IllegalArgumentException("Unknown question: " + question);
        };
    }

    private static Map<UnitType, Integer> army(String text) {
        Map<UnitType, Integer> army = new EnumMap<>(UnitType.class);
        for (String part : text.split(",")) {
            String[] unit = part.split("-", 2);
            army.put(UnitType.valueOf(unit[0]), count(unit[1]));
        }
        return army;
    }

    private static int count(String text) {
        int count = Integer.parseInt(text);
        if (count < 0 || count > MAX_COUNT) throw new IllegalArgumentException("Not a possible number: " + text);
        return count;
    }
}
