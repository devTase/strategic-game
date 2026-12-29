package org.hsh.games.aoe.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The rules of the living city that do not exist in a match. The heroes are in {@link Barracks}, the missions in {@link Campaign}. */
final class Living {
    static final int PLAN_SIZE = 6;
    private static final int QUESTS = 4;
    private static final int FREE_CACHE = 4 * Pace.HOUR;
    private static final int CREW_TICKS = 24;
    /** A shorter time is not "away". */
    private static final int AWAY = Pace.HOUR / 12;
    private static final int REPORT_LINES = 12;
    static final List<List<Prize>> GIFTS = List.of(
            List.of(Prize.diamonds(30)), List.of(Prize.booster(Booster.SPEED_1H, 2)), List.of(Prize.tickets(1)), List.of(Prize.diamonds(60)),
            List.of(Prize.cache(Cache.CHROME)), List.of(Prize.tickets(2)), List.of(Prize.cache(Cache.GOLD), Prize.diamonds(100)));

    private Living() {
    }

    // --- Time ---

    static void advance(World world, Faction f) {
        Account a = f.account;
        if (a.questDay != world.day()) newDay(world, f);
        Shop.advance(world, f);
        if (a.swap != null && world.tick() >= a.swap.until()) a.swap = null;
        followPlan(world, f);
        if (a.autoCrew && world.tick() % CREW_TICKS == 1) assignCrew(world, f);
    }

    private static void followPlan(World world, Faction f) {
        List<BuildingType> plan = f.account.plan;
        if (plan.isEmpty() || Crew.buildersBusy(f)) return;
        BuildingType next = plan.getFirst();
        if (f.isBuilding(next)) return;
        if (f.level(next) >= Rules.levelCap(f, next)) {
            plan.removeFirst();
            return;
        }
        if (Crew.build(f, new Command.Build(next)).ok()) plan.removeFirst();
    }

    /** The crew gathers what the next building needs, and then what the store has the least of. */
    private static void assignCrew(World world, Faction f) {
        Cost goal = goal(f);
        double cap = Rules.storageCap(f);
        Map<ResourceType, Double> need = new EnumMap<>(ResourceType.class);
        for (ResourceType type : ResourceType.values()) {
            if (type.unlockPhase > f.phase.level()) continue;
            double income = Economy.incomePerTick(world, f, type) - (type == ResourceType.ENERGY ? Rules.upkeepPerTick(f) : 0);
            double empty = Math.max(0, 1 - f.amount(type) / cap);
            double missing = Math.max(0, goal.get(type) * 1.1 - f.amount(type)) + (income < 0 && f.amount(type) < cap / 4 ? cap / 4 : 0);
            need.put(type, (missing + 0.02 * cap * empty / type.baseValue) / Crew.haulPerTick(f, type));
        }
        for (Operative operative : f.operatives) {
            ResourceType best = need.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey(), now = operative.standingOrder;
            // A new order loses the work in progress.
            if (now != null && need.containsKey(now) && need.get(now) >= 0.6 * need.get(best)) best = now;
            if (now != best) Crew.gather(f, new Command.Gather(operative.id(), best));
            need.compute(best, (type, trips) -> trips * 0.55);
        }
    }

    /** What the city saves for: the first building of the plan, or else the first one that the next phase needs. */
    private static Cost goal(Faction f) {
        for (BuildingType type : f.account.plan) if (!f.isBuilding(type)) return Rules.buildCost(f, type);
        for (var needed : f.phase.requirements().entrySet()) {
            if (f.level(needed.getKey()) < needed.getValue() && !f.isBuilding(needed.getKey())) return Rules.buildCost(f, needed.getKey());
        }
        return Cost.FREE;
    }

    // --- Commands ---

    static Result execute(World world, Faction f, Command.Living command) {
        if (!f.isLiving()) return Result.no("This exists only in the living city.");
        return switch (command) {
            case Command.Presence c -> presence(world, f, c.here());
            case Command.CloseReport ignored -> closeReport(f);
            case Command.Plan c -> plan(f, c.building());
            case Command.Unplan c -> unplan(f, c.index());
            case Command.AutoCrew c -> autoCrew(world, f, c.on());
            case Command.Hurry c -> hurry(world, f, c);
            case Command.Draw c -> Barracks.draw(world, f, c.count());
            case Command.LevelHero c -> Barracks.level(f, c.hero(), c.times());
            case Command.StarHero c -> Barracks.star(f, c.hero());
            case Command.CityHero c -> Barracks.cityHero(f, c.hero());
            case Command.Equip c -> Barracks.equip(f, c.hero(), c.gearId());
            case Command.Unequip c -> Barracks.unequip(f, c.gearId());
            case Command.AutoEquip ignored -> Barracks.autoEquip(f);
            case Command.UpgradeGear c -> Barracks.upgrade(f, c.gearId());
            case Command.ScrapGear c -> Barracks.scrap(f, c.gearId());
            case Command.ScrapAll c -> Barracks.scrapAll(f, c.upTo());
            case Command.SetSquad c -> Barracks.setSquad(f, c.squad(), c.heroes());
            case Command.AutoSquads ignored -> Barracks.autoSquads(f);
            case Command.March c -> War.march(world, f, c);
            case Command.Expedition c -> Barracks.sendExpedition(world, f, c.squad(), c.hours());
            case Command.EndExpedition c -> Barracks.endExpedition(world, f, c.squad());
            case Command.Fight c -> Campaign.fight(world, f, c.squad());
            case Command.CollectSpoils ignored -> Campaign.collect(world, f);
            case Command.OpenCache c -> open(world, f, c.cache(), c.count());
            case Command.UseBooster c -> use(world, f, c.booster());
            case Command.ClaimFreeCache ignored -> claimFreeCache(world, f);
            case Command.ClaimGift ignored -> claimGift(world, f);
            case Command.ClaimQuest c -> claimQuest(world, f, c.index());
            case Command.ClaimDay ignored -> claimDay(world, f);
            case Command.ClaimStory ignored -> claimStory(world, f);
            case Command.ClaimSeason ignored -> Season.claim(world, f);
            case Command.BuyDeal c -> Shop.buyDeal(world, f, c.index());
            case Command.Buy c -> Shop.buy(world, f, c.item());
            case Command.OfferSwap c -> offerSwap(world, f, c);
            case Command.AnswerSwap c -> answerSwap(world, f, c.accept());
            case Command.Ascend ignored -> ascend(world, f);
        };
    }

    // --- Presence ---

    private static Result presence(World world, Faction f, boolean here) {
        Account a = f.account;
        if (a.isHere() == here) return Result.ok("");
        a.setHere(here);
        if (!here) {
            a.leftAt = world.tick();
            a.earned.clear();
        } else if (world.tick() - a.leftAt >= AWAY) {
            Cost earned = Cost.FREE;
            for (var e : a.earned.entrySet()) if (e.getValue() >= 1) earned = earned.and(e.getKey(), e.getValue().intValue());
            List<LogEntry> news = world.newsFor(f.id()).stream().takeWhile(n -> n.tick() > a.leftAt)
                    .filter(n -> n.kind() != LogEntry.Kind.CHAT && (n.visibleTo() == f.id() || n.text().contains(f.name()))).limit(REPORT_LINES).toList();
            a.report = new Report(world.tick() - a.leftAt, earned, news);
        }
        return Result.ok("");
    }

    private static Result closeReport(Faction f) {
        f.account.report = null;
        return Result.ok("");
    }

    // --- City ---

    private static Result plan(Faction f, BuildingType type) {
        List<BuildingType> plan = f.account.plan;
        if (type.unlockPhase > f.phase.level()) return Result.no(type.label + " unlocks in phase " + type.unlockPhase + ".");
        if (plan.size() >= PLAN_SIZE) return Result.no("Your plan has room for " + PLAN_SIZE + " buildings.");
        long later = plan.stream().filter(p -> p == type).count() + (f.isBuilding(type) ? 1 : 0);
        if (f.level(type) + later >= Rules.levelCap(f, type)) return Result.no("Reach the next phase to upgrade it more.");
        plan.add(type);
        return Result.ok(type.label + " is in your plan.");
    }

    private static Result unplan(Faction f, int index) {
        if (index < 0 || index >= f.account.plan.size()) return Result.no("That is not in your plan.");
        return Result.ok(f.account.plan.remove(index).label + " is not in your plan any more.");
    }

    private static Result autoCrew(World world, Faction f, boolean on) {
        f.account.autoCrew = on;
        if (on) assignCrew(world, f);
        return Result.ok(on ? "The crew chooses its work." : "You give the orders now.");
    }

    private static Result hurry(World world, Faction f, Command.Hurry c) {
        Account a = f.account;
        Operative builder = f.operatives.stream().filter(o -> o.id() == c.operativeId() && o.job != null && (o.job.kind == Job.Kind.BUILD || o.job.kind == Job.Kind.PROJECT)).findFirst().orElse(null);
        int left = switch (c.work()) {
            case BUILD -> builder == null ? 0 : builder.job.remaining;
            case TRAINING -> f.training == null ? 0 : f.training.remaining;
            case RESEARCH -> f.research == null ? 0 : f.research.remaining;
        };
        if (left <= 0) return Result.no("This work is complete.");
        Booster with = c.with();
        if (with == null) {
            int price = Shop.hurryPrice(left);
            if (a.diamonds < price) return Result.no("You need " + price + " diamonds.");
            a.diamonds -= price;
            left = 0;
        } else {
            if (!with.isSpeedUp()) return Result.no("This item does not save time.");
            if (a.count(with) == 0) return Result.no("You have no " + with.label + ".");
            a.boosters.merge(with, -1, Integer::sum);
            left = Math.max(0, left - with.ticks);
        }
        switch (c.work()) {
            case BUILD -> {
                builder.job.remaining = left;
                if (left == 0) Crew.finish(world, f, builder);
            }
            case TRAINING -> {
                f.training.remaining = left;
                if (left == 0) Progress.finishTraining(world, f);
            }
            case RESEARCH -> {
                f.research.remaining = left;
                if (left == 0) Progress.finishResearch(world, f);
            }
        }
        // The player sees a new phase immediately, and not with the next tick.
        if (left == 0) {
            Progress.checkGoals(world, f);
            followPlan(world, f);
        }
        return Result.ok("");
    }

    /** Returns null if the player can begin again, otherwise the reason. */
    static String ascendProblem(Faction f) {
        if (!f.phase.isLast()) return "Reach phase 9 first.";
        return f.account.squads.stream().anyMatch(s -> s.marching) ? "Wait until your squads are home." : null;
    }

    private static Result ascend(World world, Faction f) {
        String problem = ascendProblem(f);
        if (problem != null) return Result.no(problem);
        world.districts.stream().filter(d -> d.owner == f.id()).forEach(d -> {
            d.owner = District.NEUTRAL;
            d.fort = 0;
        });
        world.projects.values().removeIf(owner -> owner == f.id());
        f.restart();
        f.account.stars++;
        f.account.plan.clear();
        f.shieldUntil = world.tick() + Pace.DAY;
        world.say(LogEntry.Kind.EVENT, f.name() + " leaves this reality and begins a new city with " + f.account.stars + (f.account.stars == 1 ? " star." : " stars."));
        give(world, f, "A new city", List.of(Prize.cache(Cache.PRISM), Prize.tickets(10), Prize.booster(Booster.SPEED_1H, 10)));
        return Result.ok("");
    }

    // --- Prizes ---

    static void reveal(Faction f, String title, List<Prize> prizes) {
        int number = f.account.reveal == null ? 1 : f.account.reveal.number() + 1;
        f.account.reveal = new Reveal(number, title, List.copyOf(prizes));
    }

    /** Gives the prizes and shows them. */
    static void give(World world, Faction f, String title, List<Prize> prizes) {
        prizes.forEach(p -> grant(world, f, p));
        reveal(f, title, prizes);
    }

    static void grant(World world, Faction f, Prize prize) {
        Account a = f.account;
        int amount = (int) prize.amount();
        switch (prize.kind()) {
            case GOODS -> f.gift(ResourceType.valueOf(prize.id()), amount);
            case GOLD -> a.gold += prize.amount();
            case DIAMONDS -> a.diamonds += amount;
            case TICKETS -> a.tickets += amount;
            case POINTS -> a.points += amount;
            case CACHE -> a.caches.merge(Cache.valueOf(prize.id()), amount, Integer::sum);
            case BOOSTER -> a.boosters.merge(Booster.valueOf(prize.id()), amount, Integer::sum);
            case GEAR -> a.gear.add(new Gear(a.nextGear++, prize.slot(), prize.rarity()));
            case HERO -> throw new IllegalArgumentException("A hero comes only from a draw");
        }
    }

    /** Two or three kinds of goods. The amount follows the income of the player. The first phases take only minutes, so they get less. */
    static List<Prize> goods(World world, Faction f, double hours) {
        List<ResourceType> known = new ArrayList<>(List.of(ResourceType.values()).stream().filter(r -> r.unlockPhase <= f.phase.level()).toList());
        Collections.shuffle(known, world.random);
        double early = Math.min(1, 0.1 * Math.pow(2, f.phase.level() - 1));
        double value = hours * early * Pace.HOUR * Economy.valuePerTick(world, f);
        List<ResourceType> chosen = known.subList(0, Math.min(3, known.size()));
        return chosen.stream().sorted().map(r -> Prize.goods(r, Math.max(1, Math.round(value / chosen.size() / r.baseValue)))).toList();
    }

    static Prize anyGear(World world, Rarity atLeast) {
        double luck = world.random.nextDouble();
        Rarity rarity = luck < 0.015 ? Rarity.LEGENDARY : luck < 0.10 ? Rarity.EPIC : luck < 0.40 ? Rarity.RARE : Rarity.COMMON;
        return Prize.gear(Slot.values()[world.random.nextInt(Slot.values().length)], rarity.compareTo(atLeast) < 0 ? atLeast : rarity);
    }

    private static Result open(World world, Faction f, Cache cache, int count) {
        if (count < 1 || f.account.count(cache) < count) return Result.no("You have no " + cache.label + ".");
        f.account.caches.merge(cache, -count, Integer::sum);
        f.stats().cachesOpened += count;
        List<Prize> prizes = new ArrayList<>(goods(world, f, cache.hours * count));
        prizes.add(Prize.gold(Math.max(20, Math.round(count * cache.hours * 1.5 * Campaign.goldPerHour(world, f)))));
        prizes.add(Prize.diamonds(count * cache.diamonds));
        int tickets = 0;
        for (int i = 0; i < count; i++) {
            tickets += times(world, cache.tickets);
            Rarity atLeast = cache == Cache.PRISM ? Rarity.EPIC : cache == Cache.GOLD ? Rarity.RARE : Rarity.COMMON;
            for (int n = times(world, cache.gear); n > 0; n--) prizes.add(anyGear(world, atLeast));
        }
        if (tickets > 0) prizes.add(Prize.tickets(tickets));
        give(world, f, count == 1 ? cache.label : count + "× " + cache.label, prizes);
        return Result.ok("");
    }

    private static int times(World world, double average) {
        return (int) average + (world.random.nextDouble() < average - (int) average ? 1 : 0);
    }

    private static Result use(World world, Faction f, Booster booster) {
        if (f.account.count(booster) == 0) return Result.no("You have no " + booster.label + ".");
        switch (booster) {
            case RUSH -> f.overclockUntil = Math.max(world.tick(), f.overclockUntil) + booster.ticks;
            case SHIELD -> f.shieldUntil = Math.max(world.tick(), f.shieldUntil) + booster.ticks;
            default -> {
                return Result.no("Use this next to a construction, a training or a skill.");
            }
        }
        f.account.boosters.merge(booster, -1, Integer::sum);
        return Result.ok(booster.label + " runs.");
    }

    // --- Goals ---

    private static void newDay(World world, Faction f) {
        Account a = f.account;
        a.questDay = world.day();
        a.dayComplete = false;
        a.quests.clear();
        List<Quest.Kind> kinds = new ArrayList<>(List.of(Quest.Kind.GATHER, Quest.Kind.BUILD, Quest.Kind.HERO_LEVEL, Quest.Kind.OPEN, Quest.Kind.EXPEDITION));
        if (f.level(BuildingType.TRAINING_FACILITY) > 0) kinds.addAll(List.of(Quest.Kind.TRAIN, Quest.Kind.MARCH));
        kinds.add(Quest.Kind.STAGE);
        Collections.shuffle(kinds, world.random);
        for (Quest.Kind kind : kinds.subList(0, QUESTS)) a.quests.add(quest(world, f, kind));
    }

    private static Quest quest(World world, Faction f, Quest.Kind kind) {
        int phase = f.phase.level();
        ResourceType resource = null;
        if (kind == Quest.Kind.GATHER) {
            List<ResourceType> known = List.of(ResourceType.values()).stream().filter(r -> r.unlockPhase <= phase).toList();
            resource = known.get(world.random.nextInt(known.size()));
        }
        int amount = switch (kind) {
            case GATHER -> (int) Math.max(20, Math.ceil(Crew.haulPerTick(f, resource) * Pace.HOUR / 10) * 10);
            case BUILD -> phase < 5 ? 3 : 2;
            case TRAIN -> 4 + 2 * phase;
            case STAGE, MARCH -> 1;
            case HERO_LEVEL -> 3;
            case OPEN -> 3;
            case EXPEDITION -> 2;
        };
        Prize extra = switch (kind) {
            case GATHER, TRAIN -> Prize.booster(Booster.SPEED_1H, 1);
            case BUILD -> Prize.booster(Booster.SPEED_1H, 2);
            case MARCH, STAGE -> Prize.cache(Cache.STREET, 2);
            default -> Prize.gold(Math.round(2 * Campaign.goldPerHour(world, f)));
        };
        return new Quest(kind, resource, amount, Quest.counter(kind, resource, f), List.of(Prize.points(20), Prize.diamonds(10), extra), false);
    }

    private static Result claimQuest(World world, Faction f, int index) {
        List<Quest> quests = f.account.quests;
        if (index < 0 || index >= quests.size()) return Result.no("Choose a goal.");
        Quest quest = quests.get(index);
        if (quest.claimed()) return Result.no("You have this prize already.");
        if (quest.progress(f) < quest.amount()) return Result.no("This goal is not complete.");
        quests.set(index, quest.asClaimed());
        give(world, f, quest.goal(), quest.prizes());
        return Result.ok("");
    }

    static final List<Prize> DAY_PRIZES = List.of(Prize.points(40), Prize.cache(Cache.CHROME), Prize.diamonds(30));

    private static Result claimDay(World world, Faction f) {
        Account a = f.account;
        if (a.dayComplete || a.quests.isEmpty() || !a.quests.stream().allMatch(Quest::claimed)) return Result.no("Complete all goals of the day first.");
        a.dayComplete = true;
        give(world, f, "Day complete", DAY_PRIZES);
        return Result.ok("");
    }

    private static Result claimStory(World world, Faction f) {
        Story story = f.account.story();
        if (story == null) return Result.no("The story is complete.");
        if (story.progress(f) < story.amount) return Result.no("This goal is not complete.");
        f.account.story++;
        List<Prize> prizes = new ArrayList<>(story.prizes);
        prizes.add(Prize.points(10));
        give(world, f, story.goal, prizes);
        return Result.ok("");
    }

    private static Result claimFreeCache(World world, Faction f) {
        if (world.tick() < f.account.nextFreeCache) return Result.no("The next free cache is not here yet.");
        f.account.nextFreeCache = world.tick() + FREE_CACHE;
        f.account.caches.merge(Cache.STREET, 1, Integer::sum);
        return open(world, f, Cache.STREET, 1);
    }

    /** The row of gifts waits for a player who misses a day. */
    private static Result claimGift(World world, Faction f) {
        Account a = f.account;
        if (a.lastGiftDay >= world.day()) return Result.no("Come back tomorrow for the next gift.");
        a.lastGiftDay = world.day();
        List<Prize> gift = GIFTS.get(a.gifts++ % GIFTS.size());
        give(world, f, "Gift for day " + a.gifts, gift);
        return Result.ok("");
    }

    // --- Trade between players ---

    private static Result offerSwap(World world, Faction f, Command.OfferSwap c) {
        if (!War.isRival(world, f, c.targetId())) return Result.no("Choose another player.");
        Faction target = world.faction(c.targetId());
        if (target.account.swap != null) return Result.no(target.name() + " has another offer.");
        if (c.give() == c.want() || c.giveAmount() <= 0 || c.wantAmount() <= 0) return Result.no("Choose two different resources.");
        if (Math.max(c.give().unlockPhase, c.want().unlockPhase) > Math.min(f.phase.level(), target.phase.level())) return Result.no("One of you does not know that resource.");
        if (f.amount(c.give()) < c.giveAmount()) return Result.no("Not enough " + c.give().label + ".");
        target.account.swap = new Swap(f.id(), c.give(), c.giveAmount(), c.want(), c.wantAmount(), world.tick() + f.pace().offer);
        return Result.ok("Offer sent to " + target.name() + ".");
    }

    private static Result answerSwap(World world, Faction f, boolean accept) {
        Swap swap = f.account.swap;
        if (swap == null) return Result.no("There is no offer.");
        Faction from = world.faction(swap.from());
        if (accept && f.amount(swap.want()) < swap.wantAmount()) return Result.no("Not enough " + swap.want().label + ".");
        f.account.swap = null;
        if (!accept) return Result.ok("You refuse.");
        if (from.amount(swap.give()) < swap.giveAmount()) return Result.no(from.name() + " does not have the goods any more.");
        f.take(swap.want(), swap.wantAmount());
        from.take(swap.give(), swap.giveAmount());
        f.gift(swap.give(), swap.giveAmount());
        from.gift(swap.want(), swap.wantAmount());
        world.tell(from.id(), LogEntry.Kind.GOOD, f.name() + " accepts your trade.");
        return Result.ok("Trade with " + from.name() + " done.");
    }
}
