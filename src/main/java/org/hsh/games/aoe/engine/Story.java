package org.hsh.games.aoe.engine;

import java.util.List;
import java.util.function.ToIntFunction;

/** The long way of a player, one goal after the other. It shows what the game has, and it has no time limit. */
public enum Story {
    COMMAND("Build the Command Center", 1, f -> f.level(BuildingType.COMMAND_CENTER), Prize.cache(Cache.STREET, 2)),
    FIRST_CACHE("Open a cache from your bag", 1, f -> f.stats().cachesOpened, Prize.gold(300)),
    TRAIN_HERO("Raise heroes by 5 levels", 5, f -> f.stats().heroLevels, Prize.booster(Booster.SPEED_5M, 3)),
    OPERATIONS("Build the Operations Base", 1, f -> f.level(BuildingType.OP_BASE), Prize.tickets(2)),
    FIRST_DRAW("Have 3 heroes", 3, f -> f.account.heroes.size(), Prize.gear(Slot.WEAPON, Rarity.RARE)),
    DRESS("Give a hero a piece of equipment", 1, f -> (int) f.account.gear.stream().filter(g -> g.wornBy != null).count(), Prize.diamonds(50)),
    MISSIONS("Win 5 missions", 5, f -> f.account.stage, Prize.cache(Cache.CHROME)),
    CREW("Have 4 operatives", 4, f -> f.operatives.size(), Prize.booster(Booster.SPEED_5M, 5)),
    PHASE_2("Reach phase 2", 2, f -> f.phase.level(), Prize.tickets(3)),
    BARRACKS("Build a Training Facility", 1, f -> f.level(BuildingType.TRAINING_FACILITY), Prize.booster(Booster.SPEED_5M, 3)),
    TROOPS("Train 5 units", 5, f -> f.stats().trained, Prize.gold(800)),
    DISTRICT("Take a district with a squad", 1, f -> f.stats().districtsTaken, Prize.cache(Cache.CHROME)),
    EXPEDITION("Send a squad on an expedition", 1, f -> f.stats().expeditions, Prize.tickets(1)),
    PHASE_3("Reach phase 3 and open squad 2", 3, f -> f.phase.level(), Prize.tickets(3), Prize.cache(Cache.CHROME)),
    MISSIONS_15("Win 15 missions", 15, f -> f.account.stage, Prize.diamonds(150)),
    TRADE("Sell something on the market", 1, f -> f.stats().tradedValue, Prize.booster(Booster.SPEED_1H, 2)),
    TWO_DISTRICTS("Hold 2 districts", 2, f -> f.stats().districtsHeld, Prize.cache(Cache.CHROME)),
    SPY("Spy on a rival", 1, f -> f.stats().spySuccesses, Prize.gold(3000)),
    HEROES("Have 6 heroes", 6, f -> f.account.heroes.size(), Prize.tickets(5)),
    PHASE_4("Reach phase 4", 4, f -> f.phase.level(), Prize.cache(Cache.GOLD)),
    MISSIONS_30("Win 30 missions", 30, f -> f.account.stage, Prize.diamonds(200)),
    RAID("Win a raid against a rival", 1, f -> f.stats().raidsWon, Prize.cache(Cache.CHROME, 2)),
    PHASE_5("Reach phase 5 and open squad 3", 5, f -> f.phase.level(), Prize.tickets(5), Prize.cache(Cache.GOLD)),
    LANDMARK("Finish a megaproject", 1, f -> f.projects.size(), Prize.cache(Cache.GOLD)),
    MISSIONS_50("Win 50 missions", 50, f -> f.account.stage, Prize.diamonds(300)),
    PHASE_6("Reach phase 6", 6, f -> f.phase.level(), Prize.cache(Cache.GOLD), Prize.booster(Booster.SPEED_8H, 1)),
    TEN_HEROES("Have 10 heroes", 10, f -> f.account.heroes.size(), Prize.tickets(10)),
    PHASE_7("Reach phase 7 and open squad 4", 7, f -> f.phase.level(), Prize.cache(Cache.PRISM)),
    MISSIONS_75("Win 75 missions", 75, f -> f.account.stage, Prize.diamonds(500)),
    PHASE_8("Reach phase 8", 8, f -> f.phase.level(), Prize.cache(Cache.PRISM)),
    PHASE_9("Reach phase 9, Exo-Reality", 9, f -> f.phase.level(), Prize.cache(Cache.PRISM, 2)),
    ASCEND("Begin a new city with a star", 1, f -> f.account.stars, Prize.diamonds(1000)),
    MISSIONS_100("Win 100 missions", 100, f -> f.account.stage, Prize.cache(Cache.PRISM, 3));

    public final String goal;
    public final int amount;
    public final List<Prize> prizes;
    private final ToIntFunction<Faction> counter;

    Story(String goal, int amount, ToIntFunction<Faction> counter, Prize... prizes) {
        this.goal = goal;
        this.amount = amount;
        this.counter = counter;
        this.prizes = List.of(prizes);
    }

    public int progress(Faction f) {
        return Math.min(amount, counter.applyAsInt(f));
    }
}
