package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class RealmServerTest {
    private final HttpClient client = HttpClient.newHttpClient();
    @TempDir
    private Path folder;
    private WebServer server;

    @BeforeEach
    void start() throws IOException {
        server = WebServer.realm(0, new Storage(folder), () -> 7, false, false);
        server.start();
    }

    @AfterEach
    void stop() {
        server.close();
        client.close();
    }

    private HttpResponse<String> send(String method, String path) throws Exception {
        URI uri = URI.create("http://localhost:" + server.port() + path);
        return client.send(HttpRequest.newBuilder(uri).method(method, HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
    }

    private String state(String query) throws Exception {
        return send("GET", "/api/realm" + query).body();
    }

    private static String find(String text, String pattern) {
        Matcher m = Pattern.compile(pattern).matcher(text);
        assertTrue(m.find(), pattern);
        return m.group(1);
    }

    private static String townCenter(String state) {
        return find(state, "\"id\":(\\d+),\"owner\":0,\"structure\":\"TOWN_CENTER\"");
    }

    @Test
    void thePageAndItsFilesAreInTheJar() throws Exception {
        assertTrue(send("GET", "/").body().contains("<title>Hearth and Crown</title>"));
        for (String file : List.of("realm.css", "dom.js", "ground.js", "buildings.js", "figures.js", "voices.js", "sound.js", "music.js", "map.js", "panel.js", "hall.js", "missions.js", "merchant.js", "council.js", "main.js", "icon.svg")) {
            assertEquals(200, send("GET", "/" + file).statusCode(), file);
        }
        assertEquals(404, send("GET", "/tactical.js").statusCode(), "the files of the other game are not here");
    }

    @Test
    void theSecondAnswerHasOnlyWhatIsNew() throws Exception {
        String all = state("");
        assertTrue(all.contains("\"rules\":{") && all.contains("\"explored\":") && all.contains("\"BERRIES\""));
        String next = state("?" + find(all, "\"game\":(\\d+)") + "-" + find(all, "\"revision\":(\\d+)"));
        assertFalse(next.contains("\"rules\":{"));
        assertTrue(next.length() < all.length() / 4);
    }

    @Test
    void anOrderChangesTheGameAndABadOneDoesNot() throws Exception {
        String center = townCenter(state(""));
        assertTrue(send("POST", "/api/train/" + center + "/VILLAGER").body().contains("\"ok\":true"));
        assertTrue(state("").contains("\"queue\":[\"VILLAGER\"]"));
        assertTrue(send("POST", "/api/train/" + center + "/ARCHER").body().contains("\"ok\":false"));
        for (String bad : List.of("train/" + center + "/UNICORN", "train/x/VILLAGER", "train", "move/1/2/", "move/NaN/2/1", "build/HOUSE/1", "fly/1", "speed/3", "enter/1", "leave/x/0", "new/3/NORMAL/100", "buy/DRAGONS", "summon/NOBODY", "form/x/1", "send/1", "chest", "wall/1/2/3/1", "propose/1", "propose/1/LOVE", "propose/1/TRUCE/GEMS/5", "give/1", "give/1/GEMS", "answer/1", "route/1", "endpeace/x", "move@80/1/2/1", "move@x-y/1/2/1", "land/NaN/2/1", "land/1/2", "board/x/1", "board/1", "unload/x")) {
            assertEquals(400, send("POST", "/api/" + bad).statusCode(), bad);
        }
        assertEquals(404, send("GET", "/api/train/" + center + "/VILLAGER").statusCode(), "a link cannot give an order");
        assertTrue(state("").contains("\"queue\":[\"VILLAGER\"]"));
    }

    @Test
    void theTownIsThereAgainAfterTheGameCloses() throws Exception {
        send("POST", "/api/speed/0");
        send("POST", "/api/train/" + townCenter(state("")) + "/VILLAGER");
        server.close();
        assertTrue(Files.exists(folder.resolve("realm.sav")));
        start();
        assertTrue(state("").contains("\"queue\":[\"VILLAGER\"]"));
    }

    @Test
    void theOtherTownsHearTheOrdersOfThePage() throws Exception {
        assertTrue(send("POST", "/api/propose/1/TRUCE").body().contains("\"ok\":true"));
        String state = state("");
        assertTrue(state.contains("\"isMine\":true") && state.contains("\"wish\":\"TRUCE\""));
        assertTrue(send("POST", "/api/propose/1/TRUCE/GOLD/100").body().contains("\"ok\":false"), "one offer at a time");
        assertTrue(send("POST", "/api/give/2/FOOD").body().contains("\"ok\":true"));
        assertTrue(send("POST", "/api/answer/3/yes").body().contains("\"ok\":false"), "nobody asked");
        assertTrue(send("POST", "/api/endpeace/1").body().contains("\"ok\":false"), "there is no peace");
        assertTrue(send("POST", "/api/propose/0/TRUCE").body().contains("\"ok\":false"));
        assertTrue(send("POST", "/api/give/100/FOOD").body().contains("\"ok\":false"));
    }

    @Test
    void aWallIsOneOrderAndItsPlaceFollowsTheLand() throws Exception {
        String all = state("");
        send("POST", "/api/speed/0");
        assertTrue(all.contains("\"shift\":[0,0]") && all.contains("\"label\":\"Palisade\""));
        Matcher home = Pattern.compile("\"owner\":0,\"structure\":\"TOWN_CENTER\",\"x\":(\\d+),\"y\":(\\d+)").matcher(all);
        assertTrue(home.find());
        int x = Integer.parseInt(home.group(1)) - 3;
        int y = Integer.parseInt(home.group(2)) + 5;
        String villager = find(all, "\\[(\\d+),0,\"VILLAGER\"");
        // The land is as before, so an order from a page that knows an older land goes to a different place.
        assertTrue(send("POST", "/api/wall@0-0/" + x + "/" + y + "/" + (x + 3) + "/" + y + "/" + villager).body().contains("\"ok\":true"));
        assertTrue(state("").contains("\"structure\":\"WALL\",\"x\":" + (x + 1) + ",\"y\":" + y));
        assertTrue(send("POST", "/api/wall@2-3/" + (x + 2) + "/" + (y + 5) + "/" + (x + 2) + "/" + (y + 5) + "/" + villager).body().contains("\"ok\":true"));
        assertTrue(state("").contains("\"structure\":\"WALL\",\"x\":" + x + ",\"y\":" + (y + 2)));
    }

    @Test
    void thePlayerChoosesThePeopleOfANewGame() throws Exception {
        assertTrue(state("").contains("\"folk\":[\"HEARTH\""));
        assertTrue(send("POST", "/api/new/1/EASY/240/SAND").body().contains("true"));
        assertTrue(state("").contains("\"folk\":[\"SAND\""));
        assertFalse(send("POST", "/api/new/1/EASY/240/NOBODY").body().contains("true"));
        assertTrue(state("").contains("\"folk\":[\"SAND\""), "a bad order changes nothing");
    }

    @Test
    void theOrdersForADungeonArriveAndTellWhyNot() throws Exception {
        String state = state("");
        assertTrue(state.contains("\"dens\"") && state.contains("\"delve\":null"));
        assertTrue(send("POST", "/api/explore/999999/1,2").body().contains("There is no dungeon here."));
        assertTrue(send("POST", "/api/door/0").body().contains("Nobody is in a dungeon."));
        assertTrue(send("POST", "/api/cry").body().contains("false"));
        assertTrue(send("POST", "/api/climb").body().contains("false"));
        assertTrue(send("POST", "/api/door/x").statusCode() >= 400 || send("POST", "/api/door/x").body().contains("false"));
    }

    @Test
    void aNewGameStartsFromZero() throws Exception {
        String old = state("");
        send("POST", "/api/train/" + townCenter(old) + "/VILLAGER");
        send("POST", "/api/new");
        String fresh = state("?" + find(old, "\"game\":(\\d+)") + "-" + find(old, "\"revision\":(\\d+)"));
        assertTrue(fresh.contains("\"rules\":{"), "the page must not keep the old valley");
        assertFalse(fresh.contains("\"queue\":"));
    }

    @Test
    void aTownOfTheFirstVersionMovesToTheWorldWithAllThatItHas() throws Exception {
        server.close();
        try (InputStream save = getClass().getResourceAsStream("/saves/realm-v1.sav")) {
            Files.copy(save, folder.resolve("realm.sav"), StandardCopyOption.REPLACE_EXISTING);
        }
        start();
        String small = state("");
        assertTrue(small.contains("\"canMove\":true") && small.contains("\"size\":96"));
        assertTrue(send("POST", "/api/widen").body().contains("\"ok\":true"));
        assertTrue(Files.isRegularFile(folder.resolve("realm-before-world.sav")), "the old land stays on the disk");
        String large = state("");
        assertTrue(large.contains("\"canMove\":false") && large.contains("\"size\":1200"));
        assertEquals(find(small, "\"people\":(\\d+)"), find(large, "\"people\":(\\d+)"));
        assertTrue(send("POST", "/api/widen").body().contains("\"ok\":false"));
        assertTrue(send("POST", "/api/new/2/EASY/320").body().contains("\"ok\":true"));
        assertTrue(state("").contains("\"size\":320"));
    }

    @Test
    void aBrokenSaveStaysOnTheDisk() throws Exception {
        server.close();
        Files.writeString(folder.resolve("realm.sav"), "not a town");
        start();
        assertTrue(state("").contains("\"TOWN_CENTER\""));
        try (var files = Files.list(folder)) {
            assertTrue(files.anyMatch(f -> {
                try {
                    return Files.size(f) == "not a town".length();
                } catch (IOException e) {
                    return false;
                }
            }));
        }
    }

    @Test
    void thePageShowsTheArenaAndAsksForDuelsAndHelp() throws Exception {
        String state = state("");
        assertTrue(state.contains("\"arena\"") && state.contains("\"duel\":null") && state.contains("\"ranks\""));
        for (String order : List.of("duel/1/0/ODO", "duel/1/1", "blow", "shield", "yield", "arms/1/5")) {
            HttpResponse<String> answer = send("POST", "/api/" + order);
            assertEquals(200, answer.statusCode(), order);
            assertTrue(answer.body().contains("\"ok\":false"), order);
        }
        assertEquals(400, send("POST", "/api/duel/1/0/NOBODY").statusCode());
        assertEquals(200, send("GET", "/arena.js").statusCode());
        for (String file : java.util.List.of("sky.js", "stable.js", "museum.js")) assertEquals(200, send("GET", "/" + file).statusCode());
    }

    /** A phone puts the game on its home screen only with a real picture and a manifest. */
    @Test
    void aPhoneGetsTheIconAndOpensTheGameWithoutBars() throws Exception {
        String index = send("GET", "/").body();
        assertTrue(index.contains("<link rel=\"apple-touch-icon\" href=\"icon.png\">"));
        assertTrue(index.contains("<link rel=\"manifest\" href=\"app.webmanifest\">"));
        HttpResponse<String> manifest = send("GET", "/app.webmanifest");
        assertEquals("application/manifest+json; charset=utf-8", manifest.headers().firstValue("Content-Type").orElse(""));
        assertTrue(manifest.body().contains("\"display\": \"standalone\""));
        URI icon = URI.create("http://localhost:" + server.port() + "/icon.png");
        BufferedImage picture = ImageIO.read(new ByteArrayInputStream(client.send(HttpRequest.newBuilder(icon).build(), HttpResponse.BodyHandlers.ofByteArray()).body()));
        assertEquals(512, picture.getWidth());
        assertEquals(512, picture.getHeight());
    }
}
