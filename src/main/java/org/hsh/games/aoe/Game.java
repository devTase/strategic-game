package org.hsh.games.aoe;

import org.hsh.games.aoe.bots.BotRoster;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.console.App;
import org.hsh.games.aoe.console.GameTerminal;
import org.hsh.games.aoe.console.LiveTerminal;
import org.hsh.games.aoe.console.PlainTerminal;
import org.hsh.games.aoe.engine.Mode;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Iterator;
import java.util.function.LongSupplier;

/** Entry point. Without arguments it opens the game. */
public final class Game {
    private static final String USAGE = """
            Neon Rebellion
              (no arguments)     play
              --plain            text input and output, for scripts (automatic without a terminal)
              --seed N           fixed seed for new matches
              --simulate         bots play without a screen
                 --bots N        2 to 5 (4)
                 --level L       easy, normal or hard (normal)
                 --mode M        classic, warzone, gold_rush, chaos or hunted (classic)
                 --ticks N       last tick of a match (12000)
                 --matches N     number of matches (1)
            """;

    private Game() {
    }

    public static void main(String[] args) throws IOException {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        try {
            Options options = Options.parse(args);
            if (options.help) out.print(USAGE);
            else if (options.simulate) new Simulation(options.bots, options.level, options.ticks, options.mode, out).run(options.seed(), options.matches);
            else play(options, out);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.err.print(USAGE);
            System.exit(2);
        }
    }

    private static void play(Options options, PrintStream out) throws IOException {
        LongSupplier today = () -> LocalDate.now().toEpochDay();
        try (GameTerminal terminal = open(options, out)) {
            new App(terminal, Storage.standard(), today, options::seed).run();
        }
    }

    private static GameTerminal open(Options options, PrintStream out) throws IOException {
        boolean plain = options.plain || System.console() == null;
        return plain ? new PlainTerminal(new InputStreamReader(System.in, StandardCharsets.UTF_8), out) : new LiveTerminal();
    }

    private static final class Options {
        private boolean help;
        private boolean plain;
        private boolean simulate;
        private int bots = 4;
        private int ticks = 12_000;
        private int matches = 1;
        private Difficulty level = Difficulty.NORMAL;
        private Mode mode = Mode.CLASSIC;
        private Long seed;

        long seed() {
            return seed != null ? seed : System.nanoTime();
        }

        static Options parse(String[] args) {
            Options options = new Options();
            var words = Arrays.asList(args).iterator();
            while (words.hasNext()) {
                String word = words.next();
                switch (word) {
                    case "--help", "-h" -> options.help = true;
                    case "--plain" -> options.plain = true;
                    case "--simulate" -> options.simulate = true;
                    case "--bots" -> options.bots = (int) number(word, words, 2, BotRoster.MAX_BOTS);
                    case "--ticks" -> options.ticks = (int) number(word, words, 1, 1_000_000);
                    case "--matches" -> options.matches = (int) number(word, words, 1, 10_000);
                    case "--seed" -> options.seed = number(word, words, Long.MIN_VALUE, Long.MAX_VALUE);
                    case "--level" -> options.level = choice(word, Difficulty.class, words);
                    case "--mode" -> options.mode = choice(word, Mode.class, words);
                    default -> throw new IllegalArgumentException("Unknown option: " + word);
                }
            }
            return options;
        }

        private static long number(String option, Iterator<String> words, long min, long max) {
            try {
                long value = Long.parseLong(words.hasNext() ? words.next() : "");
                if (value >= min && value <= max) return value;
            } catch (NumberFormatException ignored) {
                // The message below covers this case too.
            }
            throw new IllegalArgumentException(option + " needs a number from " + min + " to " + max);
        }

        private static <E extends Enum<E>> E choice(String option, Class<E> type, Iterator<String> words) {
            String name = words.hasNext() ? words.next() : "";
            return Arrays.stream(type.getEnumConstants()).filter(e -> e.name().equalsIgnoreCase(name)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(option + " needs one of " + Arrays.toString(type.getEnumConstants()).toLowerCase()));
        }
    }
}
