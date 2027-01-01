package org.hsh.games.aoe;

import org.hsh.games.aoe.bots.BotRoster;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.console.App;
import org.hsh.games.aoe.console.GameTerminal;
import org.hsh.games.aoe.console.LiveTerminal;
import org.hsh.games.aoe.console.PlainTerminal;
import org.hsh.games.aoe.engine.Mode;
import org.hsh.games.aoe.web.JsonGame;
import org.hsh.games.aoe.web.WebServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.BindException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/** Entry point. Without arguments it opens the game. */
public final class Game {
    private static final String USAGE = """
            (no arguments)       play the medieval game in the browser
              --admin            play the medieval game with resources that never end
              --test-shop        the shop gives gems without a payment, to test it
              --json             play the medieval game with lines of words and answers in JSON, for an AI agent. Needs NEON_HOME
              --console          play Neon Rebellion in this terminal
              --web              play Neon Rebellion in the browser
              --port N           port on this computer (7777)
              --no-open          do not open the browser
              --plain            Neon Rebellion with text input and output, for scripts (automatic without a terminal)
              --seed N           fixed seed for a new game
              --simulate         bots play Neon Rebellion without a screen
                 --bots N        2 to 5 (4)
                 --level L       easy, normal or hard (normal)
                 --mode M        classic, warzone, gold_rush, chaos, hunted or living (classic)
                 --ticks N       last tick of a match (12000). A day of the living city has 17280
                 --matches N     number of matches (1)
            """;

    private Game() {
    }

    public static void main(String[] args) throws IOException {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        try {
            start(args, System.getenv("NEON_HOME"), System.in, out);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.err.print(USAGE);
            System.exit(2);
        }
    }

    /** @param home the folder for the game of an agent, or null. The player has a normal folder too */
    static void start(String[] args, String home, InputStream in, PrintStream out) throws IOException {
        Options options = Options.parse(args);
        if (options.help) out.print(USAGE);
        else if (options.simulate) new Simulation(options.bots, options.level, options.ticks, options.mode, out).run(options.seed(), options.matches);
        else if (options.json) playAsAgent(options, home, in, out);
        else if (options.console || options.plain) play(options, out);
        else playInBrowser(options, out);
    }

    private static long today() {
        return LocalDate.now().toEpochDay();
    }

    private static void play(Options options, PrintStream out) throws IOException {
        try (GameTerminal terminal = open(options, out)) {
            new App(terminal, Storage.standard(), Game::today, options::seed).run();
        }
    }

    /** An agent must not change the game of the player, so it needs its own folder. */
    private static void playAsAgent(Options options, String home, InputStream in, PrintStream out) throws IOException {
        if (home == null || home.isBlank()) throw new IllegalArgumentException("--json needs NEON_HOME, the folder for the game of the agent.");
        BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        JsonGame game = new JsonGame(new Storage(Path.of(home)), options::seed, Game::today, options.admin);
        (options.testShop ? game.withTestShop() : game).run(lines, out);
    }

    private static void playInBrowser(Options options, PrintStream out) throws IOException {
        WebServer server;
        try {
            server = options.web ? new WebServer(options.port, Storage.standard(), Game::today, options::seed, System::currentTimeMillis)
                    : WebServer.realm(options.port, Storage.standard(), options::seed, options.admin, options.testShop);
        } catch (BindException e) {
            throw new IllegalArgumentException("Port " + options.port + " is in use. Choose a different one with --port.");
        }
        server.start();
        Runtime.getRuntime().addShutdownHook(new Thread(server::close));
        String address = "http://localhost:" + server.port();
        out.println("The game is at " + address + "  (Ctrl+C stops it)");
        if (options.open) openBrowser(address);
    }

    /** Uses the command of the system. If it fails, the player still has the address on the screen. */
    private static void openBrowser(String address) {
        String system = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        List<String> command = system.contains("mac") ? List.of("open", address)
                : system.contains("win") ? List.of("rundll32", "url.dll,FileProtocolHandler", address) : List.of("xdg-open", address);
        try {
            new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        } catch (IOException ignored) {
            // The address is on the screen.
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
        private boolean web;
        private boolean admin;
        private boolean testShop;
        private boolean json;
        private boolean console;
        private boolean open = true;
        private int port = WebServer.DEFAULT_PORT;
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
                    case "--admin" -> options.admin = true;
                    case "--test-shop" -> options.testShop = true;
                    case "--json" -> options.json = true;
                    case "--web" -> options.web = true;
                    case "--console" -> options.console = true;
                    case "--no-open" -> options.open = false;
                    case "--port" -> options.port = (int) number(word, words, 0, 65_535);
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
