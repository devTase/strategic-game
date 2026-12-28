package org.hsh.games.aoe.console;

import org.hsh.games.aoe.Profile;
import org.hsh.games.aoe.Storage;

import java.io.IOException;
import java.util.function.LongSupplier;

/** The main loop: draw, read one key, move the clock. One thread does all of it. */
public final class App {
    private static final long FRAME_MILLIS = 50;
    private static final double MAX_GAP_SECONDS = 1;

    final Storage storage;
    final Profile profile;
    final LongSupplier today;
    final LongSupplier seeds;
    private final GameTerminal terminal;
    private Scene scene;

    /**
     * @param today day number for the daily drop
     * @param seeds seed for each new match
     */
    public App(GameTerminal terminal, Storage storage, LongSupplier today, LongSupplier seeds) {
        this.terminal = terminal;
        this.storage = storage;
        this.profile = Profile.from(storage.loadProfile());
        this.today = today;
        this.seeds = seeds;
        this.scene = new TitleScene(this);
    }

    public void run() {
        long before = System.nanoTime();
        while (scene != null) {
            draw();
            Key key = terminal.read(FRAME_MILLIS);
            long now = System.nanoTime();
            // After a laptop sleep the gap is hours. The match must not run all of it at once.
            if (terminal.isLive()) scene.onTime(Math.min(MAX_GAP_SECONDS, (now - before) / 1e9));
            before = now;
            if (key == null) continue;
            if (key.is(Key.Kind.INTERRUPT) || key.is(Key.Kind.END_OF_INPUT)) {
                scene.onExit();
                return;
            }
            scene.onKey(key);
        }
    }

    private void draw() {
        int width = terminal.width();
        int height = terminal.height();
        if (width < GameTerminal.MIN_WIDTH || height < GameTerminal.MIN_HEIGHT) {
            Canvas small = new Canvas(Math.max(1, width), Math.max(1, height));
            small.text(0, 0, "Make the window larger: " + GameTerminal.MIN_WIDTH + "x" + GameTerminal.MIN_HEIGHT, Tone.YELLOW);
            terminal.draw(small);
            return;
        }
        Canvas canvas = new Canvas(width, height);
        scene.draw(canvas);
        terminal.draw(canvas);
    }

    void show(Scene next) {
        scene = next;
    }

    void quit() {
        scene = null;
    }

    boolean isLive() {
        return terminal.isLive();
    }

    /** Returns null, or the reason why the profile is not saved. */
    String saveProfile() {
        try {
            storage.saveProfile(profile.toProperties());
            return null;
        } catch (IOException e) {
            return "Could not save the profile: " + e.getMessage();
        }
    }
}
