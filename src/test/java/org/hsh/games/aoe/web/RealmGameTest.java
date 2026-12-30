package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The time without the player. */
class RealmGameTest {
    @TempDir
    private Path folder;
    private long now = 1_700_000_000_000L;

    private RealmGame start() {
        return new RealmGame(new Storage(folder), () -> 7, () -> now, false);
    }

    @Test
    void theNameStaysInANewGameAndInTheSave() {
        RealmGame game = start();
        assertTrue(game.act(List.of("introduce", "Rose \u00c9", "unit:MONK")).contains("true"));
        game.act(List.of("new", "0", "EASY", "240"));
        assertTrue(game.state("").contains("\"name\":\"Rose \u00c9\""));
        game.close();
        assertTrue(start().state("").contains("\"face\":\"unit:MONK\""));
    }

    @Test
    void theGemsOfAnAdminNeverEnd() {
        assertTrue(start().state("").contains("\"gems\":0,"));
        RealmGame game = new RealmGame(new Storage(folder), () -> 7, () -> now, true);
        assertTrue(game.state("").contains("\"gems\":9999,"));
        assertTrue(game.act(List.of("renew")).contains("true"));
        assertTrue(game.state("").contains("\"gems\":9999,"));
    }

    @Test
    void theTownTellsWhatItDidWhileTheGameWasClosed() {
        RealmGame game = start();
        assertFalse(game.state("").contains("\"away\""), "a new town was never alone");
        game.close();
        now += 7_200_000;
        game = start();
        assertTrue(game.state("").contains("\"seconds\":7200"));
        assertTrue(game.state("").contains("\"seconds\":7200"), "it stays until the player has read it");
        game.act(List.of("welcome"));
        assertFalse(game.state("").contains("\"away\""));
    }

    @Test
    void theNextDayBringsAGift() {
        RealmGame game = start();
        assertTrue(game.state("").contains("\"isGiftReady\":true"));
        assertTrue(game.act(List.of("gift")).contains("true"));
        assertTrue(game.state("").contains("\"isGiftReady\":false"));
        assertTrue(game.act(List.of("gift")).contains("false"));
        now += 86_400_000;
        assertTrue(game.state("").contains("\"isGiftReady\":true"));
    }

    @Test
    void aShortBreakIsNoReport() {
        RealmGame game = start();
        game.state("");
        now += 60_000;
        assertFalse(game.state("").contains("\"away\""));
        now -= 90_000_000;
        assertFalse(game.state("").contains("\"away\""), "a clock can go back");
        now += 600_000;
        assertTrue(game.state("").contains("\"seconds\":600"), "a closed page is a break too");
    }

    @Test
    void theOrdersOfTheStableAndTheMuseumTellWhatIsMissing() {
        RealmGame game = start();
        String state = game.state("");
        for (String part : List.of("season", "eggs", "pets", "pieces", "finds", "medals", "siege")) assertTrue(state.contains("\"" + part + "\""), part);
        for (String order : List.of("hatch/5", "follow/WOLF", "follow/WOLF/WYNN", "map", "medal/BUILDER", "wall/10/10/12/10/1/SPIKES")) {
            String answer = game.act(List.of(order.split("/")));
            assertTrue(answer.contains("false"), order + " " + answer);
        }
    }
}
