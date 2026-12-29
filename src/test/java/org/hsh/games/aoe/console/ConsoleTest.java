package org.hsh.games.aoe.console;

import org.hsh.games.aoe.GameSession;
import org.hsh.games.aoe.MatchLength;
import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.engine.Mode;
import org.hsh.games.aoe.engine.Origin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class ConsoleTest {
    private static final String START = "enter down down down down down down enter\n";

    @TempDir
    Path home;

    private String play(String script) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PlainTerminal terminal = new PlainTerminal(new StringReader(script), new PrintStream(out, true, StandardCharsets.UTF_8));
        new App(terminal, new Storage(home), () -> 20_000, () -> 7).run();
        return out.toString(StandardCharsets.UTF_8);
    }

    /** The last screen of a script. */
    private String screen(String script) {
        List<String> lines = play(script).lines().toList();
        return String.join("\n", lines.subList(lines.size() - 34, lines.size()));
    }

    @Test
    void aPlayerReachesPhaseTwoWithTheKeyboard() {
        String home = screen(START + "3 enter down enter\nwait 13\n1\n");
        assertTrue(home.contains("Phase 2/9"), home);
        assertTrue(home.contains("GOALS FOR NEURAL NEXUS"), home);
    }

    @Test
    void anOrderWithoutResourcesExplainsWhatIsMissing() {
        assertTrue(screen(START + "3 enter down enter down enter down enter\n").contains("Missing 10 ENE"), "the fourth building is too expensive");
    }

    @Test
    void theDailyDropStaysClaimedInTheNextMatch() {
        play(START + "d\n");
        assertTrue(screen("enter down down down down down down enter d\n").contains("Come back tomorrow"));
    }

    @Test
    void savingAndContinuingKeepsTheClock() {
        play(START + "wait 77 q\n");
        assertTrue(Files.exists(home.resolve("match.sav")));
        assertTrue(screen("enter\n").contains("1:17/90:00"));
    }

    @Test
    void theEndShowsTheResultAndDeletesTheSave() {
        play(START + "s\n");
        String end = screen("enter\nwait 5400\n");
        assertTrue(end.contains("DEFEAT"), end);
        assertFalse(Files.exists(home.resolve("match.sav")));
    }

    @Test
    void aShortNameIsRefused() {
        assertTrue(screen("enter back back back back back back X down down down down down down enter\n").contains("3 characters"));
    }

    @Test
    void aContractFromTheJobsPageShowsOnTheFirstPage() {
        String home = screen(START + "wait 40 0 enter 1\n");
        assertTrue(home.lines().anyMatch(l -> l.contains("WORK")), home);
        assertTrue(home.contains("Gather ") || home.contains("Finish "), home);
    }

    @Test
    void theCellNameComesFromATextLine() {
        String cell = screen(START + "3 enter down enter\nwait 13 9 f\nZion enter\n");
        assertTrue(cell.contains("ZION"), cell);
    }

    /** All pages, from the start to the end of a match, in the smallest and in a large window. */
    @Test
    void eachCharacterOfEachPageIsOneColumnWide() {
        for (int[] size : new int[][]{{80, 24}, {100, 34}, {220, 60}}) {
            GameSession session = GameSession.withPlayer("Tester", Origin.NOMAD, 5, Difficulty.HARD, MatchLength.ENDLESS, Mode.CHAOS, 11);
            MatchScene match = new MatchScene(new App(new FakeTerminal(size[0], size[1], List.of()), new Storage(home), () -> 1, () -> 1), session);
            while (!session.world().isOver()) {
                for (int i = 0; i < 200; i++) session.tick();
                for (char tab : "0123456789o".toCharArray()) {
                    match.onKey(Key.symbol(tab));
                    Canvas canvas = new Canvas(size[0], size[1]);
                    match.draw(canvas);
                    checkWidth(canvas);
                }
            }
        }
    }

    private static void checkWidth(Canvas canvas) {
        for (int y = 0; y < canvas.height(); y++) {
            String line = canvas.plainLine(y);
            assertEquals(canvas.width(), line.length());
            line.chars().forEach(c -> assertTrue(c >= ' ' && c < 0x7F || c >= 0xA0 && c < 0x250 || "↑↓←→…►◄‖●○■□".indexOf(c) >= 0
                    || c >= 0x2500 && c < 0x25A0, "wide character: " + Character.toString(c) + " U+" + Integer.toHexString(c)));
        }
    }

    /** Random keys on all pages. A crash or an endless loop fails the test. */
    @Test
    void randomKeysNeverCrashTheGame() {
        for (int seed = 0; seed < 8; seed++) {
            Random random = new Random(seed);
            Deque<Key> keys = new ArrayDeque<>();
            List.of("enter", "down", "down", "down", "down", "down", "down", "enter").forEach(k -> keys.add(Key.of(Key.Kind.valueOf(k.toUpperCase()))));
            for (int i = 0; i < 3000; i++) keys.add(anyKey(random));
            FakeTerminal terminal = new FakeTerminal(80, 24, keys);
            int match = seed;
            new App(terminal, new Storage(home.resolve("monkey" + seed)), () -> 20_000, () -> match).run();
        }
    }

    private static Key anyKey(Random random) {
        Key.Kind[] arrows = {Key.Kind.UP, Key.Kind.DOWN, Key.Kind.LEFT, Key.Kind.RIGHT, Key.Kind.ENTER, Key.Kind.ENTER,
                Key.Kind.TAB, Key.Kind.ESCAPE, Key.Kind.BACKSPACE};
        return switch (random.nextInt(4)) {
            case 0 -> Key.of(arrows[random.nextInt(arrows.length)]);
            case 1 -> Key.waitFor(random.nextInt(20));
            // No 'q': it goes back to the title, and then the test plays in the menu only.
            case 2 -> Key.symbol("0123456789".charAt(random.nextInt(10)));
            default -> Key.symbol("xrfvbilyncdspw+-?é ot".charAt(random.nextInt(21)));
        };
    }

    private record FakeTerminal(int width, int height, Deque<Key> keys) implements GameTerminal {
        FakeTerminal(int width, int height, List<Key> keys) {
            this(width, height, new ArrayDeque<>(keys));
        }

        @Override
        public void draw(Canvas canvas) {
            for (int y = 0; y < canvas.height(); y++) canvas.ansiLine(y);
        }

        @Override
        public Key read(long timeoutMillis) {
            return keys.isEmpty() ? Key.of(Key.Kind.END_OF_INPUT) : keys.removeFirst();
        }

        @Override
        public boolean isLive() {
            return false;
        }

        @Override
        public void close() {
        }
    }
}
