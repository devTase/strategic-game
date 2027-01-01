package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.realm.Jubilee;
import org.hsh.games.aoe.realm.Merit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** The page has a picture and a sound for each event, because the compiler does not find a missing one. */
class FairPageTest {
    private static final List<String> FILES = List.of("frames.js", "keepsakes.js", "toyart.js", "toysounds.js", "toys.js", "jubilee.js", "jubilee.css");

    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static RealmGame game(Path folder) {
        return new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false);
    }

    /** The text of a list in a file: from its name to the end of its brackets. */
    private static String list(String file, String start) throws IOException {
        String all = page(file);
        int from = all.indexOf(start);
        assertTrue(from >= 0, start);
        int depth = 0;
        for (int i = all.indexOf('{', from); i < all.length(); i++) {
            if (all.charAt(i) == '{') depth++;
            if (all.charAt(i) == '}' && --depth == 0) return all.substring(from, i);
        }
        return fail("no end of " + start);
    }

    @ParameterizedTest
    @EnumSource(Jubilee.class)
    void eachEventHasItsToyFrameOrnamentAndTune(Jubilee event) throws IOException {
        for (String name : List.of("const AREA", "const SOUND", "const TOUCH", "const NOISE")) assertTrue(has(list("toys.js", name), event), name);
        assertTrue(has(list("jubilee.js", "const INKS"), event) && has(list("jubilee.js", "const SHOTS"), event));
        assertTrue(has(list("toysounds.js", "const TUNES"), event));
        assertTrue(page("frames.js").contains("    frame" + event + "() {"));
        assertTrue(has(page("keepsakes.js"), event));
        assertTrue(Pattern.compile("\\b" + event + "\\b").matcher(page("toyart.js")).results().count() >= 2, "a picture for the game and one for its end");
    }

    private static boolean has(String list, Jubilee event) {
        return Pattern.compile("\\b" + event + "(: |\\()").matcher(list).find();
    }

    @Test
    void eachSoundOfAToyIsThere() throws IOException {
        String sounds = page("toysounds.js");
        Matcher names = Pattern.compile("\"([a-z]+)\"").matcher(list("toys.js", "const SOUND") + list("toys.js", "const NOISE"));
        int count = 0;
        while (names.find()) {
            count++;
            assertTrue(sounds.contains("    " + names.group(1) + ": (c, o, t)"), "no sound " + names.group(1));
        }
        assertTrue(count > 20, "count " + count);
    }

    @Test
    void eachWorkThatGivesPointsHasASign() throws IOException {
        String ways = list("jubilee.js", "const WAYS");
        for (Merit merit : Merit.values()) assertTrue(ways.contains(merit + ": \""), merit.name());
    }

    @Test
    void theServerGivesEachFileOfTheEvents(@TempDir Path folder) throws IOException {
        String index = page("index.html");
        List<String> files = game(folder).files();
        for (String file : FILES) {
            assertTrue(index.contains("\"" + file + "\""), file);
            assertTrue(files.contains(file), file);
        }
        assertTrue(index.contains("id=\"jubilee\"") && index.contains("id=\"farewell\""));
        assertTrue(index.indexOf("\"toys.js\"") < index.indexOf("\"main.js\""), "a toy hears a click before the map");
    }

    @Test
    void theOrdersOfThePageTellWhatIsMissing(@TempDir Path folder) {
        RealmGame game = game(folder);
        String state = game.state("");
        assertTrue(state.contains("\"fairRules\"") && state.contains("\"fair\":{\"event\":null"));
        for (List<String> order : List.of(List.of("fair", "prize", "1"), List.of("fair", "touch", "1"), List.of("fair", "touch", "1", "2")))
            assertTrue(game.act(order).contains("Events begin with a town center of level 3."), order.toString());
        assertTrue(game.act(List.of("fair", "wear", "HORNS")).contains("You do not have this frame yet."));
        assertTrue(game.act(List.of("fair", "wear")).contains("true"));
        assertTrue(game.act(List.of("fair", "close")).contains("true"));
    }

    @Test
    void aWrongOrderOfThePageChangesNothing(@TempDir Path folder) {
        RealmGame game = game(folder);
        for (List<String> order : List.of(List.of("fair"), List.of("fair", "dance"), List.of("fair", "prize", "x"), List.of("fair", "touch"), List.of("fair", "wear", "NOTHING")))
            assertThrows(IllegalArgumentException.class, () -> game.act(order), order.toString());
    }
}
