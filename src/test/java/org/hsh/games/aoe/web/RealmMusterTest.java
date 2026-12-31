package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The orders of the page for the window of the squads. */
class RealmMusterTest {
    @TempDir
    private Path folder;

    @Test
    void thePageChangesASquad() {
        RealmGame game = new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false);
        assertTrue(game.act(List.of("enlist", "1", "MILITIA", "3")).contains("true"));
        assertTrue(game.state("").contains("\"MILITIA\":[3,0,0,3]"));
        assertTrue(game.act(List.of("pick", "2", "4")).contains("true"));
        assertTrue(game.act(List.of("appoint", "1", "ODO", "yes")).contains("not in your town"));
        assertThrows(IllegalArgumentException.class, () -> game.act(List.of("enlist", "1", "NOBODY", "3")));
        assertThrows(IllegalArgumentException.class, () -> game.act(List.of("muster")));
    }
}
