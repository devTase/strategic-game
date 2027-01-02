package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.realm.Kind;
import org.hsh.games.aoe.realm.Structure;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** The files of the town in 3D. A browser must prove the picture itself. */
class DeepTownPageTest {
    @TempDir
    private Path folder;
    private List<String> files;

    @BeforeEach
    void list() {
        files = new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false).files();
    }

    @Test
    @DisplayName("The main map opens in 2D and loads no 3D file")
    void theMainMapOpensFlatAndLoadsNoDeepFile() throws IOException {
        String index = text("index.html");
        List<String> late = late();
        assertTrue(late.size() >= 10, "the town has its own files");
        for (String file : late) {
            assertFalse(index.contains("src=\"" + file + "\""), file);
            assertTrue(files.contains(file), file);
        }
        assertEquals(files.stream().filter(f -> f.matches("town3[a-z]+\\.js")).sorted().toList(), late, "a file that nobody loads");
        assertTrue(text("town3.js").contains("isWanted = read() === \"deep\""), "2D is the view of a new player");
        assertTrue(index.indexOf("src=\"war3.js\"") < index.indexOf("src=\"town3.js\""));
        assertTrue(index.indexOf("src=\"town3.js\"") < index.indexOf("src=\"main.js\""));
    }

    @Test
    @DisplayName("What the player chose has a line around its own form in 3D, and no circle")
    void theChosenThingHasALineAroundItsForm() throws IOException {
        assertTrue(text("war3.js").contains("stencil: true"), "the line needs the stencil");
        assertTrue(text("town3stage.js").contains("this.outline.things(this)"));
        assertTrue(text("town3folk.js").contains("this.outline?.person("));
        assertTrue(line("town3marks.js", "this.circle(unit.x").contains("!Town3.hasModel(unit)"), "only a picture without a model keeps its circle");
        assertFalse(text("town3marks.js").contains("this.square(site.x"));
    }

    @Test
    @DisplayName("Smoke comes from some houses only, and never from the castle")
    void onlySomeHousesHaveSmoke() throws IOException {
        assertTrue(line("town3things.js", "this.breathe(group, one, ").contains("one.seed < LIT"));
        for (String line : text("town3castle.js").lines().filter(l -> l.contains("m.vent(")).toList()) assertTrue(line.contains(", .32, 1)"), "only torches");
    }

    @Test
    @DisplayName("The night of the red moon has its own light in 3D, and nothing lies over the town")
    void theRedNightDoesNotHideTheTown() throws IOException {
        assertTrue(line("town3marks.js", "Sky.draw(").contains("ratio, [], true)"), "the canvas above the town stays clear");
        assertTrue(line("sky.js", "if (night &&").contains("!isDeep"));
        assertTrue(line("town3stage.js", "dusk(seconds) {").contains("this.sky.dim("));
        assertTrue(text("town3paint.js").contains("totalEmissiveRadiance"), "light in the windows");
    }

    @Test
    @DisplayName("Each building in 3D has a medal with a sign, but not the walls and the farms")
    void eachBuildingHasAMedal() throws IOException {
        String signs = text("sitesigns.js").split("const PLAIN")[0];
        Set<Structure> without = EnumSet.of(Structure.FARM, Structure.WALL, Structure.GATE, Structure.SPIKES, Structure.BLACK_TOWER, Structure.RUIN);
        for (Structure structure : Structure.values()) {
            assertEquals(!without.contains(structure), signs.contains("\n    " + structure + ": ["), structure.name());
        }
        assertTrue(line("town3stage.js", "this.pickUnit(sx, sy, accepts)").contains("return unit; const medal"), "people first");
        assertTrue(line("town3stage.js", "this.pickUnit(sx, sy, accepts)").contains("Town3.Signs.hit("), "a click on a medal finds its building");
    }

    @Test
    @DisplayName("Each building in 3D stands on its tiles with its own look")
    void eachBuildingHasItsOwnLook() throws IOException {
        String works = text("town3works.js") + text("town3great.js") + text("town3yards.js");
        String things = text("town3things.js");
        Set<Structure> others = EnumSet.of(Structure.TENT, Structure.BLACK_TOWER, Structure.RUIN);
        for (Structure structure : Structure.values()) {
            boolean isOwn = Pattern.compile("\n    " + structure + "\\(m\\b").matcher(works).find();
            assertTrue(isOwn || others.contains(structure) || things.contains("\"" + structure + "\"") || structure == Structure.SPIKES, "no look for " + structure);
        }
    }

    @Test
    @DisplayName("Archers walk on the high walls of stone, and only the picture has them")
    void archersWalkOnTheHighWalls() throws IOException {
        String walls = text("town3walls.js");
        List<Double> high = Pattern.compile("[0-9.]+").matcher(walls.split("HIGH = \\[")[1].split("]")[0]).results().map(m -> Double.valueOf(m.group())).toList();
        assertEquals(5, high.size(), "one height for each look");
        for (int step = 2; step < 5; step++) assertTrue(high.get(step) >= 7, "a wall of stone is as high as four people");
        String watch = text("town3watch.js");
        assertTrue(watch.contains("Town3.walls.floorOf("), "the guards stand on the wall");
        assertFalse(watch.contains("Main.order"), "a guard of the picture gives no order");
        assertEquals(1, watch.lines().filter(l -> l.contains("Realm.units")).count(), "a guard of the picture is not a unit, and only the alarm looks at the enemies");
        assertTrue(line("town3watch.js", "crew(site, many)").contains("site.owner === OWN ? (site.guards ?? [])"), "in the own town all soldiers on walls are real");
    }

    @Test
    @DisplayName("A gate has two high doors with an open and a closed look")
    void aGateHasTwoHighDoors() throws IOException {
        String gate = text("town3gate.js");
        assertEquals(2, gate.split("leaf\\(m, s, ", -1).length - 1, "one pair for wood, one for stone");
        assertTrue(gate.contains("if (isOpen) hinge.multiply("));
    }

    @Test
    @DisplayName("The villagers in 3D show the work that they do")
    void theVillagersShowTheWorkThatTheyDo() throws IOException {
        String figures = new String(bytes("war3/figures.bin"), StandardCharsets.ISO_8859_1);
        String folk = text("town3folk.js");
        for (String clip : List.of("CHOP", "MINE", "REAP", "SOW", "BUILD", "KNEEL", "CARRY", "EAT")) {
            assertTrue(figures.contains("\"" + clip + "\""), "no movement for " + clip);
            assertTrue(folk.contains("\"" + clip + "\""), "nobody uses " + clip);
        }
        for (String model : find("\\.\\.\\.list\\(\"([A-Z]+)\"", folk)) assertTrue(figures.contains("\"" + model + "\""), "no model " + model);
    }

    @Test
    @DisplayName("The lurker is a person in 3D and not a flat picture")
    void theLurkerIsAPersonInDeep() throws IOException {
        String folk = text("town3folk.js");
        assertTrue(line("town3folk.js", "STAFF = new Set(").contains("\"LURKER\""));
        assertTrue(folk.contains("\"CART\", \"LURKER\""), "he has a body");
        String figures = new String(bytes("war3/figures.bin"), StandardCharsets.ISO_8859_1);
        for (String clip : List.of("WANDER", "LEAN")) assertTrue(figures.contains("\"" + clip + "\"") && folk.contains("\"" + clip + "\""), clip);
    }

    @Test
    @DisplayName("Each person, animal and monster has a body in 3D and is not a flat picture")
    void eachKindHasABody() throws IOException {
        String bodies = line("town3folk.js", "list(\"WORKER\"") + line("town3folk.js", "list(\"BOW\"") + line("town3folk.js", "STAFF = new Set(");
        String beasts = text("town3beasts.js");
        String fleet = text("town3fleet.js");
        for (Kind kind : Kind.values()) {
            boolean isBeast = beasts.contains(" " + kind + ": beast(");
            assertTrue(isBeast || bodies.contains("\"" + kind + "\"") || fleet.contains(kind + ":"), "no body for " + kind);
        }
    }

    @Test
    @DisplayName("Each animal and monster has its model with all movements")
    void eachBeastHasItsModel() throws IOException {
        assertTrue(files.contains("war3/beasts.bin"));
        String models = head("war3/beasts.bin");
        List<String> used = find("beast\\(\"([A-Z_]+)\"", text("town3beasts.js"));
        assertTrue(used.size() > 30, "the animals, giants, bosses and birds have their own models");
        for (String model : used) assertTrue(models.contains("\"" + model + "\":{\"bones\""), "no model " + model);
        for (String clip : List.of("STAND", "WALK", "HIT", "DIE")) assertEquals(used.size(), countOf(clip, models), "each model can " + clip);
        assertEquals(used.size() - 1, countOf("RUN", models), "only the great dragon flies and does not run");
    }

    private static int countOf(String clip, String models) {
        return models.split("\"name\":\"" + clip + "\"", -1).length - 1;
    }

    @Test
    @DisplayName("The great dragon flies from place to place, and its fire comes from its mouth")
    void theGreatDragonFliesAndBreathesFire() throws IOException {
        String dragon = line("town3beasts.js", "DRAGON: beast(");
        assertTrue(dragon.contains("leap:") && dragon.contains("mouth:"));
        assertTrue(line("town3marks.js", "isFire(s.by)").contains("this.stage.breathe("));
        assertTrue(line("town3stage.js", "this.breaths) for").contains("this.air.blow("));
    }

    @Test
    @DisplayName("A tame animal of 3D grows with its stage")
    void aTameAnimalGrows() throws IOException {
        assertTrue(line("town3beasts.js", "const sizeOf").contains("GROWN[unit.stage]"));
        assertTrue(line("town3folk.js", "let one = this.people.get").contains("one.stage === unit.stage"), "a new stage gives a new look");
    }

    @Test
    @DisplayName("Both buttons of the mouse together turn the camera in the town and in the battle")
    void bothButtonsTurnTheCamera() throws IOException {
        String town = text("town3.js");
        assertTrue(town.contains("(e.buttons & BOTH) !== BOTH"));
        assertTrue(town.contains("new PointerEvent(\"pointercancel\""), "the first button gives no order");
        assertTrue(text("warfield.js").contains("(e.buttons & 3) === 3"));
    }

    @Test
    @DisplayName("Each ship and cart has a form in 3D")
    void eachShipAndCartHasAForm() throws IOException {
        String fleet = text("town3fleet.js");
        for (String kind : find("\"([A-Z_]+)\"", line("figures.js", "SHIPS = new Set(").split("SHIPS = new Set")[1])) assertTrue(fleet.contains(kind + ":"), kind);
        for (String kind : List.of("RAM", "CANNON", "CART")) assertTrue(fleet.contains(kind + ":"), kind);
    }

    /** All other functions of the map must work in 3D too, because the page calls them on the same object. */
    @Test
    @DisplayName("The orders in the turned 3D town do the same as in 2D")
    void theDeepMapHasEachFunctionWithAPlace() throws IOException {
        String town = text("town3.js");
        Set<String> same = Set.of("noise", "signOf", "fit", "ageOf", "camera", "canvas", "soundOf");
        String names = line("map.js", "  return { start, stretch");
        for (String part : names.substring(names.indexOf("{ ") + 2).split(", ")) {
            String name = part.split(":")[0];
            if (!same.contains(name)) assertTrue(Pattern.compile("\n    " + name + "[(:]").matcher(town).find(), name + " works only in 2D");
        }
    }

    @Test
    @DisplayName("A 3D file of the town that does not load keeps the 2D town")
    void aFaultKeepsTheFlatTown() throws IOException {
        String town = text("town3.js");
        assertTrue(town.contains("catch (error) { files = null; fail(error); }"));
        assertTrue(town.contains("Object.assign(MapView, flat"));
        assertTrue(text("topbar.js").contains("!phone.matches && Town3.button()"), "the bar at the top has the button");
        assertTrue(text("panel.js").contains("Topbar.isPhone && Town3.button("), "the menu of a phone has it");
        assertTrue(line("town3.js", "const button").contains("War3.isPossible &&"), "no button without WebGL 2");
    }

    private static List<String> late() throws IOException {
        return find("\"([a-z0-9.]+\\.js)\"", line("town3.js", "PARTS = ["));
    }

    private static String line(String file, String part) throws IOException {
        return text(file).lines().filter(l -> l.contains(part)).findFirst().orElseThrow(() -> new AssertionError(file + " has no " + part));
    }

    private static List<String> find(String pattern, String text) {
        return List.copyOf(new TreeSet<>(Pattern.compile(pattern).matcher(text).results().map((MatchResult m) -> m.group(1)).toList()));
    }

    private static String text(String file) throws IOException {
        return new String(bytes(file), StandardCharsets.UTF_8);
    }

    /** The text at the start of a file with models: the names of the models, their movements and the places of the numbers. */
    private static String head(String file) throws IOException {
        byte[] all = bytes(file);
        int length = ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN).getInt();
        return new String(all, Integer.BYTES, length, StandardCharsets.UTF_8);
    }

    private static byte[] bytes(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            assertNotNull(in, file);
            return in.readAllBytes();
        }
    }
}
