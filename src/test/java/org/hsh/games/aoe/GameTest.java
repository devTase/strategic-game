package org.hsh.games.aoe;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** The start of the JSON mode. */
class GameTest {
    @TempDir
    private Path folder;

    /** The port and the browser are only for a fault in the choice of the mode: then nothing opens on the screen. */
    private static String play(String home) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String[] args = {"--json", "--seed", "7", "--no-open", "--port", "0"};
        Game.start(args, home, new ByteArrayInputStream("state\n".getBytes(StandardCharsets.UTF_8)), new PrintStream(out, true, StandardCharsets.UTF_8));
        return out.toString(StandardCharsets.UTF_8);
    }

    @Test
    void theJsonModePlaysInTheFolderOfTheAgent() throws IOException {
        assertTrue(play(folder.toString()).startsWith("{\"seconds\":0,"));
        assertTrue(Files.isRegularFile(folder.resolve("realm.sav")));
    }

    @Test
    void theJsonModeNeedsAFolder() {
        for (String home : new String[]{null, "", " "}) {
            assertTrue(assertThrows(IllegalArgumentException.class, () -> play(home)).getMessage().contains("NEON_HOME"));
        }
    }
}
