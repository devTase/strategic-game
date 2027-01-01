package org.hsh.games.aoe.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The look that all windows have in common. */
class LookPageTest {
    private static final int GREY = 20;
    private static final int FINGER = 44;

    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static RealmGame game(Path folder) {
        return new RealmGame(new Storage(folder), () -> 7, () -> 0, false);
    }

    private static String token(String name) throws IOException {
        Matcher found = Pattern.compile("--" + name + ": ([^;]+);").matcher(page("realm.css"));
        assertTrue(found.find(), name);
        return found.group(1);
    }

    private static int spread(String colour) {
        int all = Integer.parseInt(colour.substring(1), 16), red = all >> 16, green = all >> 8 & 255, blue = all & 255;
        return Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue));
    }

    @Test
    void theSharedStylesAreServedBeforeTheOnesOfThePhone(@TempDir Path folder) throws IOException {
        List<String> styles = Pattern.compile("href=\"(\\w+\\.css)\"").matcher(page("index.html")).results().map(m -> m.group(1)).toList();
        assertEquals(List.of("look.css", "upright.css"), styles.subList(styles.size() - 2, styles.size()));
        assertTrue(game(folder).files().contains("look.css"));
    }

    @Test
    @DisplayName("Each window is dark grey with serif titles and plain data")
    void eachWindowIsDarkGreyWithSerifTitlesAndPlainData() throws IOException {
        for (String name : List.of("deep", "well", "wood", "lift", "chosen", "wood-light", "sheet", "line")) {
            List<String> colours = Pattern.compile("#[0-9a-f]{6}").matcher(token(name)).results().map(m -> m.group()).toList();
            assertTrue(!colours.isEmpty(), name);
            for (String colour : colours) assertTrue(spread(colour) <= GREY, name + " " + colour);
        }
        assertTrue(token("sans").endsWith("sans-serif") && !token("serif").contains("sans"));
        assertTrue(page("realm.css").contains("font: 15px/1.35 var(--sans)"));
        assertTrue(Pattern.compile("h1, \\.book h2[^{]*\\{ font-family: var\\(--serif\\)").matcher(page("look.css")).find());
    }

    /** The great battle is no window: its bar has a button with words. */
    @Test
    @DisplayName("Each window has one head with a cross of at least 44 pixels")
    void eachWindowHasOneHeadWithACrossOfAtLeast44Pixels(@TempDir Path folder) throws IOException {
        for (String file : game(folder).files().stream().filter(f -> f.endsWith(".js") && !f.contains("three") && !f.equals("warfield.js")).toList()) {
            for (String line : page(file).lines().filter(l -> l.contains("class: \"plain close\"")).toList()) assertTrue(line.contains("\"Close\""), file);
        }
        Matcher size = Pattern.compile("@media \\(max-width: 700px\\), \\(max-height: 500px\\) \\{ header \\.plain\\.close \\{ width: (\\d+)px; min-width: \\d+px; height: (\\d+)px").matcher(page("look.css"));
        assertTrue(size.find());
        assertTrue(Integer.parseInt(size.group(1)) >= FINGER && Integer.parseInt(size.group(2)) >= FINGER);
    }

    @Test
    @DisplayName("Large amounts have the same separators in each window")
    void largeAmountsHaveTheSameSeparatorsInEachWindow() throws IOException {
        assertTrue(page("dom.js").contains("typeof node === \"number\" ? node.toLocaleString(\"en-US\") : node"));
    }

    @Test
    @DisplayName("The menu starts short and fits on a small phone")
    void theMenuStartsShortAndFitsOnASmallPhone() throws IOException {
        assertTrue(page("help.js").contains("isOpen: false"));
        assertTrue(page("help.js").contains("this.isOpen && h(\"dl\""));
        assertTrue(page("panel.js").contains("if (isFresh) Help.isOpen = false;"));
    }
}
