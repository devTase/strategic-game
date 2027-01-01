package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.realm.Realm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/** The clock of the game on a fast and on a slow computer. */
class RealmClockTest {
    private static final double FRAME = .05;
    /** The clock of a slow computer always has much more to do than it can. */
    private static final double LATE = 1;
    private static final int ORDERS = 30;
    /** The tick that runs, and one more that can begin before the order waits. */
    private static final int MOST_TICKS_FOR_AN_ANSWER = 3;

    @TempDir
    private Path folder;
    private RealmGame game;

    @BeforeEach
    void start() {
        game = new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false);
        game.act(List.of("new", "2", "NORMAL", String.valueOf(Realm.SIZE)));
        game.state("");
    }

    @Test
    void aFastComputerRunsTheFullSpeed() {
        game.act(List.of("speed", "4"));
        long before = game.realm().ticks();
        for (int i = 0; i < 20; i++) game.onTime(FRAME);
        assertEquals(4 * Realm.TICKS_PER_SECOND, game.realm().ticks() - before);
    }

    @Test
    void aSlowComputerGoesSlowerAndHasNoBacklog() {
        game.act(List.of("speed", "4"));
        game.onTime(LATE);
        long before = game.realm().ticks();
        game.onTime(0);
        assertEquals(before, game.realm().ticks());
    }

    @Test
    void anOrderGetsItsAnswerInHalfASecondWhileASlowComputerRunsTheGameAt4x() throws InterruptedException {
        game.act(List.of("speed", "4"));
        whileTheClockIsLate(() -> {
            for (int i = 0; i < ORDERS; i++) {
                long before = game.realm().ticks();
                game.act(List.of("welcome"));
                long waited = game.realm().ticks() - before;
                assertTrue(waited <= MOST_TICKS_FOR_AN_ANSWER, "the order waited for " + waited + " ticks");
            }
        });
    }

    @Test
    void aPauseOnASlowComputerStopsTheGameClockAtOnce() throws InterruptedException {
        game.act(List.of("speed", "4"));
        whileTheClockIsLate(() -> {
            game.act(List.of("speed", "0"));
            long paused = game.realm().ticks();
            for (int i = 0; i < ORDERS; i++) game.state("1-1");
            assertEquals(paused, game.realm().ticks());
        });
    }

    private void whileTheClockIsLate(Runnable player) throws InterruptedException {
        AtomicBoolean isOver = new AtomicBoolean();
        Thread clock = Thread.ofPlatform().start(() -> {
            while (!isOver.get()) {
                game.state("1-1");
                game.onTime(LATE);
            }
        });
        try {
            player.run();
        } finally {
            isOver.set(true);
            clock.join();
        }
    }
}
