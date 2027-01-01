package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.realm.Beast;
import org.hsh.games.aoe.realm.Kind;
import org.hsh.games.aoe.realm.Structure;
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
        String figures = page("figures.js") + page("monsters.js") + page("demons.js") + page("storybosses.js");
        for (Object boss : names("Boss")) assertTrue(figures.contains(boss + ": { tall"), "no size for " + boss);
    }

    @Test
    void thePageKnowsEachMaterialAndEachBuff() throws IOException {
        String signs = page("things.js");
        for (Object part : names("Part")) assertTrue(signs.contains(" m" + part + "("), "no sign for " + part);
        for (Object buff : names("Buff")) assertTrue(signs.contains(" b" + buff + "("), "no sign for " + buff);
        String state = start().state("");
        assertFalse(state.contains("[I@"), "a list of numbers is not written as one");
        for (Object part : names("Part")) assertTrue(state.contains("\"id\":\"" + part + "\""), "no rule for " + part);
    }

    @Test
    void theOrdersOfTheInventoryTellWhatIsMissing() {
        RealmGame game = start();
        for (String order : List.of("equip/ODO/1", "best", "best/ODO", "takeoff/ODO/WEAPON", "sellgear/1", "sellgear/1,2,3", "sellparts", "sellparts/IRON", "forge/WEAPON/RARE", "fuse/1,2,3,4", "reforge/1", "recycle/ODO,BERTA")) {
            String answer = game.act(List.of(order.split("/")));
            assertTrue(answer.contains("false") && !answer.contains("\"text\":\"\""), order + " " + answer);
        }
        assertThrows(IllegalArgumentException.class, () -> game.act(List.of("forge", "HAT", "RARE")));
    }

    @Test
    void thePageHasAPictureAndAPlaceForEachBuilding() throws IOException {
        String pictures = page("buildings.js") + page("plans.js") + page("university.js").replace("  Art.PLANS.UNIVERSITY = age", "    UNIVERSITY(age)");
        String panel = page("panel.js");
        String pages = panel.substring(panel.indexOf("const HOMES"), panel.indexOf("const CRAFTS"));
        String gloom = page("gloom.js");
        for (Object structure : names("Structure")) {
            // Nobody builds the village of the demons, so it has pictures and no button.
            if (List.of("BLACK_TOWER", "RUIN").contains(structure.toString())) {
                assertTrue(gloom.contains("name === \"" + structure + "\""), "no picture for " + structure);
                continue;
            }
            if (!List.of("WALL", "GATE").contains(structure.toString())) assertTrue(pictures.contains("    " + structure + "("), "no picture for " + structure);
            if (((Structure) structure).ordinal() >= Structure.WELL.ordinal()) assertTrue(pages.contains("\"" + structure + "\""), "no button for " + structure);
        }
    }

    @Test
    void thePageCanHireAndCall() {
        RealmGame game = start();
        assertTrue(game.act(List.of("hire", "1", "MILITIA")).contains("You need a tavern."));
        assertTrue(game.act(List.of("callguards", "1")).contains("You need a beacon."));
    }
    @Test
    void thePageHasADrawingAndASizeForEachBeast() throws IOException {
        String figures = page("figures.js") + page("companions.js");
        for (Object beast : names("Beast")) {
            Kind kind = ((Beast) beast).kind;
            assertTrue(figures.contains(kind + ": { tall"), "no size for " + beast);
            assertTrue(figures.matches("(?s).*const TAME = \\{[^\n]*\\b" + kind + "\\b.*") || figures.matches("(?s).*assign\\(TAME, \\{[^\n]*\\b" + kind + ": .*"), "no drawing for " + beast);
        }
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
    void theStateTellsWhyABuildingMustWait() {
        RealmGame game = start();
        assertTrue(game.state("").contains("\"holds\":{"));
        assertTrue(game.files().containsAll(List.of("townlist.js", "studylist.js", "townlist.css")));
    }

    @Test
    void thePageHasAPlaceAndASignForEachResearch() throws IOException {
        String tree = page("research.js");
        String signs = page("panel.js") + page("university.js");
        for (Object research : names("Research")) {
            assertTrue(tree.contains(" " + research + ": ["), "no place for " + research);
            String picture = tree.split(" " + research + ": \\[")[1].split("\"")[1];
            if (picture.startsWith("sign:s") && picture.length() > 7 && Character.isUpperCase(picture.charAt(6))) assertTrue(signs.contains(" " + picture.substring(5) + "() {"), "no sign " + picture);
        }
        assertTrue(page("university.js").contains("Art.PLANS.UNIVERSITY"));
    }

    @Test
    void thePageCanStartAndStopAResearch() {
        RealmGame game = start();
        assertTrue(game.act(List.of("study", "DRILL_BOOKS")).contains("You need a university."));
        assertTrue(game.act(List.of("unstudy")).contains("There is no research to stop."));
        for (String order : List.of("autostudy", "autoraise")) assertTrue(game.act(List.of(order, "yes")).contains("You need the Crown Pass."));
        assertTrue(game.act(List.of("buypass")).contains("more gems."));
        assertTrue(game.act(List.of("passgems")).contains("You need the Crown Pass."));
        assertTrue(game.act(List.of("autostudy", "no")).contains("\"ok\":true"));
        assertThrows(IllegalArgumentException.class, () -> game.act(List.of("study", "NOTHING")));
        game.close();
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
    void onlyAnAdminGetsSoldiersAndBuildingsForNothing() {
        for (List<String> wish : List.of(List.of("levy", "KNIGHT"), List.of("complete"))) {
            assertTrue(start().act(wish).contains("\"ok\":false"));
            assertTrue(new RealmGame(new Storage(folder), () -> 7, () -> now, true).act(wish).contains("\"ok\":true"));
        }
        assertFalse(start().state("").contains("\"levy\""));
        assertTrue(new RealmGame(new Storage(folder), () -> 7, () -> now, true).state("").contains("\"stock\":[99999,99999,99999,99999]"));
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
    void theOrdersForAShipTellWhatIsMissing() {
        RealmGame game = start();
        assertTrue(game.act(List.of("board", "5", "1,2")).contains("Only your own galleons take people on board."));
        assertTrue(game.act(List.of("land@0-0", "9.5", "8.5", "5")).contains("Nobody is on board."));
        assertTrue(game.act(List.of("unload", "5")).contains("Nobody is on board."));
        assertTrue(game.act(List.of("unload", "5", "7,8")).contains("Nobody is on board."));
        assertTrue(game.state("").contains("\"crews\":{}"));
        assertTrue(game.state("").contains("\"places\":100"));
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
