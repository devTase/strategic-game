package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class WebServerTest {
    private static final String NEW_MATCH = "/api/start/Tiago%20%2F%22/NOMAD/2/EASY/BLITZ/CLASSIC";

    @TempDir
    private Path folder;
    private WebServer server;

    @BeforeEach
    void start() throws IOException {
        server = new WebServer(0, new Storage(folder), () -> 100, () -> 7, () -> 1_800_000_000_000L);
        server.start();
    }

    @AfterEach
    void stop() {
        server.close();
    }

    /** A plain socket, because the HTTP client of Java does not permit a false Host header. */
    private String send(String method, String path, String host, String... headers) throws IOException {
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), server.port())) {
            StringBuilder request = new StringBuilder(method + " " + path + " HTTP/1.1\r\nHost: " + host + "\r\nConnection: close\r\nContent-Length: 0\r\n");
            Arrays.stream(headers).forEach(h -> request.append(h).append("\r\n"));
            socket.getOutputStream().write(request.append("\r\n").toString().getBytes(StandardCharsets.UTF_8));
            return new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String order(String path) throws IOException {
        return send("POST", path);
    }

    private String send(String method, String path) throws IOException {
        return send(method, path, "localhost:" + server.port());
    }

    @Test
    void thePageAndItsFilesAreInTheJar() throws IOException {
        assertTrue(send("GET", "/").contains("<title>Neon Rebellion</title>"));
        for (String file : new String[]{"/style.css", "/living.css", "/heroes.js", "/living.js", "/show.js", "/draw.js", "/skyline.js", "/tactical.js", "/panels.js", "/life.js", "/sound.js", "/app.js", "/icon.svg"}) {
            assertTrue(send("GET", file).startsWith("HTTP/1.1 200"), file);
        }
    }

    @Test
    void theCityHasDistrictsResourcesAndPlayers() throws IOException {
        String city = send("GET", "/api/city");
        for (String part : new String[]{"\"Smog Flats\"", "\"Skyline Zero\"", "\"code\":\"CRY\"", "\"players\":[", "\"armies\":["}) {
            assertTrue(city.contains(part), part);
        }
    }

    @Test
    void theSpeedChangesOnlyToAKnownValue() throws IOException {
        order(NEW_MATCH);
        assertTrue(send("POST", "/api/speed/10").contains("\"speed\":10"));
        assertTrue(send("POST", "/api/speed/99").startsWith("HTTP/1.1 400"));
        assertTrue(send("GET", "/api/city").contains("\"speed\":10"));
        assertTrue(send("GET", "/api/speed/1").startsWith("HTTP/1.1 404"), "a link cannot change the match");
    }

    @Test
    void theFirstScreenHasTheChoicesAndNoMatch() throws IOException {
        String page = send("GET", "/api/city");
        assertTrue(page.contains("\"start\":{") && page.contains("\"saved\":null"));
        assertFalse(page.contains("\"base\":"));
        assertTrue(order("/api/recruit").contains("Start a match first."));
    }

    @Test
    void aMatchStartsWithTheChoicesOfThePlayer() throws IOException {
        String page = order(NEW_MATCH);
        assertTrue(page.contains("\"name\":\"Tiago /\\\"\""), "the name keeps its special characters");
        assertTrue(page.contains("\"base\":{") && page.contains("\"speed\":1"));
        assertTrue(order(NEW_MATCH).contains("Leave the match first."), "a second window cannot replace the match");
        assertEquals(2, new Storage(folder).loadProfile().getProperty("bots").charAt(0) - '0');
    }

    @Test
    void aWrongChoiceStartsNothing() throws IOException {
        assertTrue(order("/api/start/ab/NOMAD/2/EASY/BLITZ/CLASSIC").contains("The name needs 3 characters or more."));
        for (String wrong : new String[]{"/api/start/Tiago/NOMAD/6/EASY/BLITZ/CLASSIC", "/api/start/Tiago/PIRATE/2/EASY/BLITZ/CLASSIC", "/api/start/Tiago"}) {
            assertTrue(order(wrong).startsWith("HTTP/1.1 400"), wrong);
        }
        assertTrue(send("GET", "/api/city").contains("\"start\":{"));
    }

    @Test
    void ordersReachTheMatchAndARefusalGivesTheReason() throws IOException {
        order(NEW_MATCH);
        order("/api/speed/0");
        assertTrue(order("/api/gather/1/ENERGY").contains("\"order\":\"ENERGY\""));
        assertTrue(order("/api/build/COMMAND_CENTER").contains("Builds Command Center"));
        assertTrue(order("/api/build/TRADE_HUB").contains("\"ok\":false,\"text\":\"Trade Hub unlocks in phase 3.\""));
        assertTrue(order("/api/seize/0/RUNNER-3,DRONE-1").contains("Those units are not at home."));
        assertTrue(order("/api/trade/ENERGY/50/DATA").contains("Build a Trade Hub first."));
        assertTrue(order("/api/drop").contains("Daily drop: +"));
        assertTrue(order("/api/drop").contains("Come back tomorrow."));
    }

    @Test
    void anOrderThatDoesNotExistIsRefused() throws IOException {
        order(NEW_MATCH);
        for (String wrong : new String[]{"/api/", "/api/hack", "/api/build", "/api/build/CASTLE", "/api/train/RUNNER/-1", "/api/train/RUNNER/99999999999",
                "/api/seize/0/RUNNER", "/api/answer/dilemma", "/api/say/%zz"}) {
            assertTrue(order(wrong).startsWith("HTTP/1.1 400"), wrong);
        }
        assertTrue(send("GET", "/api/build/COMMAND_CENTER").startsWith("HTTP/1.1 404"), "a link cannot give an order");
    }

    @Test
    void aMatchContinuesAfterLeavingAndAfterClosingTheGame() throws IOException {
        order(NEW_MATCH);
        order("/api/build/OP_BASE");
        assertTrue(order("/api/leave").contains("\"saved\":{\"name\":\"Tiago /"));
        assertTrue(order("/api/resume").contains("Builds Operations Base"));
        server.close();
        start();
        assertTrue(order("/api/resume").contains("Builds Operations Base"));
    }

    @Test
    void theEndGoesIntoTheCareerOnlyOnce() {
        Storage storage = new Storage(folder);
        WebGame game = new WebGame(storage, () -> 100, () -> 7, () -> 1_800_000_000_000L);
        game.act(List.of("start", "Tiago", "NOMAD", "2", "EASY", "BLITZ", "CLASSIC"));
        game.act(List.of("speed", "30"));
        String page = "";
        for (int i = 0; i < 80; i++) {
            page = game.state();
            game.onTime(1);
        }
        assertTrue(page.contains("\"end\":{\"won\":false"), "a player who does nothing does not win");
        assertFalse(storage.hasMatch());
        assertEquals("1", storage.loadProfile().getProperty("matches"));
        assertTrue(game.act(List.of("leave")).contains("\"start\":{"));
    }

    @Test
    void theMatchWaitsWhenNoPageIsOpen() {
        WebGame game = new WebGame(new Storage(folder), () -> 100, () -> 7, () -> 1_800_000_000_000L);
        game.act(List.of("start", "Tiago", "NOMAD", "2", "EASY", "BLITZ", "CLASSIC"));
        for (int i = 0; i < 100; i++) game.onTime(1);
        assertTrue(game.state().startsWith("{\"tick\":3,"));
        assertTrue(new Storage(folder).hasMatch());
    }

    @Test
    void theLivingCityBeginsTakesOrdersAndOpensAgain() {
        AtomicLong now = new AtomicLong(1_800_000_000_000L);
        Storage storage = new Storage(folder);
        WebGame game = new WebGame(storage, () -> 100, () -> 7, now::get);
        assertTrue(game.state().contains("\"city\":null"));
        assertTrue(game.act(List.of("city", "Tiago", "NOMAD")).contains("\"living\":{"));
        game.onTime(1);
        assertTrue(game.act(List.of("draw", "1")).contains("\"reveal\":{\"number\":1"));
        assertTrue(game.act(List.of("level", "DEX", "1")).contains("Dex is level 2 now."));
        assertTrue(game.act(List.of("squad", "0", "DEX,UMBRA")).contains("Squad 1 is ready."));
        assertTrue(game.act(List.of("plan", "OP_BASE")).contains("is in your plan"));
        assertThrows(IllegalArgumentException.class, () -> game.act(List.of("level", "NOBODY", "1")));
        assertTrue(game.act(List.of("leave")).contains("\"city\":{\"name\":\"Tiago\""));
        assertFalse(storage.hasMatch(), "the living city is not the saved match");

        now.addAndGet(3 * 3_600_000);
        WebGame later = new WebGame(storage, () -> 100, () -> 7, now::get);
        later.act(List.of("city"));
        for (int i = 0; i < 500 && !later.state().contains("\"caughtUp\":1"); i++) later.onTime(1);
        // The report comes when at most 120 of the 2160 ticks are missing. On a busy computer it comes before the last one.
        assertTrue(later.state().matches("(?s).*\"report\":\\{\"ticks\":(20[4-9]\\d|21[0-6]\\d)\\D.*"), "the city worked for three hours");
        assertTrue(later.act(List.of("close-report")).contains("\"report\":null"));
    }

    @Test
    void aMatchHasNoOrdersOfTheLivingCity() throws IOException {
        assertFalse(order(NEW_MATCH).contains("\"living\":{"));
        assertTrue(order("/api/draw/1").contains("only in the living city"));
    }

    @Test
    void otherSitesAndOtherFilesAreRefused() throws IOException {
        assertTrue(send("GET", "/api/city", "evil.example").startsWith("HTTP/1.1 403"));
        assertTrue(send("POST", "/api/speed/0", "localhost:" + server.port(), "Origin: https://evil.example").startsWith("HTTP/1.1 403"));
        assertTrue(send("GET", "/../pom.xml").startsWith("HTTP/1.1 404"));
        assertTrue(send("GET", "/%2e%2e/pom.xml").startsWith("HTTP/1.1 404"));
    }

    @Test
    void jsonKeepsSpecialCharacters() {
        assertEquals("{\"a\":[1,2.5,true,null,\"\\\"x\\\\\\u000a\"]}",
                Json.write(CityView.object("a", Arrays.asList(1, 2.5, true, null, "\"x\\\n"))));
    }
}
