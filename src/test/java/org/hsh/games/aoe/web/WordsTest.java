package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.realm.Champion;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The game in Portuguese: each text that the player can read has a translation in the files pt-*.js. */
class WordsTest {
    private static final Path PAGE = Path.of("src/main/resources/realm");
    private static final Path ENGINE = Path.of("src/main/java/org/hsh/games/aoe/realm");
    private static final Pattern ENTRY = Pattern.compile("(?m)^  (\"(?:[^\"\\\\]|\\\\.)*\"): (\"(?:[^\"\\\\]|\\\\.)*\"),$");
    private static final Pattern NUMBER = Pattern.compile("\\d+(?:[.,:]\\d+)*");
    /** A text in the data: a name of a field has a colon after it. */
    private static final Pattern TEXT = Pattern.compile("\"((?:[^\"\\\\]++|\\\\.)*+)\"(:?)");
    /** The fields with a text that can be one word. */
    private static final Set<String> SHOWN = Set.of("label", "title", "feast", "source");
    private static final Pattern ANSWER = Pattern.compile("(?:Reply\\.no\\(|Tone\\.\\w+, )\"([^\"]+)\"[,)]");

    /** A fixed text in a file of the page: a child of an element, a label, or one of two texts. */
    private static final Pattern FIXED = Pattern.compile("(?:}, |title: |\"aria-label\": |text: |label: |\\? |: )\"([A-Z][a-z][^\"]*)\"");

    private static final Map<String, String> WORDS = new LinkedHashMap<>();
    private static final Set<String> KEYS = new HashSet<>();
    private static final List<String> FILES = new ArrayList<>();

    @BeforeAll
    static void read() throws IOException {
        try (Stream<Path> all = Files.list(PAGE)) {
            for (Path file : all.filter(f -> f.getFileName().toString().startsWith("pt-")).sorted().toList()) {
                FILES.add(file.getFileName().toString());
                ENTRY.matcher(text(file)).results().forEach(m -> WORDS.put(plain(m.group(1)), plain(m.group(2))));
            }
        }
        for (String key : WORDS.keySet()) KEYS.add(key.toLowerCase());
    }

    private static String text(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private static String plain(String quoted) {
        return quoted.substring(1, quoted.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
    }

    private static boolean isKnown(String text) {
        return KEYS.contains(NUMBER.matcher(text).replaceAll("#").toLowerCase().trim());
    }

    /** The other values of the rules are ids and numbers. */
    private static boolean isForThePlayer(String field, String value) {
        return (value.contains(" ") || SHOWN.contains(field)) && value.matches(".*[a-z]{2}.*");
    }

    private static long count(String text, String sign) {
        return Pattern.compile(sign).matcher(text).results().count();
    }

    @Test
    void eachTranslationHasTheSameNumbersAndNames() {
        assertTrue(WORDS.size() > 1500, "only " + WORDS.size());
        WORDS.forEach((english, mine) -> {
            assertEquals(count(english, "#"), count(mine, "#"), english);
            assertEquals(count(english, "\\{\\}"), count(mine, "\\{\\d?\\}"), english);
        });
    }

    @Test
    void noTextOfTheRulesIsLeftWithoutPortuguese(@TempDir Path folder) {
        String state = new RealmGame(new Storage(folder), () -> 7, () -> 0, true).state("");
        String rules = state.substring(state.indexOf("\"rules\":"), state.indexOf("\"revision\":", state.indexOf("\"clanRules\":")));
        Set<String> names = Stream.of(Champion.values()).map(hero -> hero.label).collect(Collectors.toSet());
        Set<String> left = new TreeSet<>();
        String field = "";
        for (MatchResult found : TEXT.matcher(rules).results().toList()) {
            String text = found.group(1).replace("\\\"", "\"");
            boolean isField = !found.group(2).isEmpty();
            if (isField) field = text;
            else if (isForThePlayer(field, text) && !names.contains(text) && !isKnown(text)) left.add(text);
        }
        assertEquals(Set.of(), left);
    }

    @Test
    void noAnswerOfTheEngineIsLeftWithoutPortuguese() throws IOException {
        Set<String> left = new TreeSet<>();
        try (Stream<Path> all = Files.list(ENGINE)) {
            for (Path file : all.toList()) ANSWER.matcher(text(file)).results().map(m -> m.group(1)).filter(t -> !isKnown(t)).forEach(left::add);
        }
        assertEquals(Set.of(), left);
    }

    @Test
    void noFixedTextOfThePageIsLeftWithoutPortuguese() throws IOException {
        Set<String> left = new TreeSet<>();
        try (Stream<Path> all = Files.list(PAGE)) {
            for (Path file : all.filter(f -> f.toString().endsWith(".js") && !FILES.contains(f.getFileName().toString())).toList()) {
                FIXED.matcher(text(file)).results().map(m -> m.group(1)).filter(t -> !isKnown(t)).forEach(left::add);
            }
        }
        assertEquals(Set.of(), left);
    }

    @Test
    void theServerGivesAllTranslationsAfterTheirEngine(@TempDir Path folder) throws IOException {
        List<String> files = new RealmGame(new Storage(folder), () -> 7, () -> 0, false).files();
        String index = text(PAGE.resolve("index.html"));
        assertFalse(FILES.isEmpty());
        assertTrue(files.contains("words.js"));
        for (String file : FILES) {
            assertTrue(files.contains(file), file);
            assertTrue(index.indexOf("\"words.js\"") < index.indexOf("\"" + file + "\""), file);
            assertTrue(index.indexOf("\"" + file + "\"") < index.indexOf("\"dom.js\""), file);
        }
    }

    @Test
    void theMenuChangesTheLanguage() throws IOException {
        String settings = text(PAGE.resolve("help.js"));
        assertTrue(settings.contains("[\"pt\", \"Português\"], [\"en\", \"English\"]"));
        assertTrue(text(PAGE.resolve("words.js")).contains("localStorage.getItem(\"language\") ?? \"pt\""));
    }
}
