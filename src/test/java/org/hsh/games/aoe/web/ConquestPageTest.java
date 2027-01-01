package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The ruled towns on the page: the orders, and that no picture, sound or text is missing. */
class ConquestPageTest {
    @TempDir
    private Path folder;

    private RealmGame game() {
        return new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false);
    }

    @ParameterizedTest
    @CsvSource({"conquer/1, still resists", "plunder/1, still resists", "release/1, do not rule", "govern/1/ROWENA, do not rule", "govern/1, do not rule", "defend/battle, Nobody attacks", "defend/guard, Nobody attacks"})
    void eachOrderArrivesAndTellsWhyNot(String path, String reason) {
        String answer = game().act(List.of(path.split("/")));
        assertTrue(answer.contains("\"ok\":false") && answer.contains(reason), answer);
    }

    @Test
    void thePageGetsTheConquestAlsoOfASmallTown() {
        assertTrue(game().state("").contains("\"conquest\":{\"most\":0,\"next\":19"));
    }

    @Test
    void thePageHasEachPart() throws IOException {
        String script = page("conquest.js");
        for (Object verdict : names("Fate$Verdict")) assertTrue(script.contains("\"" + verdict + "\"") || script.contains(verdict + ":"), "nothing for " + verdict);
        for (String part : List.of("SIGNS.rule = ", "conquest: (c, o, t)", "RULED: \"rule\"")) assertTrue(script.contains(part), part);
        String index = page("index.html");
        for (String file : List.of("conquest.js", "conquest.css", "id=\"conquest\"")) assertTrue(index.contains(file), file);
        assertTrue(game().files().containsAll(List.of("conquest.js", "conquest.css")));
        assertTrue(page("council.js").contains("You rule this town"));
    }

    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Object[] names(String type) {
        try {
            return Class.forName("org.hsh.games.aoe.realm." + type).getEnumConstants();
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
    }
}
