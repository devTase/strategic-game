package org.hsh.games.aoe.web;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class WebServerTest {
    private static WebServer server;

    @BeforeAll
    static void start() throws IOException {
        server = new WebServer(0, () -> 7);
        server.start();
    }

    @AfterAll
    static void stop() {
        server.close();
    }

    /** A plain socket, because the HTTP client of Java does not permit a false Host header. */
    private static String send(String method, String path, String host, String... headers) throws IOException {
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), server.port())) {
            StringBuilder request = new StringBuilder(method + " " + path + " HTTP/1.1\r\nHost: " + host + "\r\nConnection: close\r\nContent-Length: 0\r\n");
            Arrays.stream(headers).forEach(h -> request.append(h).append("\r\n"));
            socket.getOutputStream().write(request.append("\r\n").toString().getBytes(StandardCharsets.UTF_8));
            return new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String send(String method, String path) throws IOException {
        return send(method, path, "localhost:" + server.port());
    }

    @Test
    void thePageAndItsFilesAreInTheJar() throws IOException {
        assertTrue(send("GET", "/").contains("<title>Neon Rebellion</title>"));
        for (String file : new String[]{"/style.css", "/draw.js", "/skyline.js", "/tactical.js", "/app.js", "/icon.svg"}) {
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
        assertTrue(send("POST", "/api/speed/10").contains("\"speed\":10"));
        assertTrue(send("POST", "/api/speed/99").startsWith("HTTP/1.1 400"));
        assertTrue(send("GET", "/api/city").contains("\"speed\":10"));
        assertTrue(send("GET", "/api/speed/1").startsWith("HTTP/1.1 404"), "a link cannot change the match");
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
