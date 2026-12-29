package org.hsh.games.aoe.engine;

import java.util.ArrayList;
import java.util.List;

/** Missions against the corporations, one after the other without end. Only the power of the heroes counts. They also bring gold all the time. */
public final class Campaign {
    public static final int STAGES = 10;
    /** The spoils wait for this number of hours. After that they do not grow. */
    public static final int SPOIL_HOURS = 12;
    private static final List<String> CHAPTERS = List.of("The Flooded Blocks", "Rust Market Nights", "The Wire Riots", "Chrome Heights", "Under the Hive",
            "The Dock That Never Sleeps", "Glass Spire", "NovaCorp Tower", "The White Room", "Skyline Zero");

    private Campaign() {
    }

    /** Power that a squad needs for a mission. The last one of each chapter is a boss. */
    public static double need(int stage) {
        return 13 * Math.pow(1.05, stage) * (stage % STAGES == 0 ? 1.1 : 1);
    }

    public static String chapter(int stage) {
        int chapter = (stage - 1) / STAGES;
        return CHAPTERS.get(chapter % CHAPTERS.size());
    }

    static double goldPerHour(World world, Faction f) {
        return 120 * Math.pow(1.04, f.account.stage) * (1 + f.perk(Perk.GOLD) + 0.05 * world.districtsOf(f.id()));
    }

    static double spoilHours(World world, Faction f) {
        return Math.min(SPOIL_HOURS, (world.tick() - f.account.spoilsSince) / (double) Pace.HOUR);
    }

    /** The squad continues until a mission is too hard for it. */
    static Result fight(World world, Faction f, int index) {
        String problem = Barracks.problem(f, index);
        if (problem != null) return Result.no(problem);
        Account a = f.account;
        int power = a.powerOf(a.squads.get(index).heroes), before = a.stage;
        if (power < need(a.stage + 1)) return Result.no("This mission needs a power of " + (int) Math.ceil(need(a.stage + 1)) + ". Train your heroes or find better equipment.");
        long gold = 0;
        int diamonds = 0;
        List<Prize> extra = new ArrayList<>();
        while (power >= need(a.stage + 1)) {
            a.stage++;
            f.stats().stagesWon++;
            gold += Math.round(60 * Math.pow(1.045, a.stage));
            boolean boss = a.stage % STAGES == 0;
            diamonds += boss ? 40 : 3;
            if (a.stage % 5 == 0) extra.add(Prize.tickets(1));
            if (a.stage % 3 == 0) extra.add(Living.anyGear(world, boss ? Rarity.RARE : Rarity.COMMON));
            if (boss) {
                extra.add(Prize.cache(Cache.CHROME));
                world.say(LogEntry.Kind.EVENT, f.name() + " completes " + chapter(a.stage) + ".");
            }
        }
        List<Prize> prizes = new ArrayList<>(List.of(Prize.gold(gold), Prize.diamonds(diamonds)));
        prizes.addAll(extra);
        int won = a.stage - before;
        Living.give(world, f, won == 1 ? "Mission won" : won + " missions won", prizes);
        return Result.ok("");
    }

    static Result collect(World world, Faction f) {
        double hours = spoilHours(world, f);
        if (hours < 0.02) return Result.no("There is nothing to collect yet.");
        List<Prize> prizes = new ArrayList<>(List.of(Prize.gold(Math.max(1, Math.round(hours * goldPerHour(world, f))))));
        for (double rolls = hours / 3; rolls > 0; rolls--) if (world.random.nextDouble() < 0.7 * Math.min(1, rolls)) prizes.add(Living.anyGear(world, Rarity.COMMON));
        f.account.spoilsSince = world.tick();
        Living.give(world, f, "Spoils of " + chapter(Math.max(1, f.account.stage)), prizes);
        return Result.ok("");
    }
}
