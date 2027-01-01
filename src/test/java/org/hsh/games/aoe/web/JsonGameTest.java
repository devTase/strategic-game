package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.realm.Kind;
import org.hsh.games.aoe.realm.Realm;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** The game for an agent: lines of words in, lines of JSON out. */
class JsonGameTest {
    /** A small map without rivals, because most of the rules here do not need a world. */
    private static final String SMALL = "new 0 NORMAL 240";
    private static final String TOMORROW = "The next gift comes tomorrow.";
    /** One word for each part in the list of the orders. */
    private static final Map<String, String> WORDS = Map.ofEntries(Map.entry("STRUCTURE", "HOUSE"), Map.entry("KIND", "MILITIA"), Map.entry("CRAFT", "BLADES"), Map.entry("STUFF", "FOOD"), Map.entry("RESEARCH", "DRILL_BOOKS"),
            Map.entry("HERO", "ODO"), Map.entry("HEROES", "ODO,BERTA"), Map.entry("SLOT", "WEAPON"), Map.entry("PART", "IRON"), Map.entry("RARITY", "RARE"), Map.entry("MEDAL", "BUILDER"), Map.entry("BEAST", "WOLF"),
            Map.entry("WISH", "TRUCE"), Map.entry("ARM", "FOOT"), Map.entry("WILL", "HOLD"), Map.entry("name", "Ada"), Map.entry("face", "sign:star"));

    @TempDir
    private Path folder;
    private long today = 20_000;

    private JsonGame start(String name) {
        return new JsonGame(new Storage(folder.resolve(name)), () -> 7, () -> today, false);
    }

    private List<String> play(String name, String... lines) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        start(name).run(new BufferedReader(new StringReader(String.join("\n", lines))), new PrintStream(out, true, StandardCharsets.UTF_8));
        return out.toString(StandardCharsets.UTF_8).lines().toList();
    }

    private static String first(String json, String pattern) {
        var found = Pattern.compile(pattern).matcher(json);
        assertTrue(found.find(), () -> pattern + " is not in " + json);
        return found.group(1);
    }

    @Test
    void theStateOfANewGameShowsTheTownOfTheStart() {
        String state = start("a").answer("state");
        assertTrue(state.startsWith("{\"seconds\":0,\"season\":\"SPRING\",\"age\":\"DARK\",\"level\":1,\"stock\":{\"FOOD\":200,\"WOOD\":200,\"GOLD\":100,\"STONE\":200},\"gems\":0,\"people\":5,\"room\":5,"), state);
        assertTrue(state.matches(".*\"villagers\":\\{\"IDLE\":\\[\\d+,\\d+,\\d+,\\d+]},\"units\":\\{\"SCOUT\":\\[\\d+]},\"heroes\":\\[].*"), state);
        assertTrue(state.contains("\"structure\":\"TOWN_CENTER\"") && state.contains("\"label\":\"Send villagers to the berries\""), state);
        assertTrue(state.endsWith("\"isFallen\":false}"), state);
    }

    /** The home of the user is a folder of the test, so a mistake here cannot change a real game. */
    @Test
    void withoutAGameFolderTheJsonModeDoesNotStart() throws Exception {
        ProcessBuilder command = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Duser.home=" + folder, "-cp", "target/classes", "org.hsh.games.aoe.Game", "--json");
        command.environment().remove("NEON_HOME");
        Process process = command.redirectInput(ProcessBuilder.Redirect.from(Files.createFile(folder.resolve("empty")).toFile())).redirectError(folder.resolve("errors").toFile()).start();
        assertTrue(process.waitFor(30, TimeUnit.SECONDS));
        assertEquals(2, process.exitValue());
        assertEquals(0, process.getInputStream().readAllBytes().length);
        assertTrue(Files.readString(folder.resolve("errors")).contains("NEON_HOME"));
        assertFalse(Files.exists(folder.resolve(".neon-rebellion")));
    }

    @Test
    void aLineThatIsNotAnOrderIsRefusedAndTheGameGoesOn() throws IOException {
        List<String> answers = play("a", "fly 3", "", "orders");
        assertEquals(2, answers.size());
        assertEquals("{\"ok\":false,\"text\":\"Unknown order: fly\"}", answers.getFirst());
        for (String order : List.of("gather <", "build <", "train <")) assertTrue(answers.getLast().contains("\"" + order), order);
    }

    @Test
    void aWrongWordIsNamed() {
        JsonGame game = start("a");
        assertEquals("{\"ok\":false,\"text\":\"There is no Kind with the name CAT.\"}", game.answer("train 1 CAT"));
        assertEquals("{\"ok\":false,\"text\":\"\\\"x\\\" is not a number.\"}", game.answer("gather x 1"));
        assertEquals("{\"ok\":false,\"text\":\"The order is too short.\"}", game.answer("gather 1"));
    }

    @Test
    void theSameLinesOverSeveralCallsGiveTheSameAnswers() throws IOException {
        String state = start("look").answer("state");
        String berries = first(start("look").answer("near BERRIES"), "\"id\":(\\d+)");
        String[] lines = {"gather " + berries + " " + first(state, "\"IDLE\":\\[(\\d+,\\d+)"), "train " + first(state, "\"buildings\":\\[\\{\"id\":(\\d+)") + " VILLAGER", "wait 40", "state", "wait 40", "view units"};
        List<String> several = new ArrayList<>(play("b", lines[0], lines[1], lines[2]));
        several.addAll(play("b", lines[3], lines[4]));
        several.addAll(play("b", lines[5]));
        assertEquals(play("a", lines), several);
        assertTrue(several.get(4).contains("\"FOOD\":[") && several.get(4).contains("\"isWaiting\":true"), several.get(4));
    }

    @Test
    void theRealClockDoesNotChangeTheTown() throws IOException {
        List<String> before = play("a", SMALL, "gift", "wait 5");
        assertTrue(before.get(1).contains("true"));
        today += 2;
        List<String> after = play("a", "state", "gift");
        assertEquals(before.getLast().replaceFirst(",\"news\":.*", "}"), after.getFirst());
        assertEquals("{\"ok\":false,\"text\":\"" + TOMORROW + "\"}", after.getLast());
    }

    @Test
    void waitMovesTheTimeAndTellsTheNews() {
        JsonGame game = start("a");
        game.answer(SMALL);
        String state = game.answer("state");
        game.answer("train " + first(state, "\"buildings\":\\[\\{\"id\":(\\d+)") + " VILLAGER");
        String later = game.answer("wait 60");
        assertTrue(later.startsWith("{\"seconds\":60,"), later);
        assertEquals(1, later.split("Build more houses\\.", -1).length - 1, later);
        assertTrue(later.contains("\"tone\":\"ALARM\"") || later.contains("\"tone\":\"NEWS\""), later);
        assertFalse(game.answer("wait 1").contains("Build more houses."), "old news come again");
    }

    @Test
    void waitTakesOnly1To3600Seconds() {
        JsonGame game = start("a");
        game.answer(SMALL);
        for (String line : List.of("wait 0", "wait 3601", "wait -1", "wait")) assertTrue(game.answer(line).startsWith("{\"ok\":false,"), line);
        assertTrue(game.answer("wait 1").startsWith("{\"seconds\":1,"));
        assertTrue(game.answer("wait 3600").startsWith("{\"seconds\":3601,"));
    }

    @Test
    void theNextDayBringsANewGift() {
        JsonGame game = start("a");
        assertTrue(game.answer("gift").contains("true"));
        assertTrue(game.answer("gift").contains(TOMORROW));
        assertTrue(game.answer("day").startsWith("{\"seconds\":0,"));
        assertTrue(game.answer("gift").contains("true"));
    }

    @Test
    void nearAndPlaceFindThingsAndDoNotChangeTheGame() {
        JsonGame game = start("a");
        String before = game.answer("state");
        String trees = game.answer("near TREE");
        List<Integer> places = Pattern.compile("\"[xy]\":(\\d+)").matcher(trees).results().map(m -> Integer.parseInt(m.group(1))).toList();
        assertEquals(10, places.size(), trees);
        assertTrue(game.answer("near CAT").contains("There is no Kind with the name CAT."));
        String house = game.answer("place HOUSE");
        String dock = game.answer("place DOCK");
        assertEquals("{\"ok\":false,\"text\":\"There is no place for this building in a distance of 25 tiles.\"}", dock);
        assertEquals("{\"ok\":false,\"text\":\"You need the Feudal Age.\"}", game.answer("place STABLE"));
        assertEquals(before, game.answer("state"));
        String villager = first(before, "\"IDLE\":\\[(\\d+)");
        assertEquals("{\"ok\":true,\"text\":\"\"}", game.answer("build HOUSE " + first(house, "\"x\":(\\d+)") + " " + first(house, "\"y\":(\\d+)") + " " + villager));
    }

    /** From the place of a thing, this thing is the first one. */
    @Test
    void nearBeginsAtThePlaceInTheLine() {
        JsonGame game = start("a");
        String last = Pattern.compile("\\{\"id\":(\\d+),\"x\":(\\d+),\"y\":(\\d+)[^}]*}]").matcher(game.answer("near TREE")).results().map(m -> m.group(1) + " " + m.group(2) + " " + m.group(3)).findFirst().orElseThrow();
        String[] tree = last.split(" ");
        assertEquals(tree[0], first(game.answer("near TREE " + tree[1] + " " + tree[2]), "\"id\":(\\d+)"));
        String place = game.answer("place HOUSE " + tree[1] + " " + tree[2]);
        assertTrue(Math.abs(Integer.parseInt(first(place, "\"x\":(\\d+)")) - Integer.parseInt(tree[1])) <= 3, place);
        assertTrue(Math.abs(Integer.parseInt(first(place, "\"y\":(\\d+)")) - Integer.parseInt(tree[2])) <= 3, place);
    }

    @Test
    void viewGivesAPartOfThePageDataAndShortensALongPart() {
        JsonGame game = start("a");
        String names = game.answer("view");
        assertTrue(names.contains("\"rules\"") && names.contains("\"story\""), names);
        String rules = game.answer("view rules");
        assertTrue(rules.startsWith("{\"isShort\":true,") && rules.contains("\"structures\"") && rules.length() < 2000, rules);
        String house = game.answer("view rules.structures.HOUSE");
        assertTrue(house.startsWith("{\"value\":{\"label\":\"House\"") && house.contains("\"price\":[0,25,0,0]"), house);
        assertEquals("{\"value\":25}", game.answer("view rules.structures.HOUSE.price.1"));
        assertTrue(game.answer("view nodes").matches("\\{\"count\":\\d+,\"first\":\\[(\\[[^]]*],?){10}],\"isShort\":true}"));
        assertEquals("{\"count\":1440000,\"isShort\":true}", game.answer("view rules.land"));
        assertEquals("{\"value\":null}", game.answer("view tale"));
        for (String path : List.of("nothing", "rules.nothing", "stock.4", "stock.x", "tick.1")) assertTrue(game.answer("view " + path).startsWith("{\"ok\":false,\"text\":\"There is no part "), path);
    }

    @Test
    void anOrderGivesTheSameAnswerAsOnThePage() {
        JsonGame game = start("a");
        RealmGame page = new RealmGame(new Storage(folder.resolve("page")), () -> 7, false);
        String centre = first(game.answer("state"), "\"buildings\":\\[\\{\"id\":(\\d+)");
        for (String kind : List.of("VILLAGER", "GALLEON")) assertEquals(page.act(List.of("train", centre, kind)), game.answer("train " + centre + " " + kind));
        assertTrue(game.answer("train " + centre + " GALLEON").contains("This building does not train that unit."));
        assertTrue(game.answer("state").contains("\"FOOD\":150") && game.answer("state").contains("\"queue\":["));
    }

    @Test
    void textInDoubleQuotesIsOnePartOfAnOrder() {
        JsonGame game = start("a");
        assertTrue(game.answer("introduce \"Ada Hill\" sign:star").contains("true"));
        assertEquals("{\"value\":\"Ada Hill\"}", game.answer("view me.name"));
    }

    @Test
    void speedAndTheOrdersOfAnAdminAreRefusedInANormalGame() {
        JsonGame game = start("a");
        assertEquals("{\"ok\":false,\"text\":\"Time moves only with wait.\"}", game.answer("speed 4"));
        for (String line : List.of("levy MILITIA", "complete")) assertEquals("{\"ok\":false,\"text\":\"Only an admin can do this.\"}", game.answer(line));
    }

    @Test
    void anAdminGetsSoldiersAndNeverNeedsMore() {
        JsonGame game = new JsonGame(new Storage(folder), () -> 7, () -> today, true);
        assertTrue(game.answer("state").contains("\"FOOD\":99999"));
        assertTrue(game.answer("levy MILITIA").contains("true"));
        String state = game.answer("state");
        assertEquals(100, first(state, "\"MILITIA\":\\[([\\d,]+)]").split(",").length);
        String centre = first(state, "\"buildings\":\\[\\{\"id\":(\\d+)");
        game.answer("train " + centre + " VILLAGER");
        assertTrue(game.answer("wait 1").contains("\"FOOD\":99999"));
    }

    @Test
    void theAnswersHideWhatThePlayerCannotSee() {
        JsonGame game = start("a");
        // The rivals have villagers from the start, and all of them are far away.
        assertEquals("{\"near\":[]}", game.answer("near VILLAGER"));
        assertEquals("{\"near\":[]}", game.answer("near SCOUT"));
        assertTrue(game.answer("state").contains("\"dangers\":[]"));
        String own = game.answer("state") + game.answer("view units");
        assertEquals(Set.of("0", "-1"), Pattern.compile("\\[\\d+,(-?\\d+),\"").matcher(own).results().map(m -> m.group(1)).collect(Collectors.toSet()));
    }

    @Test
    void aNewGameBeginsWithItsFirstDay() {
        JsonGame game = start("a");
        game.answer("gift");
        assertTrue(game.answer("new 2 HARD 240 NORTH").contains("true"));
        assertTrue(game.answer("gift").contains("true"));
        assertEquals("{\"value\":" + Realm.SIZE + "}", game.answer("view size"));
    }

    /** A new order of the page must also be in the list for the agents. */
    @Test
    void theListHasEachOrderOfThePage() throws IOException {
        Set<String> expected = new TreeSet<>();
        for (String file : List.of("RealmGame", "Campaign")) expected.addAll(cases(file));
        expected.removeAll(Set.of("speed", "welcome", "clan"));
        for (String order : cases("Fellows")) expected.add("clan " + order);
        Set<String> listed = OrderList.ORDERS.stream().map(o -> o.startsWith("clan ") ? o.replaceFirst("^(clan \\w+).*", "$1") : o.split("[ :]")[0]).collect(Collectors.toCollection(TreeSet::new));
        // These two have no case of their own.
        expected.addAll(Set.of("govern", "step"));
        assertEquals(expected, listed);
    }

    private static List<String> cases(String file) throws IOException {
        String source = Files.readString(Path.of("src/main/java/org/hsh/games/aoe/web", file + ".java"));
        return Pattern.compile("case ((?:\"\\w+\"(?:, )?)+) ->").matcher(source).results().map(MatchResult::group).flatMap(c -> Stream.of(c.split("\""))).filter(w -> w.matches("[a-z]+")).filter(w -> !w.equals("case")).toList();
    }

    /** The game understands each line of the list, with and without the parts in brackets. Most of them are refused for a reason of the game. */
    @Test
    void theGameUnderstandsEachOrderOfTheList() {
        RealmGame game = new RealmGame(new Storage(folder), () -> 7, false);
        game.act(List.of(SMALL.split(" ")));
        for (String order : OrderList.ORDERS) {
            if (order.startsWith("new ")) continue;
            String pattern = order.replaceFirst(": .*", "");
            for (String line : List.of(pattern.replaceAll(" \\[[^]]*]", ""), pattern.replaceAll("\\[([^]]*)]", "<$1>"))) {
                String words = Pattern.compile("<([^>]*)>").matcher(line).replaceAll(m -> word(m.group(1)));
                assertDoesNotThrow(() -> game.act(List.of(words.split(" "))), words);
            }
        }
    }

    private static String word(String part) {
        if (part.contains(" or ") && !part.matches(".*(unit|site|node|farm|deal|battalion|squad|town) or.*|.* or 0")) return part.split(" or ")[0];
        return switch (part) {
            case "CHOICE", "BOON", "ODDS", "FORMATION", "WEAVE", "EMBLEM" -> firstOf(part);
            default -> WORDS.getOrDefault(part, "1");
        };
    }

    private static String firstOf(String type) {
        try {
            return Class.forName(Kind.class.getPackageName() + "." + type.charAt(0) + type.substring(1).toLowerCase()).getEnumConstants()[0].toString();
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
    }
}
