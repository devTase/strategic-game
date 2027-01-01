package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.realm.Flotsam;
import org.hsh.games.aoe.realm.Helm;
import org.hsh.games.aoe.realm.Hut;
import org.hsh.games.aoe.realm.Incident;
import org.hsh.games.aoe.realm.Isle;
import org.hsh.games.aoe.realm.Leviathan;
import org.hsh.games.aoe.realm.Ornament;
import org.hsh.games.aoe.realm.Tribe;
import org.hsh.games.aoe.realm.Waters;
import org.hsh.games.aoe.realm.Yield;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The page knows each thing of the unknown sea, because the compiler does not find a missing picture. */
class SeaPageTest {
    private static final List<String> FILES = List.of("seapen.js", "isles.js", "leviathans.js", "seasigns.js", "seasounds.js", "seapaper.js", "seafight.js", "seahomes.js", "seapanel.js", "seashow.js", "seachart.js");

    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static RealmGame game(Path folder) {
        return new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false);
    }

    /** The part of a file from one line to another one. */
    private static String part(String all, String from, String to) {
        int start = all.indexOf(from);
        assertTrue(start >= 0, "no part " + from);
        return all.substring(start, all.indexOf(to, start));
    }

    private static void hasAll(String pictures, Object[] all) {
        for (Object one : all) assertTrue(Pattern.compile("\\b" + one + "(\\(|:)").matcher(pictures).find(), "no picture for " + one);
    }

    @Test
    void eachThingOfTheSeaHasAPicture() throws IOException {
        String signs = page("seasigns.js");
        String small = part(signs, "const SIGNS", "const GOODS");
        hasAll(small, Flotsam.values());
        hasAll(small, Incident.values());
        hasAll(small, EnumSet.range(Ornament.PATCHWORK_MAST, Ornament.LETTER_TREE).toArray());
        hasAll(small, Helm.values());
        hasAll(part(signs, "const GOODS", "const HUTS"), Isle.values());
        hasAll(part(signs, "const HUTS", "for (const [name, paint]"), Hut.values());
        hasAll(part(signs, "const FACES", "for (const [name, paint] of Object.entries(FACES)"), Tribe.values());
    }

    @Test
    void eachIslandMonsterAndSeaHasItsLook() throws IOException {
        String isles = page("isles.js");
        hasAll(part(isles, "const LOOKS", "const HUTS"), Isle.values());
        hasAll(part(isles, "const HUTS", "const FLAGS"), Hut.values());
        hasAll(part(isles, "const FLAGS", "function storm"), Tribe.values());
        String beasts = page("leviathans.js");
        hasAll(part(beasts, "const SEAS", "const papers"), Waters.values());
        hasAll(part(beasts, "const MONSTERS", "function draw"), Leviathan.values());
        hasAll(part(page("seapaper.js"), "const INKS", ";"), Waters.values());
    }

    private static int beats(Leviathan monster) {
        return switch (monster) {
            case HOARBELLY -> 3;
            case KETTLEWYRM, YAWN -> 2;
            default -> 1;
        };
    }

    @Test
    void eachMonsterHasASoundForEachPartOfItsAttack() throws IOException {
        String fight = page("seafight.js");
        String sounds = page("seasounds.js");
        for (Leviathan monster : Leviathan.values()) {
            Matcher noise = Pattern.compile(monster + ": \\[([^]]+)]").matcher(fight);
            assertTrue(noise.find(), "no sounds for " + monster);
            String[] names = noise.group(1).replace("\"", "").split(", ");
            assertEquals(beats(monster), names.length, "sounds of " + monster);
            for (String name : names) assertTrue(sounds.contains(name + ": (c, o, t)"), "no sound " + name);
        }
    }

    @Test
    void eachNewsHasItsPictureAndASound() throws IOException {
        String shows = part(page("seashow.js"), "const KINDS", "};");
        String sounds = page("seasounds.js") + page("sound.js");
        for (String type : List.of("EVENT", "FIND", "ISLAND", "TRIBE", "PLACE", "TREASURE", "MONSTER", "WIN", "LOSS", "DIVE", "TRADE", "FRIEND", "FAMILY", "CALM", "SEA", "COLONY")) {
            Matcher kind = Pattern.compile("\\b" + type + ": \\[.*?\"(?:COMMON|RARE|EPIC|LEGENDARY)\", \"(\\w+)\"").matcher(shows);
            assertTrue(kind.find(), "no show for " + type);
            assertTrue(Pattern.compile("\\b" + kind.group(1) + "(:|\\()").matcher(sounds).find(), "no sound " + kind.group(1));
        }
    }

    @Test
    void eachYieldHasItsPicture() throws IOException {
        String yields = part(page("seapanel.js"), "const YIELDS", "};");
        for (Yield.Type type : Yield.Type.values()) if (type.ordinal() > 3) assertTrue(yields.contains(type + ": "), "no picture for " + type);
    }

    @Test
    void theServerGivesEachFileOfTheSea(@TempDir Path folder) throws IOException {
        String index = page("index.html");
        RealmGame game = game(folder);
        for (String file : FILES) assertTrue(index.contains("<script src=\"" + file + "\">"), file);
        assertTrue(index.contains("href=\"seachart.css\"") && game.files().contains("seachart.css"));
        assertTrue(index.contains("id=\"seashow\""));
        for (String file : FILES) {
            assertTrue(game.files().contains(file), file);
            assertNotNull(RealmGame.class.getResource("/realm/" + file), file);
        }
    }

    @Test
    void thePageSeesTheSeaAndItsOrdersTellWhatIsMissing(@TempDir Path folder) {
        RealmGame game = game(folder);
        String state = game.state("");
        assertTrue(state.contains("\"sea\":{\"marks\"") && state.contains("\"seaRules\""));
        assertTrue(state.contains("You need the Age of Castles."), "the harbour tells what is missing");
        assertTrue(game.act(List.of("sea", "depart", "1", "5", "1", "rent")).contains("You need the Age of Castles."));
        for (List<String> order : List.of(List.of("sea", "steer", "1"), List.of("sea", "choose", "0"), List.of("sea", "explore", "0"), List.of("sea", "engage"), List.of("sea", "back"), List.of("sea", "home")))
            assertTrue(game.act(order).contains("You have no ship at sea."), order.toString());
        assertTrue(game.act(List.of("sea", "act", "FIRE")).contains("Your ship does not fight now."));
        assertTrue(game.act(List.of("sea", "trade", "HUMFOLK")).contains("You did not meet this people yet."));
        assertTrue(game.act(List.of("sea", "settle")).contains("Your ship must be at an island."));
        assertTrue(game.act(List.of("sea", "raise", "1", "CAMP")).contains("You have no such colony."));
        assertTrue(game.act(List.of("sea", "giveup", "1")).contains("You have no such colony."));
    }

    @Test
    void aWrongOrderOfThePageIsRefused(@TempDir Path folder) {
        RealmGame game = game(folder);
        for (List<String> order : List.of(List.of("sea"), List.of("sea", "dance"), List.of("sea", "steer", "x"), List.of("sea", "act", "SING"), List.of("sea", "trade", "NOBODY"), List.of("sea", "raise", "1", "PUB"), List.of("sea", "depart", "1")))
            assertThrows(IllegalArgumentException.class, () -> game.act(order), order.toString());
    }
}
