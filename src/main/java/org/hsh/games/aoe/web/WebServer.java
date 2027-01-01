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
    private static final Map<String, String> TYPES = Map.of("html", "text/html", "css", "text/css", "js", "text/javascript", "svg", "image/svg+xml",
            "webp", "image/webp", "bin", "application/octet-stream", "png", "image/png", "webmanifest", "application/manifest+json");

    private final HttpServer server;
    private final ExecutorService requests = Executors.newVirtualThreadPerTaskExecutor();
    private final ScheduledExecutorService clock = Executors.newSingleThreadScheduledExecutor();
    private final Page game;
    /** Only these files exist for the browser, so a path can never leave the folder. */
    private final Map<String, String> files;
    private long before = System.nanoTime();

    /**
     * @param port  0 takes a free port
     * @param today day number for the daily drop
     * @param seeds seed for each new match
     * @param now   the clock of the computer in milliseconds, for the living city
     */
    public WebServer(int port, Storage storage, LongSupplier today, LongSupplier seeds, LongSupplier now) throws IOException {
        this(port, new WebGame(storage, today, seeds, now));
    }

    private WebServer(int port, Page game) throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        this.game = game;
        files = game.files().stream().collect(Collectors.toMap(name -> name.equals("index.html") ? "/" : "/" + name, name -> name));
        server.setExecutor(requests);
        server.createContext("/", this::answer);
    }

    /** The medieval game. The gems of an admin never end, and in a test shop nobody pays for gems. */
    public static WebServer realm(int port, Storage storage, LongSupplier seeds, boolean isAdmin, boolean isTestShop) throws IOException {
        RealmGame game = new RealmGame(storage, seeds, isAdmin);
        if (isTestShop) game.openTestShop();
        return new WebServer(port, game);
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
            else if (read && path.equals(game.statePath())) send(exchange, 200, "application/json", game.state(exchange.getRequestURI().getQuery()));
            else if (read && files.containsKey(path)) sendFile(exchange, game.folder(), files.get(path));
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

    private static void sendFile(HttpExchange exchange, String folder, String name) throws IOException {
        try (InputStream file = WebServer.class.getResourceAsStream("/" + folder + "/" + name)) {
            if (file == null) throw new IOException("Missing in the jar: " + folder + "/" + name);
            send(exchange, 200, TYPES.get(name.substring(name.lastIndexOf('.') + 1)), file.readAllBytes());
        }
    }

    private static boolean isText(String type) {
        return !type.equals("image/webp") && !type.equals("application/octet-stream");
    }

    private static void send(HttpExchange exchange, int status, String type, String text) throws IOException {
        send(exchange, status, type, text.getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange exchange, int status, String type, byte[] body) throws IOException {
        var headers = exchange.getResponseHeaders();
        headers.set("Content-Type", isText(type) ? type + "; charset=utf-8" : type);
        headers.set("Cache-Control", "no-store");
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Content-Security-Policy", "default-src 'self'; frame-ancestors 'self'");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
    }
}
