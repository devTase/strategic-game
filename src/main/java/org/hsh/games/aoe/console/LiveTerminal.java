package org.hsh.games.aoe.console;

import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.NonBlockingReader;

import java.io.IOException;
import java.io.UncheckedIOException;

/** A real terminal: single keys without Enter, and the screen redraws in place. */
public final class LiveTerminal implements GameTerminal {
    private static final int ESC = 27;
    private static final long SEQUENCE_MILLIS = 30;
    private static final String OPEN = "\u001B[?1049h\u001B[?25l\u001B[2J";
    private static final String CLOSE = "\u001B[0m\u001B[?25h\u001B[?1049l";

    private final Terminal terminal;
    private final Attributes before;
    private final NonBlockingReader reader;
    private final Thread restoreOnExit = new Thread(this::restore);
    private volatile boolean interrupted;
    private boolean closed;
    private String lastFrame = "";

    public LiveTerminal() throws IOException {
        terminal = TerminalBuilder.builder().system(true).dumb(false).build();
        before = terminal.enterRawMode();
        reader = terminal.reader();
        terminal.handle(Terminal.Signal.INT, signal -> interrupted = true);
        Runtime.getRuntime().addShutdownHook(restoreOnExit);
        write(OPEN);
    }

    @Override
    public int width() {
        return terminal.getWidth();
    }

    @Override
    public int height() {
        return terminal.getHeight();
    }

    @Override
    public boolean isLive() {
        return true;
    }

    @Override
    public void draw(Canvas canvas) {
        StringBuilder frame = new StringBuilder("\u001B[H");
        for (int y = 0; y < canvas.height(); y++) {
            frame.append(canvas.ansiLine(y)).append("\u001B[K");
            if (y < canvas.height() - 1) frame.append("\r\n");
        }
        frame.append("\u001B[J");
        String text = frame.toString();
        if (text.equals(lastFrame)) return;
        lastFrame = text;
        write(text);
    }

    @Override
    public Key read(long timeoutMillis) {
        try {
            int c = reader.read(timeoutMillis);
            if (interrupted) return Key.of(Key.Kind.INTERRUPT);
            if (c == NonBlockingReader.READ_EXPIRED) return null;
            if (c == NonBlockingReader.EOF) return Key.of(Key.Kind.END_OF_INPUT);
            return c == ESC ? readSequence() : decode(c);
        } catch (IOException e) {
            return Key.of(Key.Kind.END_OF_INPUT);
        }
    }

    private static Key decode(int c) {
        return switch (c) {
            case '\r', '\n' -> Key.of(Key.Kind.ENTER);
            case '\t' -> Key.of(Key.Kind.TAB);
            case 8, 127 -> Key.of(Key.Kind.BACKSPACE);
            case 3 -> Key.of(Key.Kind.INTERRUPT);
            default -> c < ' ' ? null : Key.symbol((char) c);
        };
    }

    /** Arrow keys arrive as ESC [ A or ESC O A. A lonely ESC is the Escape key. */
    private Key readSequence() throws IOException {
        int second = reader.read(SEQUENCE_MILLIS);
        if (second != '[' && second != 'O') return Key.of(Key.Kind.ESCAPE);
        int last = reader.read(SEQUENCE_MILLIS);
        while (last >= '0' && last <= '?') last = reader.read(SEQUENCE_MILLIS);
        return switch (last) {
            case 'A' -> Key.of(Key.Kind.UP);
            case 'B' -> Key.of(Key.Kind.DOWN);
            case 'C' -> Key.of(Key.Kind.RIGHT);
            case 'D' -> Key.of(Key.Kind.LEFT);
            default -> null;
        };
    }

    private void write(String text) {
        terminal.writer().write(text);
        terminal.writer().flush();
    }

    private synchronized void restore() {
        if (closed) return;
        closed = true;
        write(CLOSE);
        terminal.setAttributes(before);
    }

    @Override
    public void close() {
        restore();
        Runtime.getRuntime().removeShutdownHook(restoreOnExit);
        try {
            terminal.close();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
