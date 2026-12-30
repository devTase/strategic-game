package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The time without the player. */
class RealmGameTest {
    @TempDir
    private Path folder;
    private long now = 1_700_000_000_000L;

    private RealmGame start() {
        return new RealmGame(new Storage(folder), () -> 7, () -> now, false);
    }

    /** The page has the looks, signs and sounds, so the compiler does not find a missing one. */
    @Test
    void thePageKnowsEachHeroAndEachPower() throws IOException {
        String looks = page("champions.js");
        for (Object hero : names("Champion")) assertTrue(looks.contains("    " + hero + ": {"), "no look for " + hero);
        String signs = page("powers.js") + page("wonders.js");
        String lights = page("spells.js") + page("wonders.js");
        for (Object power : names("Power")) {
            assertTrue(signs.contains("p" + power + "("), "no sign for " + power);
            assertTrue(signs.contains(power + ": \""), "no sound for " + power);
            assertTrue(lights.contains(power + ": \""), "no light for " + power);
        }
    }

    @Test
    void thePageHasAPictureForEachBoss() throws IOException {
        String figures = page("figures.js") + page("monsters.js");
        for (Object boss : names("Boss")) assertTrue(figures.contains(boss + ": { tall"), "no size for " + boss);
    }

    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Object[] names(String type) {
        try {
            return Class.forName("org.hsh.games.aoe.realm." + type).getEnumConstants();
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void theNameStaysInANewGameAndInTheSave() {
        RealmGame game = start();
        assertTrue(game.act(List.of("introduce", "Rose \u00c9", "unit:MONK")).contains("true"));
        game.act(List.of("new", "0", "EASY", "240"));
        assertTrue(game.state("").contains("\"name\":\"Rose \u00c9\""));
        game.close();
        assertTrue(start().state("").contains("\"face\":\"unit:MONK\""));
    }

    @Test
    void theGemsOfAnAdminNeverEnd() {
        assertTrue(start().state("").contains("\"gems\":0,"));
        RealmGame game = new RealmGame(new Storage(folder), () -> 7, () -> now, true);
        assertTrue(game.state("").contains("\"gems\":9999,"));
        assertTrue(game.act(List.of("renew")).contains("true"));
        assertTrue(game.state("").contains("\"gems\":9999,"));
    }

    @Test
    void theTownTellsWhatItDidWhileTheGameWasClosed() {
        RealmGame game = start();
        assertFalse(game.state("").contains("\"away\""), "a new town was never alone");
        game.close();
        now += 7_200_000;
        game = start();
        assertTrue(game.state("").contains("\"seconds\":7200"));
        assertTrue(game.state("").contains("\"seconds\":7200"), "it stays until the player has read it");
        game.act(List.of("welcome"));
        assertFalse(game.state("").contains("\"away\""));
    }

    @Test
    void theNextDayBringsAGift() {
        RealmGame game = start();
        assertTrue(game.state("").contains("\"isGiftReady\":true"));
        assertTrue(game.act(List.of("gift")).contains("true"));
        assertTrue(game.state("").contains("\"isGiftReady\":false"));
        assertTrue(game.act(List.of("gift")).contains("false"));
        now += 86_400_000;
        assertTrue(game.state("").contains("\"isGiftReady\":true"));
    }

    @Test
    void aShortBreakIsNoReport() {
        RealmGame game = start();
        game.state("");
        now += 60_000;
        assertFalse(game.state("").contains("\"away\""));
        now -= 90_000_000;
        assertFalse(game.state("").contains("\"away\""), "a clock can go back");
        now += 600_000;
        assertTrue(game.state("").contains("\"seconds\":600"), "a closed page is a break too");
    }

    @Test
    void theOrdersOfTheStableAndTheMuseumTellWhatIsMissing() {
        RealmGame game = start();
        String state = game.state("");
        for (String part : List.of("season", "eggs", "pets", "pieces", "finds", "medals", "siege")) assertTrue(state.contains("\"" + part + "\""), part);
        for (String order : List.of("hatch/5", "follow/WOLF", "follow/WOLF/WYNN", "map", "medal/BUILDER", "wall/10/10/12/10/1/SPIKES")) {
            String answer = game.act(List.of(order.split("/")));
            assertTrue(answer.contains("false"), order + " " + answer);
        }
    }
}
