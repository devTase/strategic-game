package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The windows on a phone that stands up. */
class UprightPageTest {
    private static final String UPRIGHT = "(max-width: 700px) and (orientation: portrait)";

    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void theStylesOfThePhoneComeAfterAllOthers(@TempDir Path folder) throws IOException {
        List<String> styles = Pattern.compile("href=\"(\\w+\\.css)\"").matcher(page("index.html")).results().map(m -> m.group(1)).toList();
        assertEquals("upright.css", styles.getLast());
        assertTrue(new RealmGame(new Storage(folder), () -> 7, () -> 0, false).files().contains("upright.css"));
    }

    @Test
    void theScriptsAndTheStylesAgreeWhatStandsUp() throws IOException {
        assertTrue(page("dom.js").contains("matchMedia(\"" + UPRIGHT + "\")"));
        for (String file : List.of("upright.css", "hud.css")) assertTrue(page(file).contains("@media " + UPRIGHT + " {"), file);
    }

    /** All rules of the file are in one block, so a laptop and a phone that lies keep their windows. */
    @Test
    void noOtherScreenGetsTheseStyles() throws IOException {
        String css = page("upright.css").replaceAll("(?s)/\\*.*?\\*/", "").strip();
        assertTrue(css.startsWith("@media " + UPRIGHT + " {"));
        int depth = 0;
        for (int i = 0; i < css.length(); i++) {
            if (css.charAt(i) == '{') depth++;
            if (css.charAt(i) == '}') depth--;
            if (depth == 0 && css.charAt(i) == '}') assertEquals(css.length() - 1, i);
        }
        assertEquals(0, depth);
    }

    /** The chart of the sea uses short class names. Its rules once hid the points of the arena. */
    @Test
    void theStylesOfTheChartStayInTheChart() throws IOException {
        String css = page("seachart.css").replaceAll("(?s)/\\*.*?\\*/", "");
        for (String name : List.of("side", "people", "dots", "points", "soon", "beams", "swap"))
            assertFalse(Pattern.compile("(?m)(^|[},])\\s*\\." + name + "\\b").matcher(css).find(), name);
    }

    /** The 3D views have no keys and no second button on a phone. */
    @Test
    void twoFingersTurnBothViewsIn3D() throws IOException {
        for (String file : List.of("touch.js", "warfield.js")) assertTrue(page(file).contains("spin(-Fingers.twist(other, finger, { x, y }), 0)"), file);
    }
}
