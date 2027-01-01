package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** The files of the great battle in 3D. A browser must prove the picture itself. */
class DeepBattlePageTest {
    private static final String LIBRARY = "three.min.js";

    private final HttpClient client = HttpClient.newHttpClient();
    @TempDir
    private Path folder;
    private WebServer server;
    private List<String> files;

    @BeforeEach
    void start() throws IOException {
        files = new RealmGame(new Storage(folder), () -> 7, () -> 1_700_000_000_000L, false).files();
        server = WebServer.realm(0, new Storage(folder), () -> 7, false, false);
        server.start();
    }

    @AfterEach
    void stop() {
        server.close();
        client.close();
    }

    @Test
    @DisplayName("The server sends only the files of its list and does not change them")
    void theServerSendsOnlyTheFilesOfItsListAndDoesNotChangeThem() throws Exception {
        for (String file : assets()) {
            HttpResponse<byte[]> answer = get(file);
            assertEquals(200, answer.statusCode(), file);
            assertArrayEquals(bytes(file), answer.body(), file);
            String type = file.endsWith(".webp") ? "image/webp" : "application/octet-stream";
            assertEquals(type, answer.headers().firstValue("Content-Type").orElseThrow(), file);
        }
        assertEquals("text/javascript; charset=utf-8", get("war3.js").headers().firstValue("Content-Type").orElseThrow());
        assertEquals(404, get("war3/LICENSES.md").statusCode());
        assertEquals(404, get("war3/../../saves/realm.sav").statusCode());
    }

    @Test
    @DisplayName("Each 3D model and picture has its licence in the repository")
    void eachModelAndPictureHasItsLicence() throws IOException {
        String licences = text("war3/LICENSES.md");
        assertTrue(assets().size() >= 10);
        for (String file : assets()) assertTrue(licences.contains("`" + file.substring("war3/".length()) + "`"), file);
        assertTrue(licences.contains("`" + LIBRARY + "`") && licences.contains("Permission is hereby granted"));
    }

    @Test
    @DisplayName("The first great battle opens in 3D without the internet")
    void theFirstGreatBattleOpensWithoutTheInternet() throws IOException {
        for (String file : deepScripts()) assertFalse(text(file).contains("://"), file);
        String users = text("war3land.js") + text("war3crowd.js") + text("town3paint.js") + text("town3beasts.js");
        for (String file : assets()) {
            String name = file.substring(file.lastIndexOf('/') + 1).replace(".webp", "");
            assertTrue(users.contains("\"" + name + "\"") || users.contains(file), "nobody uses " + file);
        }
    }

    @Test
    @DisplayName("The main map does not load the 3D files")
    void theMainMapDoesNotLoadTheDeepFiles() throws IOException {
        String index = text("index.html");
        List<String> late = find("\"([a-z0-9.]+\\.js)\"", text("war3.js").lines().filter(l -> l.contains("PARTS = [")).findFirst().orElseThrow());
        assertEquals(9, late.size());
        for (String file : late) {
            assertFalse(index.contains("src=\"" + file + "\""), file);
            assertTrue(files.contains(file), file);
        }
        for (String file : List.of("war3.js", "warlens.js")) assertTrue(index.contains("src=\"" + file + "\""), file);
    }

    /** The library has only the parts that the page uses, so a new name needs a new build with `tools/war3`. */
    @Test
    void theLibraryHasEachPartThatThePageUses() throws IOException {
        String library = text(LIBRARY);
        for (String file : deepScripts()) {
            for (String name : find("THREE\\.([A-Za-z0-9]+)", text(file))) assertTrue(library.contains(name + ":()=>"), file + " uses THREE." + name);
        }
    }

    @Test
    @DisplayName("The soldiers in 3D show what their battalion does")
    void eachArmAndPostureHasItsLookInTheDeepBattle() throws Exception {
        String army = text("war3army.js");
        String figures = new String(bytes("war3/figures.bin"), StandardCharsets.ISO_8859_1);
        for (Object arm : Class.forName("org.hsh.games.aoe.realm.Arm").getEnumConstants()) assertTrue(army.contains(arm + ":"), "no soldier for " + arm);
        for (String clip : List.of("STAND", "RUN")) assertTrue(figures.contains("\"" + clip + "\""), clip);
    }

    private List<String> assets() {
        return files.stream().filter(f -> f.startsWith("war3/")).toList();
    }

    private List<String> deepScripts() {
        return Stream.concat(files.stream().filter(f -> f.matches("(war|town)3[a-z]*\\.js")), Stream.of("warlens.js")).toList();
    }

    private HttpResponse<byte[]> get(String file) throws Exception {
        URI uri = URI.create("http://localhost:" + server.port() + "/" + file);
        return client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    private static List<String> find(String pattern, String text) {
        return List.copyOf(new TreeSet<>(Pattern.compile(pattern).matcher(text).results().map((MatchResult m) -> m.group(1)).toList()));
    }

    private static String text(String file) throws IOException {
        return new String(bytes(file), StandardCharsets.UTF_8);
    }

    private static byte[] bytes(String file) throws IOException {
        try (InputStream in = RealmGame.class.getResourceAsStream("/realm/" + file)) {
            assertNotNull(in, file);
            return in.readAllBytes();
        }
    }
}
