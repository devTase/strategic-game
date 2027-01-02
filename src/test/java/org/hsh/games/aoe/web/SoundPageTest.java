package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** The files of the music and the sounds. A measurement in the browser must prove how loud they are. */
class SoundPageTest {
    private static final Pattern TUNE = Pattern.compile("(?m)^ {4}([A-Z_]+): \\{ \\.\\.\\.AIR, mood: \"([A-Z]+)\",(.*?)\"] }", Pattern.DOTALL);
    private static final Pattern PART = Pattern.compile("[AB]: \\[\"([^\"]+)\", \"([^\"]+)");
    private static final Pattern NOTE = Pattern.compile("[A-Ga-gz](\\d)");

    @TempDir
    private Path folder;
    private List<String> files;

    @BeforeEach
    void list() {
        files = new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false).files();
    }

    @Test
    @DisplayName("The page loads the calm music in the correct order")
    void thePageLoadsTheCalmMusic() throws IOException {
        String index = text("index.html");
        List<String> order = List.of("voices.js", "softvoices.js", "nature.js", "music.js", "ambient.js");
        for (String file : order) assertTrue(files.contains(file), file);
        List<Integer> places = order.stream().map(f -> index.indexOf("src=\"" + f + "\"")).toList();
        assertTrue(places.getFirst() > 0);
        assertEquals(places.stream().sorted().toList(), places);
    }

    @Test
    @DisplayName("A new player hears the calm music, and the menu has all three styles")
    void theCalmMusicIsTheDefault() throws IOException {
        assertTrue(text("music.js").contains("localStorage.getItem(KEY) ?? \"AMBIENT\""));
        for (String style : List.of("AMBIENT", "LOFI", "FOLK")) assertTrue(text("help.js").contains("\"" + style + "\""), style);
    }

    @Test
    @DisplayName("Each moment of the game has a calm tune")
    void eachMoodHasACalmTune() throws IOException {
        List<String> moods = tunes().stream().map(t -> t.group(2)).distinct().sorted().toList();
        assertEquals(List.of("BATTLE", "BOSS", "DUNGEON", "NIGHT", "PEACE"), moods);
        assertTrue(text("ambient.js").contains("meter: 6"), "a duel takes a tune with six beats");
    }

    @Test
    @DisplayName("Each calm tune has eight chords and eight bars of the same length")
    void allBarsOfATuneHaveTheSameLength() throws IOException {
        for (MatchResult tune : tunes()) {
            List<MatchResult> parts = PART.matcher(tune.group(3)).results().toList();
            assertEquals(2, parts.size(), tune.group(1));
            for (MatchResult part : parts) {
                String[] bars = part.group(2).split("\\|");
                assertEquals(8, part.group(1).split(" ").length, tune.group(1));
                assertEquals(8, bars.length, tune.group(1));
                assertEquals(1, Arrays.stream(bars).map(SoundPageTest::length).distinct().count(), tune.group(1));
            }
        }
    }

    private static int length(String bar) {
        return NOTE.matcher(bar).results().mapToInt(n -> Integer.parseInt(n.group(1))).sum();
    }

    private static List<MatchResult> tunes() throws IOException {
        List<MatchResult> tunes = TUNE.matcher(text("ambient.js")).results().toList();
        assertEquals(11, tunes.size());
        return tunes;
    }

    private static String text(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            assertNotNull(in, file);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
