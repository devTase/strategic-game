package org.hsh.games.aoe.web;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The page has a face, a voice and a picture for all that the story brings. */
class StoryPageTest {
    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> names(String type) {
        try {
            return Arrays.stream(Class.forName("org.hsh.games.aoe.realm." + type).getEnumConstants()).map(Object::toString).toList();
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void eachSpeakerHasAFaceAndAVoice() throws IOException {
        String faces = page("portraits.js");
        String voices = page("storysounds.js");
        for (String speaker : names("Speaker")) {
            assertTrue(faces.contains("    " + speaker + "() {"), "no face for " + speaker);
            assertTrue(voices.contains(speaker + ": [") || voices.contains("voice" + speaker + ":"), "no voice for " + speaker);
        }
    }

    @Test
    void eachThingOfTheStoryHasAPicture() throws IOException {
        String land = page("storyland.js");
        for (String prop : names("Prop")) assertTrue(land.contains(" " + prop + ": "), "no picture for " + prop);
        String foes = page("storyfoes.js") + page("storybosses.js");
        for (String kind : names("Kind").stream().filter(k -> k.startsWith("WAX_")).toList()) assertTrue(foes.contains(" " + kind + ": { tall"), "no size for " + kind);
    }

    @Test
    void thePageLoadsAllFilesOfTheStory() throws IOException {
        String index = page("index.html");
        for (String file : List.of("portraits.js", "storysounds.js", "storyfoes.js", "storybosses.js", "storyland.js", "story.js", "story.css")) {
            assertTrue(index.contains("\"" + file + "\""), file);
            assertFalse(page(file).isBlank());
        }
        assertEquals(1, index.split("id=\"story\"", -1).length - 1);
    }
}
