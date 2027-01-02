package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The main screen: its files fit together, and a phone gets what a laptop gets. */
class HudPageTest {
    private static final List<String> SCRIPTS = List.of("topbar.js", "help.js", "dock.js", "touch.js", "panel.js", "townlist.js", "studylist.js", "ranking.js");

    private static String page(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> found(String pattern, String text) {
        return Pattern.compile(pattern).matcher(text).results().map(m -> m.group(1)).toList();
    }

    /** One click selects all villagers without work, and a building that the town cannot have again is grey. */
    @Test
    void oneClickSelectsAllWithoutWork() throws IOException {
        assertTrue(page("topbar.js").contains("onclick: () => Idlers.choose()"));
        assertTrue(page("idlers.js").contains("Main.choose(idle.map(u => u.id))"));
        assertTrue(page("panel.js").contains("isFull: Boolean(Works.full(name))"));
        assertTrue(page("hud.css").contains(".order.full canvas"));
    }

    @Test
    void oneButtonShowsTheSpeedAndOpensTheOthers() throws IOException {
        String bar = page("topbar.js");
        assertTrue(bar.contains("others = [1, 2, 4].filter(x => x !== pace)"));
        assertTrue(bar.contains("onclick: () => pick(!isPicking)"));
        assertTrue(page("main.js").contains("!Topbar.back() && !Dock.back()"), "Escape closes the list first");
    }

    @Test
    void aTownThatHasFallenCanStartANewGameFromTheMap() throws IOException {
        assertTrue(page("topbar.js").contains("if (hasFallen) { lost(box); return; }"));
        assertTrue(page("topbar.js").contains("onclick: Panel.ask }, \"New game\""));
    }

    @Test
    void theServerGivesAllFilesOfTheMainScreen(@TempDir Path folder) throws IOException {
        String index = page("index.html");
        List<String> files = new RealmGame(new Storage(folder), () -> 7, () -> 0, false).files();
        for (String file : List.of("topbar.js", "help.js", "dock.js", "touch.js", "hud.css")) {
            assertTrue(index.contains("\"" + file + "\""), file);
            assertTrue(files.contains(file), file);
        }
    }

    @Test
    void mainComesAfterAllThatItCallsAtTheStart() throws IOException {
        String index = page("index.html");
        for (String file : List.of("topbar.js", "help.js", "dock.js", "touch.js", "smallmap.js"))
            assertTrue(index.indexOf("\"" + file + "\"") < index.indexOf("\"main.js\""), file);
    }

    @Test
    void eachPlaceThatTheScriptsFillIsOneTimeInThePage() throws IOException {
        String index = page("index.html");
        for (String script : SCRIPTS) {
            String text = page(script);
            List<String> places = Stream.of("\\$\\(\"(\\w+)\"\\)", "getElementById\\(\"(\\w+)\"\\)").flatMap(p -> found(p, text).stream()).distinct().toList();
            for (String place : places) assertEquals(1, index.split("id=\"" + place + "\"", -1).length - 1, place + " of " + script);
        }
    }

    @Test
    void theScriptAndTheStylesAgreeWhatAPhoneIs() throws IOException {
        List<String> phone = found("matchMedia\\(\"([^\"]+)\"\\)", page("topbar.js"));
        assertEquals(1, phone.size());
        assertTrue(page("hud.css").contains("@media " + phone.getFirst() + " {"), phone.getFirst());
    }

    @Test
    void thePageUsesTheFullScreenOfAPhone() throws IOException {
        Matcher viewport = Pattern.compile("<meta name=\"viewport\" content=\"([^\"]+)\"").matcher(page("index.html"));
        assertTrue(viewport.find());
        assertTrue(viewport.group(1).contains("viewport-fit=cover"), viewport.group(1));
        assertTrue(page("hud.css").contains("env(safe-area-inset-left)"));
    }

    /** A mouse has the shift key and the right button for this. */
    @Test
    void aFingerGetsAButtonForMorePeopleAndForTheFlag() throws IOException {
        String touch = page("touch.js");
        String panel = page("panel.js");
        String signs = panel + page("saga.js");
        List<String> tools = found("\\[\"(?:MORE|FLAG)\", \"sign:(\\w+)\"", touch);
        assertEquals(2, tools.size());
        for (String sign : tools) assertTrue(signs.contains(" " + sign + "() {"), "no sign " + sign);
        assertTrue(panel.contains("Fingers.button()"));
        assertTrue(page("index.html").indexOf("\"touch.js\"") < page("index.html").indexOf("\"main.js\""));
    }

    /** A phone that stands up has one line at the top and one bar at the bottom, so the map keeps its sides. */
    @Test
    void aPhoneThatStandsUpHasItsGroupsAndItsTimeInOneBarAtTheBottom() throws IOException {
        String css = page("hud.css");
        String upright = css.substring(css.indexOf("@media (max-width: 700px) and (orientation: portrait) {"));
        for (String part : List.of("#top .time { position: fixed; right: 0; bottom: var(--low);", "#base { top: auto; bottom: var(--above);", "#dock { position: fixed; left: 0; right: 0; bottom: 0;"))
            assertTrue(upright.contains(part), part);
    }

    /** The event of the window comes before the map has its new size, and then the picture stays stretched. */
    @Test
    void theMapAsksItsOwnSizeWhenAPhoneTurns() throws IOException {
        String map = page("smallmap.js");
        assertTrue(map.contains("new ResizeObserver(() => MapView.resize()).observe(MapView.canvas)"));
        assertFalse(map.contains("addEventListener(\"resize\""));
    }

    @Test
    void aTapSendsAVillagerToAnUnfinishedOrDamagedBuilding() throws IOException {
        String touch = page("touch.js");
        assertTrue(touch.contains("site.built < 1 || site.hp < Realm.hpOf(site)"));
        assertTrue(touch.contains("needsHands(thing) && units.some(u => u.kind === \"VILLAGER\")"));
    }

    @Test
    void theOldScreenIsGone() throws IOException {
        String index = page("index.html");
        assertFalse(index.contains("<footer"));
        assertFalse(index.contains("id=\"visit\""));
    }

    /** The windows use short class names too, and such a rule once hid the small buttons of the bar. */
    @Test
    void noOtherWindowChangesTheLooksOfTheBar() throws IOException {
        List<String> names = Stream.of(page("townlist.js"), page("studylist.js")).flatMap(text -> found("class: \"(\\w+)\"", text).stream()).distinct()
                .filter(name -> !List.of("tabs", "cost").contains(name)).toList();
        assertTrue(names.contains("raise"), names.toString());
        for (String file : found("href=\"(\\w+\\.css)\"", page("index.html"))) {
            if (file.equals("townlist.css")) continue;
            // A list of names after the id of a part is only for this part.
            String rules = page(file).replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(#\\w+ ):is\\([^)]*\\)", "$1");
            for (String name : names) assertFalse(Pattern.compile("(?m)(^|[},])\\s*\\." + name + "\\s*[,{]").matcher(rules).find(), file + " changes ." + name);
        }
    }

    @Test
    void theBarIsAlwaysThere() throws IOException {
        assertFalse(page("dock.js").contains("buildings"));
        assertFalse(page("townlist.js").contains("Dock.list"));
    }
}
