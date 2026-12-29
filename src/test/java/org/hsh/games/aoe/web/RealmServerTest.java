package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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
        server = WebServer.realm(0, new Storage(folder), () -> 7);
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
        for (String file : List.of("realm.css", "dom.js", "ground.js", "buildings.js", "figures.js", "sound.js", "map.js", "panel.js", "hall.js", "missions.js", "main.js", "icon.svg")) {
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
        for (String bad : List.of("train/" + center + "/UNICORN", "train/x/VILLAGER", "train", "move/1/2/", "move/NaN/2/1", "build/HOUSE/1", "fly/1", "speed/3", "enter/1", "leave/x/0", "new/3/NORMAL/100", "buy/DRAGONS", "summon/NOBODY", "form/x/1", "send/1", "chest")) {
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
    void aNewGameStartsFromZero() throws Exception {
        String old = state("");
        send("POST", "/api/train/" + townCenter(old) + "/VILLAGER");
        send("POST", "/api/new");
        String fresh = state("?" + find(old, "\"game\":(\\d+)") + "-" + find(old, "\"revision\":(\\d+)"));
        assertTrue(fresh.contains("\"rules\":{"), "the page must not keep the old valley");
        assertFalse(fresh.contains("\"queue\":"));
    }

    @Test
    void aTownOfTheFirstVersionMovesToTheLargeLandWithAllThatItHas() throws Exception {
        server.close();
        try (InputStream save = getClass().getResourceAsStream("/saves/realm-v1.sav")) {
            Files.copy(save, folder.resolve("realm.sav"), StandardCopyOption.REPLACE_EXISTING);
        }
        start();
        String small = state("");
        assertTrue(small.contains("\"isSmall\":true") && small.contains("\"size\":96"));
        assertTrue(send("POST", "/api/widen").body().contains("\"ok\":true"));
        String large = state("");
        assertTrue(large.contains("\"isSmall\":false") && large.contains("\"size\":240"));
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
}
