package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.realm.Banner;
import org.hsh.games.aoe.realm.Behemoth;
import org.hsh.games.aoe.realm.Emblem;
import org.hsh.games.aoe.realm.Weave;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The page knows each boss, each banner and each order of the clan, because the compiler does not find a missing picture. */
class ClanPageTest {
    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static RealmGame game(Path folder) {
        return new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false);
    }

    @Test
    void eachBossHasAPictureAndTwoSounds() throws IOException {
        String pictures = page("behemoths.js");
        String fight = page("clanfight.js");
        for (Behemoth boss : Behemoth.values()) {
            assertTrue(pictures.contains(boss + ":") || pictures.contains(boss + "("), "no picture for " + boss);
            Matcher noise = Pattern.compile(boss + ": \\[\"(\\w+)\", \"(\\w+)\"]").matcher(fight);
            assertTrue(noise.find(), "no sounds for " + boss);
            for (int i = 1; i <= 2; i++) assertTrue(fight.contains(noise.group(i) + ": (c, o, t)"), "no sound " + noise.group(i));
        }
    }

    @Test
    void eachBannerHasAPicture() throws IOException {
        String banners = page("banners.js");
        for (Emblem emblem : Emblem.values()) assertTrue(banners.contains(emblem + ":") || banners.contains(emblem + "("), "no picture for " + emblem);
        for (Weave weave : Weave.values()) assertTrue(banners.contains(weave + ":") || banners.contains(weave + "("), "no pattern for " + weave);
        Matcher names = Pattern.compile("NAMES = \\[([^]]*)]").matcher(banners);
        assertTrue(names.find());
        assertEquals(Banner.COLOURS, names.group(1).split(",").length, "each colour has a name");
    }

    @Test
    void theServerGivesEachFileOfTheClan(@TempDir Path folder) throws IOException {
        String index = page("index.html");
        RealmGame game = game(folder);
        for (String file : List.of("banners.js", "behemoths.js", "clan.js", "clanfight.js", "clan.css")) {
            assertTrue(index.contains(file), file);
            assertTrue(game.files().contains(file), file);
            assertNotNull(RealmGame.class.getResource("/realm/" + file), file);
        }
    }

    @Test
    void thePageSeesTheClanAndItsOrdersTellWhatIsMissing(@TempDir Path folder) {
        RealmGame game = game(folder);
        String state = game.state("");
        assertTrue(state.contains("\"clan\"") && state.contains("\"clanRules\""));
        assertTrue(state.contains("\"BARROWBACK\"") && state.contains("[\"PLAIN\""), "the choices are lists");
        assertTrue(game.act(List.of("clan", "join", "1")).contains("level 5"));
        assertTrue(game.act(List.of("clan", "quit")).contains("in no clan"));
        assertTrue(game.act(List.of("clan", "smite")).contains("\"message\"") || game.act(List.of("clan", "smite")).contains("false"));
    }

    @Test
    void aWrongOrderOfThePageChangesNothing(@TempDir Path folder) {
        RealmGame game = game(folder);
        for (List<String> order : List.of(List.of("clan"), List.of("clan", "dance"), List.of("clan", "join", "x"), List.of("clan", "heroes", "NOBODY"), List.of("clan", "found", "A")))
            assertThrows(IllegalArgumentException.class, () -> game.act(order), order.toString());
        assertTrue(game.act(List.of("clan", "found", "A", "PLAIN", "OAK", "0", "1")).contains("false"), "a name is too short");
        assertTrue(game.state("").contains("\"clan\":null"), "the town is still in no clan");
    }
}
