package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The main screen: its files fit together, and a phone gets what a laptop gets. */
class HudPageTest {
    private static final List<String> SCRIPTS = List.of("topbar.js", "help.js", "dock.js", "touch.js", "panel.js", "townlist.js", "ranking.js");

    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> found(String pattern, String text) {
        return Pattern.compile(pattern).matcher(text).results().map(m -> m.group(1)).toList();
    }

    @Test
    void theServerGivesAllFilesOfTheMainScreen(@TempDir Path folder) throws IOException {
        String index = page("index.html");
        List<String> files = new RealmGame(new Storage(folder), () -> 7, () -> 0, false).files();
        for (String file : List.of("topbar.js", "help.js", "dock.js", "touch.js", "hud.css")) {
            assertTrue(index.contains("\"" + file + "\""), file);
            assertTrue(files.contains(file), file);
        }
    }

    @Test
    void mainComesAfterAllThatItCallsAtTheStart() throws IOException {
        String index = page("index.html");
        for (String file : List.of("topbar.js", "help.js", "dock.js", "touch.js", "smallmap.js"))
            assertTrue(index.indexOf("\"" + file + "\"") < index.indexOf("\"main.js\""), file);
    }

    @Test
    void eachPlaceThatTheScriptsFillIsOneTimeInThePage() throws IOException {
        String index = page("index.html");
        for (String script : SCRIPTS) {
            String text = page(script);
            List<String> places = Stream.of("\\$\\(\"(\\w+)\"\\)", "getElementById\\(\"(\\w+)\"\\)").flatMap(p -> found(p, text).stream()).distinct().toList();
            for (String place : places) assertEquals(1, index.split("id=\"" + place + "\"", -1).length - 1, place + " of " + script);
        }
    }

    @Test
    void theScriptAndTheStylesAgreeWhatAPhoneIs() throws IOException {
        List<String> phone = found("matchMedia\\(\"([^\"]+)\"\\)", page("topbar.js"));
        assertEquals(1, phone.size());
        assertTrue(page("hud.css").contains("@media " + phone.getFirst() + " {"), phone.getFirst());
    }

    @Test
    void thePageUsesTheFullScreenOfAPhone() throws IOException {
        Matcher viewport = Pattern.compile("<meta name=\"viewport\" content=\"([^\"]+)\"").matcher(page("index.html"));
        assertTrue(viewport.find());
        assertTrue(viewport.group(1).contains("viewport-fit=cover"), viewport.group(1));
        assertTrue(page("hud.css").contains("env(safe-area-inset-left)"));
    }

    @Test
    void theStylesOfTheOldScreenAreGone() throws IOException {
        String index = page("index.html");
        assertFalse(index.contains("<footer"));
        assertFalse(index.contains("id=\"visit\""));
    }
}
