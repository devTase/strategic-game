package org.hsh.games.aoe.console;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Reader;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Input and output as plain text, for pipes, tests and AI agents. Each input line has words:
 * {@code wait 60} moves the clock, {@code up down left right enter esc tab back} are keys, and all
 * other words are typed letter by letter. The screen prints one time after each line.
 */
public final class PlainTerminal implements GameTerminal {
    private static final int WIDTH = 100;
    private static final int HEIGHT = 34;

    private final BufferedReader in;
    private final PrintStream out;
    private final Deque<Key> keys = new ArrayDeque<>();
    private Canvas screen;

    public PlainTerminal(Reader in, PrintStream out) {
        this.in = new BufferedReader(in);
        this.out = out;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    @Override
    public boolean isLive() {
        return false;
    }

    @Override
    public void draw(Canvas canvas) {
        screen = canvas;
    }

    @Override
    public Key read(long timeoutMillis) {
        while (keys.isEmpty()) {
            print();
            String line = readLine();
            if (line == null) return Key.of(Key.Kind.END_OF_INPUT);
            parse(line);
        }
        return keys.removeFirst();
    }

    private String readLine() {
        try {
            return in.readLine();
        } catch (IOException e) {
            return null;
        }
    }

    private void print() {
        if (screen == null) return;
        for (int y = 0; y < screen.height(); y++) out.println(screen.plainLine(y).stripTrailing());
        out.flush();
    }

    private void parse(String line) {
        String[] words = line.strip().split("\\s+");
        for (int i = 0; i < words.length; i++) {
            switch (words[i]) {
                case "" -> { }
                case "wait" -> keys.add(Key.waitFor(i + 1 < words.length && words[i + 1].matches("\\d{1,5}")
                        ? Integer.parseInt(words[++i]) : 1));
                case "up" -> keys.add(Key.of(Key.Kind.UP));
                case "down" -> keys.add(Key.of(Key.Kind.DOWN));
                case "left" -> keys.add(Key.of(Key.Kind.LEFT));
                case "right" -> keys.add(Key.of(Key.Kind.RIGHT));
                case "enter" -> keys.add(Key.of(Key.Kind.ENTER));
                case "esc" -> keys.add(Key.of(Key.Kind.ESCAPE));
                case "tab" -> keys.add(Key.of(Key.Kind.TAB));
                case "back" -> keys.add(Key.of(Key.Kind.BACKSPACE));
                default -> words[i].chars().forEach(c -> keys.add(Key.symbol((char) c)));
            }
        }
    }

    @Override
    public void close() {
        print();
    }
}
