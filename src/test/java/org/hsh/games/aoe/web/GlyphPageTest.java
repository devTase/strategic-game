package org.hsh.games.aoe.web;

import org.hsh.games.aoe.realm.Structure;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The signs of the interface are one family. */
class GlyphPageTest {
    private static String page(String file) throws IOException {
        try (InputStream in = GlyphPageTest.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    @DisplayName("Each building has a sign for the menus")
    void eachBuildingHasASign() throws IOException {
        String signs = page("sitesigns.js");
        for (Structure structure : Structure.values()) {
            if (structure != Structure.TENT) assertTrue(Pattern.compile("[ ,]" + structure + ": \\[").matcher(signs).find(), "no sign for " + structure);
        }
        assertTrue(page("panel.js").contains("picture: `sign:site${name}`"), "the menu to build shows them");
        assertTrue(page("townlist.js").contains("`sign:site${target.structure}`"), "and the bar at the right side");
    }

    @Test
    @DisplayName("The orders, the goods and the groups at the bottom have signs of the same family")
    void theMainScreenHasOneFamily() throws IOException {
        String glyphs = page("glyphs.js");
        Set<String> names = Pattern.compile("(\\w+): \\[\\[\"").matcher(glyphs).results().map(m -> m.group(1)).collect(Collectors.toSet());
        for (String name : List.of("food", "wood", "gold", "stone", "gem", "people", "stop", "march", "remove", "guard", "garrison", "leave", "allleave", "gohome", "group", "level", "levels", "squad")) {
            assertTrue(names.contains(name) || glyphs.contains(name + ": [["), "no glyph for " + name);
        }
        String groups = page("dock.js").lines().filter(line -> line.contains("const GROUPS")).findFirst().orElseThrow();
        for (String name : Pattern.compile("sign:(\\w+)").matcher(groups).results().map(m -> m.group(1)).toList()) assertTrue(glyphs.contains(name + ": [["), name);
        assertFalse(groups.contains("unit:"), "a small person is no sign");
    }

    @Test
    @DisplayName("The signs come after all files that add pictures")
    void theyReplaceTheOldPictures() throws IOException {
        String index = page("index.html");
        assertTrue(index.indexOf("sitesigns.js") < index.indexOf("\"glyphs.js"));
        for (String file : List.of("panel.js", "seashow.js", "jubilee.js", "warsigns.js", "shop.js", "university.js")) assertTrue(index.indexOf(file) < index.indexOf("\"glyphs.js"), file);
    }
}
