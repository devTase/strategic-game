package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.Comparator;
import java.util.List;

/** Two weeks with a row of prizes for each player and a ranking at the end. */
public final class Season implements Serializable {
    private static final long serialVersionUID = 1;

    public static final int DAYS = 14;
    public static final int TIERS = 20;
    public static final int TIER_POINTS = 60;
    private static final List<String> NAMES = List.of("Acid Rain", "Paper Tigers", "Midnight Voltage", "Glass Winter", "Loud Ghosts", "Red Static");

    private int number = 1;
    private int endsAt = DAYS * Pace.DAY;

    public int number() {
        return number;
    }

    public int endsAt() {
        return endsAt;
    }

    public String name() {
        return NAMES.get((number - 1) % NAMES.size());
    }

    static List<Prize> prizes(int tier) {
        if (tier == TIERS) return List.of(Prize.cache(Cache.PRISM));
        if (tier % 10 == 0) return List.of(Prize.cache(Cache.GOLD), Prize.tickets(2));
        if (tier % 5 == 0) return List.of(Prize.cache(Cache.CHROME), Prize.tickets(1));
        return switch (tier % 4) {
            case 0 -> List.of(Prize.booster(Booster.SPEED_1H, 2));
            case 1 -> List.of(Prize.diamonds(30));
            case 2 -> List.of(Prize.cache(Cache.STREET, 3));
            default -> List.of(Prize.tickets(1));
        };
    }

    public static List<Prize> prizesOf(int tier) {
        return prizes(tier);
    }

    static int reached(Account a) {
        return Math.min(TIERS, a.points / TIER_POINTS);
    }

    /** Gives all prizes that the player reached. */
    static Result claim(World world, Faction f) {
        Account a = f.account;
        if (a.tiers >= reached(a)) return Result.no("Collect more season points first.");
        List<Prize> prizes = new java.util.ArrayList<>();
        while (a.tiers < reached(a)) prizes.addAll(prizes(++a.tiers));
        Living.give(world, f, "Season level " + a.tiers, prizes);
        return Result.ok("");
    }

    void advance(World world) {
        if (world.tick() < endsAt) return;
        List<Faction> order = world.factions.stream().sorted(Comparator.comparingInt((Faction f) -> f.account.points).reversed()).toList();
        world.say(LogEntry.Kind.EVENT, "Season " + number + ", " + name() + ", is over. " + order.getFirst().name() + " wins it.");
        for (int i = 0; i < order.size(); i++) {
            Faction f = order.get(i);
            Account a = f.account;
            // Prizes that the player did not take are not lost.
            while (a.tiers < reached(a)) for (Prize prize : prizes(++a.tiers)) Living.grant(world, f, prize);
            Cache cache = i == 0 ? Cache.PRISM : i < 3 ? Cache.GOLD : Cache.CHROME;
            Living.grant(world, f, Prize.cache(cache));
            world.tell(f.id(), LogEntry.Kind.GOOD, "You are number " + (i + 1) + " of season " + number + ": " + cache.label + ".");
            a.points = 0;
            a.tiers = 0;
        }
        number++;
        endsAt = world.tick() + DAYS * Pace.DAY;
    }
}
