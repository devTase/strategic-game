package org.hsh.games.aoe.web;

import org.hsh.games.aoe.realm.Boon;
import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The page knows everything about the black tower, because the compiler does not find a missing picture. */
class ThronePageTest {
    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void eachDemonHasAPictureAndASize() throws IOException {
        String demons = page("demons.js");
        for (String kind : List.of("IMP", "GOREHORN", "EMBERWING", "ASH_PRIEST", "GNASH")) {
            assertTrue(demons.contains(kind + ": { tall"), "no size for " + kind);
            assertTrue(demons.contains(kind + ": "), "no picture for " + kind);
        }
    }

    @Test
    void eachPowerHasASignAndASound() throws IOException {
        String throne = page("throne.js");
        for (Boon boon : Boon.values()) {
            assertTrue(throne.contains("boon" + boon + "()"), "no sign for " + boon);
            assertTrue(throne.contains(boon + ": \""), "no sound for " + boon);
        }
        assertTrue(page("gloom.js").contains("BLACK_TOWER") && page("gloom.js").contains("RUIN"));
        String index = page("index.html");
        for (String file : List.of("demons.js", "gloom.js", "throne.js")) assertTrue(index.contains(file), file);
    }

    @Test
    void thePageSeesTheTowerAndItsOrdersTellWhatIsMissing(@TempDir Path folder) {
        RealmGame game = new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false);
        assertTrue(game.state("").contains("\"throne\""));
        assertTrue(game.act(List.of("boon", "FIRE")).contains("not on the throne"));
        assertTrue(game.act(List.of("unleash")).contains("not on the throne"));
    }
}
