package org.hsh.games.aoe;

import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.LogEntry;
import org.hsh.games.aoe.engine.Origin;
import org.hsh.games.aoe.engine.Pace;
import org.hsh.games.aoe.engine.PlayerView;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The living city and the clock of the computer. */
class LivingCityTest {
    private static final long HOUR = 3_600_000;

    @TempDir
    private Path folder;
    private long now = 1_800_000_000_000L;

    private LivingCity begin() {
        return LivingCity.begin("Tester", Origin.NOMAD, 7, new Storage(folder), () -> now);
    }

    private LivingCity reopen() {
        return new Storage(folder).loadCity(() -> now).orElseThrow();
    }

    private static void catchUp(LivingCity city) {
        for (int i = 0; i < 1000 && city.caughtUp() < 1; i++) city.run(1000);
        assertEquals(1, city.caughtUp());
    }

    @Test
    void oneTickIsSomeSecondsOfTheRealClock() {
        LivingCity city = begin();
        city.seen();
        city.run(1000);
        int start = city.view().tick();
        now += 60_000;
        city.seen();
        city.run(1000);
        assertEquals(start + 60 / Pace.TICK_SECONDS, city.view().tick());
    }

    @Test
    void theCityContinuesWhileTheGameIsClosed() {
        LivingCity city = begin();
        city.seen();
        city.run(1000);
        assertTrue(city.leave());
        int start = city.view().tick();
        now += 5 * HOUR;
        LivingCity later = reopen();
        later.seen();
        later.run(1);
        assertTrue(later.view().tick() > start);
        catchUp(later);
        later.run(1000);
        assertEquals(start + 5 * Pace.HOUR, later.view().tick());
        assertTrue(later.view().me().account().isHere());
        assertTrue(later.view().me().account().report().ticks() >= 5 * Pace.HOUR);
    }

    @Test
    void aLongAbsenceAndAWrongClockDoNoDamage() {
        LivingCity city = begin();
        city.leave();
        int start = city.view().tick();
        now += 60 * 24 * HOUR;
        LivingCity late = reopen();
        late.seen();
        catchUp(late);
        assertTrue(late.view().tick() - start <= 15 * Pace.DAY, "at most two weeks");
        late.leave();
        int tick = late.view().tick();
        now -= 10 * 24 * HOUR;
        LivingCity back = reopen();
        back.seen();
        back.run(1000);
        now += 60_000;
        back.seen();
        back.run(1000);
        assertTrue(back.view().tick() > tick);
    }

    @Test
    void aBrokenFileStaysInTheFolder() throws IOException {
        Files.writeString(folder.resolve("city.sav"), "nothing");
        Storage storage = new Storage(folder);
        assertTrue(storage.hasCity());
        assertTrue(storage.loadCity(() -> now).isEmpty());
        storage.keepBrokenCity();
        assertFalse(storage.hasCity());
        try (var files = Files.list(folder)) {
            assertTrue(files.anyMatch(f -> f.toString().endsWith(".broken")));
        }
    }

    /** The same seed and the same start give the same city, also with a save in the middle. */
    @Test
    void theCityIsDeterministic() {
        long start = now;
        List<String> first = play(false);
        now = start;
        assertEquals(first, play(true));
    }

    private List<String> play(boolean isSaved) {
        LivingCity city = begin();
        city.view().execute(new Command.Say("hi, trade?"));
        for (int i = 0; i < 12; i++) {
            now += HOUR;
            catchUp(city);
            if (isSaved && i == 5) {
                city.leave();
                city = reopen();
            }
        }
        PlayerView view = city.view();
        return view.news().stream().map(LogEntry::text).toList();
    }
}
