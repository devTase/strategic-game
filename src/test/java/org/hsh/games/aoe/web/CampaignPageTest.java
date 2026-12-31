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

/** The army and the great battles on the page. */
class CampaignPageTest {
    private static final String REALM = "org.hsh.games.aoe.realm.";

    @TempDir
    private Path folder;

    @ParameterizedTest
    @CsvSource({"raise/FOOT", "fill/0", "disband/1", "lead/1/ROWENA", "lead/1", "declare/1/EASY", "withdraw", "deploy/0/200.5/300", "begin", "tempo/2", "drive/700/600.5/0-1", "storm/6/0", "stance/HOLD/0-1", "array/WEDGE/0", "inspire/0"})
    void eachOrderArrivesAndTellsWhyNot(String path) {
        RealmGame game = new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false);
        String answer = game.act(List.of(path.replace('-', ',').split("/")));
        assertTrue(answer.contains("\"ok\":false"), answer);
        assertFalse(answer.contains("\"text\":\"\""), answer);
    }

    @Test
    void anUnknownOrderIsRefused() {
        RealmGame game = new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false);
        assertThrows(IllegalArgumentException.class, () -> game.act(List.of("surrender")));
    }

    /** The page has the signs and clothes, so the compiler does not find a missing one. */
    @Test
    void thePageKnowsEachKindOfBlock() throws IOException {
        String signs = page("warsigns.js");
        String paint = page("warpaint.js");
        String play = page("warplay.js");
        for (Object arm : names("Arm")) {
            assertTrue(signs.contains("arm" + arm + "()"), "no sign for " + arm);
            assertTrue(paint.contains(arm + ": ["), "no rows for " + arm);
            assertEquals(2, play.split(arm + ": \\d", -1).length - 1, "no speed for " + arm);
        }
        for (Object formation : names("Formation")) assertTrue(signs.contains("form" + formation + "()"), "no sign for " + formation);
        for (Object menace : names("Menace")) assertTrue(signs.contains("war" + menace + "()"), "no sign for " + menace);
        for (Object feat : names("Feat")) assertTrue(play.contains(feat + ": \""), "no light for " + feat);
        assertArrayEquals(new String[]{"STAND", "MARCH", "FIGHT", "SHOOT", "FLEE", "GONE"}, java.util.Arrays.stream(names("Posture")).map(Object::toString).toArray(), "warplay.js uses the numbers");
        assertTrue(page("saga.js").contains("WAR: \"sign:"));
    }

    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Object[] names(String type) {
        try {
            return Class.forName(REALM + type).getEnumConstants();
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
    }
}
