package org.hsh.games.aoe.web;

import org.hsh.games.aoe.realm.Jubilee;
import org.hsh.games.aoe.realm.Ornament;
import org.hsh.games.aoe.realm.Power;
import org.hsh.games.aoe.realm.Stall;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** What comes and goes in the town in 3D: powers, camps, ornaments, toys, and the places of the story. */
class DeepShowPageTest {
    @Test
    @DisplayName("Each power of a hero has its show in 3D")
    void eachPowerHasItsShow() throws IOException {
        Set<String> shows = entries(part("town3powers.js", "const SHOWS = {"));
        for (Power power : Power.values()) assertTrue(shows.contains(power.name()), "no show for " + power);
    }

    @Test
    @DisplayName("Each camp with a deal has its form in 3D")
    void eachCampHasItsForm() throws IOException {
        Set<String> forms = entries(part("town3camps.js", "const FORMS = {"));
        for (Stall stall : Stall.values()) assertTrue(forms.contains(stall.name()), "no camp for " + stall);
    }

    @Test
    @DisplayName("Each ornament of the town has its form in 3D, and a click finds it")
    void eachOrnamentHasItsForm() throws IOException {
        Set<String> forms = entries(text("town3charms.js") + text("town3statues.js") + text("town3far.js"));
        for (Ornament ornament : Ornament.values()) assertTrue(forms.contains(ornament.name()), "no form for " + ornament);
        assertTrue(text("town3charms.js").contains("thing: p"), "a click must find the ornament");
    }

    @Test
    @DisplayName("Each game of an event has its play and its end in 3D, and a click finds the same parts as in 2D")
    void eachGameHasItsPlayAndItsEnd() throws IOException {
        Set<String> play = entries(part("town3toys.js", "const PLAY = {"));
        Set<String> end = entries(part("town3toys.js", "const END = {"));
        for (Jubilee event : Jubilee.values()) {
            assertTrue(play.contains(event.name()), "no game for " + event);
            assertTrue(end.contains(event.name()), "no end for " + event);
        }
        assertTrue(text("toys.js").contains("Town3.stage ? [t, ...Town3.beside("), "the click of a toy needs the camera of 3D");
    }

    @Test
    @DisplayName("Each place of the story is in 3D")
    void eachPlaceOfTheStoryIsThere() throws IOException {
        String drawn = text("storyland.js").split("const DRAWN = \\{")[1].split("}")[0];
        String deep = text("town3story.js");
        Set<String> props = names(drawn);
        assertTrue(props.size() > 10);
        for (String prop : props) assertTrue(deep.contains(prop + ": "), "no place for " + prop);
    }

    @Test
    @DisplayName("A place with fish is easy to see in 3D, and a click on its medal finds it")
    void fishAreEasyToSee() throws IOException {
        String shoals = text("town3shoals.js");
        for (String show : List.of("swim(", "jump(", "gulls(", "\"WAVE\"")) assertTrue(shoals.contains(show), show);
        String signs = text("town3signs.js");
        assertTrue(text("sitesigns.js").contains("\n    FISH: ["), "a medal with a fish");
        assertTrue(signs.contains("Realm.nodes.has(site.id)"), "a click on the medal finds the fish");
    }

    /** The lines from a start to the end of its block. */
    private static String part(String file, String start) throws IOException {
        String text = text(file);
        int from = text.indexOf(start);
        assertTrue(from >= 0, file + " has no " + start);
        return text.substring(from, text.indexOf("\n  };", from));
    }

    private static Set<String> entries(String text) {
        return found("(?m)^    ([A-Z_]{3,})[(:]", text);
    }

    private static Set<String> names(String text) {
        return found("([A-Z_]{3,}):", text);
    }

    private static Set<String> found(String pattern, String text) {
        return Pattern.compile(pattern).matcher(text).results().map((MatchResult m) -> m.group(1)).collect(Collectors.toSet());
    }

    private static String text(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            assertNotNull(in, file);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
