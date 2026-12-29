package org.hsh.games.aoe.engine;

/** Income, upkeep and the black market. */
final class Economy {
    private static final int HUNGER_LIMIT = 60;

    private Economy() {
    }

    static void advance(World world, Faction f) {
        double upkeep = Rules.upkeepPerTick(f);
        for (ResourceType type : ResourceType.values()) f.add(type, incomePerTick(world, f, type));
        double paid = f.take(ResourceType.ENERGY, upkeep);
        if (paid >= upkeep - 1e-9) {
            f.hungryTicks = 0;
            return;
        }
        if (f.hungryTicks == 0) world.tell(f.id(), LogEntry.Kind.BAD, "No energy left! Income and gathering run at half speed.");
        if (++f.hungryTicks % HUNGER_LIMIT == 0 && !f.isLiving()) Crew.desert(world, f);
    }

    /** Income from buildings and districts, without the upkeep. */
    static double incomePerTick(World world, Faction f, ResourceType type) {
        double income = 0;
        for (BuildingType building : BuildingType.values()) {
            if (f.offlineUntil(building) <= world.tick()) {
                income += Rules.buildingIncome(building, f.level(building), type);
            }
        }
        for (District district : world.districts) {
            if (district.owner == f.id() && district.resource() == type) income += district.perTick();
        }
        WorldEvent event = world.events.active();
        return income * Rules.incomeMultiplier(f, world.cellLevel(f))
                * (event == null ? 1 : event.incomeFactor(type))
                * f.overclock(world.tick())
                * (f.isHungry() ? 0.5 : 1);
    }

    /** Market value of all that a player earns in one tick. Gifts follow it, so they have the correct size in each phase. */
    static double valuePerTick(World world, Faction f) {
        double value = 0;
        for (ResourceType type : ResourceType.values()) {
            long crew = f.operatives().stream().filter(o -> o.standingOrder() == type).count();
            value += (incomePerTick(world, f, type) + crew * Crew.haulPerTick(f, type)) * type.baseValue;
        }
        return Math.max(30, value / f.overclock(world.tick()));
    }

    static Result trade(World world, Faction f, Command.Trade c) {
        if (f.level(BuildingType.TRADE_HUB) == 0) return Result.no("Build a Trade Hub first.");
        if (c.sell() == c.buy()) return Result.no("Choose two different resources.");
        if (c.amount() <= 0 || f.amount(c.sell()) < c.amount()) return Result.no("Not enough " + c.sell().label + ".");
        if (c.buy().unlockPhase > f.phase().level()) return Result.no(c.buy().label + " unlocks in phase " + c.buy().unlockPhase + ".");
        int received = world.market.quote(c.sell(), c.amount(), c.buy(), Rules.marketFee(f));
        if (received == 0) return Result.no("That amount is too small to trade.");
        if (f.amount(c.buy()) + received > Rules.storageCap(f)) return Result.no("Your storage has no room for " + received + " " + c.buy().label + ".");
        f.pay(Cost.of(c.sell(), c.amount()));
        f.add(c.buy(), received);
        world.market.record(c.sell(), c.amount(), c.buy(), received, Math.max(1, Rules.wealth(f)));
        f.stats().tradedValue += c.amount() * c.sell().baseValue;
        return Result.ok("Sold " + c.amount() + " " + c.sell().label + " for " + received + " " + c.buy().label + ".");
    }
}
