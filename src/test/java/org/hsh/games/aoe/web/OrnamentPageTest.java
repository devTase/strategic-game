package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.realm.Attire;
import org.hsh.games.aoe.realm.Ornament;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The page has a picture for each ornament and a look for all clothes, and it knows their orders. */
class OrnamentPageTest {
    private static final List<String> FILES = List.of("charms.js", "charmstone.js", "charmlife.js", "attire.js", "tailoring.js", "joys.js", "ornaments.js", "ornaments.css");

    @TempDir
    Path folder;
    private RealmGame game;
    /** The first tile of the town center. */
    private int x;
    private int y;

    @BeforeEach
    void start() {
        game = new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false);
        Matcher home = Pattern.compile("\"owner\":0,\"structure\":\"TOWN_CENTER\",\"x\":(\\d+),\"y\":(\\d+)").matcher(game.state(""));
        assertTrue(home.find());
        x = Integer.parseInt(home.group(1));
        y = Integer.parseInt(home.group(2));
    }

    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String act(Object... parts) {
        return game.act(List.of(parts).stream().map(String::valueOf).toList());
    }

    /** The ornaments on the map, as the page gets them. */
    private String pieces() {
        Matcher pieces = Pattern.compile("\"pieces\":(\\[.*?]),\"store\"").matcher(game.state(""));
        assertTrue(pieces.find());
        return pieces.group(1);
    }

    /** The column of a line of free tiles below the town center. */
    private int freeLine(int more) {
        for (int left = x - 8; left < x + 9; left++) {
            if (act("pave", Ornament.GRAVEL_PATH, left, y + 6, left + more, y + 6).contains("\"ok\":true") && pieces().split("],\\[").length == more + 1) return left;
            act("sweep", "-", left, y + 6, left + more, y + 6);
        }
        throw new IllegalStateException("no free line");
    }

    @Test
    void eachOrnamentHasAPicture() throws IOException {
        String pictures = page("charms.js") + page("charmstone.js") + page("charmfar.js");
        // All ways get the same rule at once: they are flat.
        assertTrue(pictures.contains("add(WAYS, Object.fromEntries(Object.keys(WAYS).map(id => [id, { isFlat: true"));
        String ways = pictures.substring(pictures.indexOf("const WAYS = {"), pictures.indexOf("const GARDENS = {"));
        for (Ornament ornament : Ornament.values()) {
            assertTrue(Pattern.compile("(?m)^    " + ornament + "\\(").matcher(pictures).find(), "no picture for " + ornament);
            assertTrue(ways.contains("    " + ornament + "(") || Pattern.compile("\\b" + ornament + ": \\{ (tall: \\d+|isFlat: true)").matcher(pictures).find(), "no rule to draw " + ornament);
        }
    }

    @Test
    void allClothesHaveALook() throws IOException {
        String looks = page("attire.js");
        String state = game.state("");
        for (Attire attire : Attire.values()) {
            String rule = find(state, "(\\{[^{}]*\"id\":\"" + attire + "\"[^{}]*})");
            if (rule.contains("\"tone\":\"\"")) {
                assertEquals(2, Pattern.compile("(?m)^    " + attire + "\\(p, look").matcher(looks).results().count(), "a coat and a hat for " + attire);
                assertTrue(looks.contains(attire + ": { tunic: "), "no colours for " + attire);
            } else assertTrue(rule.matches(".*\"tone\":\"#[0-9a-f]{6}\".*"), rule);
        }
    }

    @Test
    void eachMomentOfJoyHasItsSound() throws IOException {
        String joys = page("joys.js");
        for (String sound : List.of("plant", "pave", "sweep", "dress", "silk", "charm", "beauty")) assertTrue(joys.contains("    " + sound + ": (c, o, t) =>"), sound);
        for (String sign : List.of("beauty", "broom", "shift", "return")) assertTrue(joys.contains("    " + sign + "() {"), sign);
    }

    @Test
    void theServerGivesEachFileOfTheOrnaments() throws IOException {
        String index = page("index.html");
        for (String file : FILES) {
            assertTrue(index.contains(file), file);
            assertTrue(game.files().contains(file), file);
            assertNotNull(RealmGame.class.getResource("/realm/" + file), file);
        }
    }

    @Test
    void thePageLaysMovesAndTakesAway() {
        int left = freeLine(3);
        String before = pieces();
        int first = Integer.parseInt(before.substring(2, before.indexOf(',')));
        assertTrue(before.contains("," + Ornament.GRAVEL_PATH.ordinal() + "," + left + "," + (y + 6) + "]"), before);
        assertTrue(act("sweep", "-", left + 1, y + 6, left + 3, y + 6).contains("\"ok\":true"));
        assertEquals("[[" + first + ",0," + left + "," + (y + 6) + "]]", pieces());
        assertTrue(act("shift", first, left + 2, y + 6).contains("\"ok\":true"));
        assertEquals("[[" + first + ",0," + (left + 2) + "," + (y + 6) + "]]", pieces());
        assertTrue(act("putaway", first).contains("\"ok\":true"));
        assertEquals("[]", pieces());
        assertTrue(game.state("").contains("\"store\":{\"GRAVEL_PATH\":4}"));
    }

    @Test
    void anOrderFromBeforeTheLandGrewMovesWithIt() {
        int left = freeLine(3);
        act("sweep", "-", left, y + 6, left + 3, y + 6);
        assertTrue(act("plant@5-3", Ornament.GRAVEL_PATH, left + 5, y + 9).contains("\"ok\":true"));
        assertTrue(pieces().endsWith(",0," + left + "," + (y + 6) + "]]"), pieces());
        int first = Integer.parseInt(pieces().substring(2, pieces().indexOf(',')));
        assertTrue(act("shift@5-3", first, left + 6, y + 9).contains("\"ok\":true"));
        assertEquals("[[" + first + ",0," + (left + 1) + "," + (y + 6) + "]]", pieces());
        assertTrue(act("sweep@5-3", "-", left + 5, y + 9, left + 8, y + 9).contains("\"ok\":true"));
        assertEquals("[]", pieces());
        assertTrue(act("pave@5-3", Ornament.GRAVEL_PATH, left + 5, y + 9, left + 8, y + 9).contains("\"ok\":true"));
        assertTrue(pieces().contains(",0," + left + "," + (y + 6) + "]") && pieces().endsWith(",0," + (left + 3) + "," + (y + 6) + "]]"), pieces());
    }

    @Test
    void thePageHearsOnlyAboutAChange() {
        freeLine(1);
        String all = game.state("");
        String now = find(all, "\"game\":(\\d+)") + "-" + find(all, "\"revision\":(\\d+)");
        assertTrue(all.contains("\"decor\":{\"pieces\":[["));
        assertFalse(game.state(now).contains("\"decor\":{\"pieces\""));
        act("sweep", "-", x - 8, y + 6, x + 10, y + 6);
        assertTrue(game.state(now).contains("\"decor\":{\"pieces\":[]"));
    }

    private static String find(String text, String what) {
        Matcher matcher = Pattern.compile(what).matcher(text);
        assertTrue(matcher.find(), what);
        return matcher.group(1);
    }

    @Test
    void clothesAreForAHeroOfTheTownOnly() {
        assertTrue(act("tailor", Attire.ICE).contains("\"ok\":false"));
        assertTrue(act("wear", "ODO", Attire.CHALK).contains("\"ok\":false"));
        assertTrue(act("wear", "ODO").contains("\"ok\":false"));
    }

    @Test
    void aWrongOrderOfThePageChangesNothing() {
        for (List<String> order : List.of(List.of("plant"), List.of("plant", "GARDEN_GNOME", "1", "1"), List.of("plant", "FLOWER_BED", "1"), List.of("pave", "GRAVEL_PATH", "1", "1", "2"), List.of("sweep", "-", "1"), List.of("shift", "x", "1", "1"), List.of("putaway"), List.of("tailor", "TOGA"), List.of("wear", "NOBODY"), List.of("wear", "ODO", "TOGA")))
            assertThrows(IllegalArgumentException.class, () -> game.act(order), order.toString());
        assertEquals("[]", pieces());
    }
}
