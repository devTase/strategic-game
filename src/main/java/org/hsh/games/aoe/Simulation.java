package org.hsh.games.aoe;

import org.hsh.games.aoe.bots.Bot;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.Mode;
import org.hsh.games.aoe.engine.Rules;
import org.hsh.games.aoe.engine.World;

import java.io.PrintStream;
import java.util.Map;
import java.util.TreeMap;

/** Plays matches between bots without a screen. Use it to examine the balance after a rule change. */
public final class Simulation {
    private final int bots;
    private final Difficulty difficulty;
    private final int ticks;
    private final Mode mode;
    private final PrintStream out;

    public Simulation(int bots, Difficulty difficulty, int ticks, Mode mode, PrintStream out) {
        this.bots = bots;
        this.difficulty = difficulty;
        this.ticks = ticks;
        this.mode = mode;
        this.out = out;
    }

    public void run(long seed, int matches) {
        Map<String, Integer> winsByStyle = new TreeMap<>();
        Map<String, Integer> seatsByStyle = new TreeMap<>();
        Map<String, Integer> endings = new TreeMap<>();
        long totalTicks = 0;
        for (int i = 0; i < matches; i++) {
            GameSession session = GameSession.botsOnly(bots, difficulty, ticks, mode, seed + i);
            while (!session.world().isOver()) session.tick();
            World world = session.world();
            totalTicks += world.tick();
            endings.merge(world.victory().kind().name(), 1, Integer::sum);
            for (Bot bot : session.bots()) {
                seatsByStyle.merge(bot.personality().label, 1, Integer::sum);
                if (bot.factionId() == world.victory().winner()) winsByStyle.merge(bot.personality().label, 1, Integer::sum);
            }
            if (matches == 1) printStandings(session);
        }
        out.printf("%d match(es), %s bots, average length %d ticks (%d min at speed 1x)%n", matches, difficulty.label,
                totalTicks / matches, totalTicks / matches / Rules.TICKS_PER_MINUTE);
        out.println("Endings: " + endings);
        seatsByStyle.forEach((style, seats) -> out.printf("  %-10s won %2d of %2d%n", style, winsByStyle.getOrDefault(style, 0), seats));
    }

    private void printStandings(GameSession session) {
        World world = session.world();
        out.printf("%-13s %-10s %5s %6s %4s %5s %5s %5s %5s %5s%n", "PLAYER", "STYLE", "PHASE", "SCORE", "DIST", "CREW", "BUILT", "WON", "LOST", "SPIED");
        for (Faction f : world.ranking()) {
            Bot bot = session.bots().get(f.id());
            out.printf("%-13s %-10s %5d %6d %4d %5d %5d %5d %5d %5d%n", f.name(), bot.personality().label, f.phase().level(),
                    world.score(f), world.districtsOf(f.id()), f.operatives().size(), f.stats().built(),
                    f.stats().raidsWon(), f.stats().raidsLost(), f.stats().spySuccesses());
        }
        out.println(world.faction(world.victory().winner()).name() + " " + world.victory().kind().label + ".");
    }
}
