package org.hsh.games.aoe.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.hsh.games.aoe.Storage;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.stream.Collectors;

/**
 * Shows the game in a browser on this computer. It listens only on the loopback address, and it refuses requests
 * that a different web site sends through the browser of the player.
 */
public final class WebServer implements AutoCloseable {
    public static final int DEFAULT_PORT = 7777;
    private static final int FRAME_MILLIS = 50;
    private static final double MAX_GAP_SECONDS = 1;
    /** Only these files exist for the browser, so a path can never leave the folder. */
    private static final Map<String, String> FILES = List.of("index.html", "style.css", "living.css", "draw.js", "skyline.js", "tactical.js",
                    "panels.js", "life.js", "heroes.js", "living.js", "show.js", "sound.js", "app.js", "icon.svg")
            .stream().collect(Collectors.toMap(name -> name.equals("index.html") ? "/" : "/" + name, name -> name));
    private static final Map<String, String> TYPES = Map.of("html", "text/html", "css", "text/css", "js", "text/javascript", "svg", "image/svg+xml");

    private final HttpServer server;
    private final ExecutorService requests = Executors.newVirtualThreadPerTaskExecutor();
    private final ScheduledExecutorService clock = Executors.newSingleThreadScheduledExecutor();
    private final WebGame game;
    private long before = System.nanoTime();

    /**
     * @param port  0 takes a free port
     * @param today day number for the daily drop
     * @param seeds seed for each new match
     * @param now   the clock of the computer in milliseconds, for the living city
     */
    public WebServer(int port, Storage storage, LongSupplier today, LongSupplier seeds, LongSupplier now) throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        game = new WebGame(storage, today, seeds, now);
        server.setExecutor(requests);
        server.createContext("/", this::answer);
    }

    public void start() {
        server.start();
        clock.scheduleAtFixedRate(this::onFrame, FRAME_MILLIS, FRAME_MILLIS, TimeUnit.MILLISECONDS);
    }

    public int port() {
        return server.getAddress().getPort();
    }

    @Override
    public void close() {
        clock.shutdownNow();
        server.stop(0);
        requests.shutdownNow();
        game.close();
    }

    private void onFrame() {
        long now = System.nanoTime();
        // After a laptop sleep the gap is hours. The match must not run all of it at once.
        double seconds = Math.min(MAX_GAP_SECONDS, (now - before) / 1e9);
        before = now;
        try {
            game.onTime(seconds);
        } catch (RuntimeException e) {
            // An exception that leaves this method stops the clock without a message.
            e.printStackTrace();
        }
    }

    private void answer(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath();
            boolean read = exchange.getRequestMethod().equals("GET");
            if (!isLocal(exchange)) send(exchange, 403, "text/plain", "Forbidden");
            else if (read && path.equals("/api/city")) send(exchange, 200, "application/json", game.state());
            else if (read && FILES.containsKey(path)) sendFile(exchange, FILES.get(path));
            else if (exchange.getRequestMethod().equals("POST") && path.startsWith("/api/")) act(exchange);
            else send(exchange, 404, "text/plain", "Not found");
        }
    }

    /** The parts are decoded one by one, so a name can contain each character. */
    private void act(HttpExchange exchange) throws IOException {
        String[] parts = exchange.getRequestURI().getRawPath().substring("/api/".length()).split("/");
        String page;
        try {
            page = game.act(Arrays.stream(parts).map(p -> URLDecoder.decode(p.replace("+", "%2B"), StandardCharsets.UTF_8)).toList());
        } catch (IllegalArgumentException e) {
            send(exchange, 400, "text/plain", "Bad request");
            return;
        }
        send(exchange, 200, "application/json", page);
    }

    /** The host name stops a site that points its own name to this computer. The origin stops forms of other sites. */
    private boolean isLocal(HttpExchange exchange) {
        String host = exchange.getRequestHeaders().getFirst("Host");
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        boolean known = ("localhost:" + port()).equals(host) || ("127.0.0.1:" + port()).equals(host);
        return known && (origin == null || origin.equals("http://" + host));
    }

    private static void sendFile(HttpExchange exchange, String name) throws IOException {
        try (InputStream file = WebServer.class.getResourceAsStream("/web/" + name)) {
            if (file == null) throw new IOException("Missing in the jar: web/" + name);
            send(exchange, 200, TYPES.get(name.substring(name.indexOf('.') + 1)), new String(file.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static void send(HttpExchange exchange, int status, String type, String text) throws IOException {
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        var headers = exchange.getResponseHeaders();
        headers.set("Content-Type", type + "; charset=utf-8");
        headers.set("Cache-Control", "no-store");
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Content-Security-Policy", "default-src 'self'; frame-ancestors 'self'");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
    }
}
