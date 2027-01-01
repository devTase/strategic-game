package org.hsh.games.aoe.web;

import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.realm.Admin;
import org.hsh.games.aoe.realm.BriefView;
import org.hsh.games.aoe.realm.Realm;
import org.hsh.games.aoe.realm.Structure;
import org.hsh.games.aoe.realm.Surveyor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.regex.Pattern;

/**
 * The medieval game for an agent: one line of words in, one line of JSON out. The clock of the computer has no effect,
 * so the same seed and the same lines give the same game.
 */
public final class JsonGame {
    private static final int MAX_WAIT = 3600;
    /** A text in double quotes is one part, so a name can have spaces. */
    private static final Pattern PART = Pattern.compile("\"([^\"]*)\"|(\\S+)");

    private final RealmGame game;
    private final LongSupplier today;
    private final boolean isAdmin;

    /** @param today the day on which a new game begins. Later days come only with the command for it */
    public JsonGame(Storage storage, LongSupplier seeds, LongSupplier today, boolean isAdmin) {
        game = new RealmGame(storage, seeds, isAdmin);
        this.today = today;
        this.isAdmin = isAdmin;
    }

    /** Gems of the shop come without a payment. */
    public JsonGame withTestShop() {
        game.openTestShop();
        return this;
    }

    /** Answers each line, and saves the game at the end of the input. */
    public void run(BufferedReader in, PrintStream out) throws IOException {
        for (String line = in.readLine(); line != null; line = in.readLine()) {
            if (!line.isBlank()) out.println(answer(line));
        }
        game.close();
        if (game.isSaveBroken()) throw new IOException("The game is not saved.");
    }

    String answer(String line) {
        if (isAdmin) Admin.refill(game.realm());
        beginFirstDayOfNewGame();
        try {
            return reply(parts(line));
        } catch (IllegalArgumentException e) {
            return refusal(reason(e));
        }
    }

    private void beginFirstDayOfNewGame() {
        boolean isNew = BriefView.day(game.realm()) == 0;
        if (isNew) game.realm().dawn(today.getAsLong());
    }

    private static List<String> parts(String line) {
        return PART.matcher(line).results().map(m -> m.group(m.group(1) != null ? 1 : 2)).toList();
    }

    private String reply(List<String> parts) {
        return switch (parts.getFirst()) {
            case "state" -> Json.write(BriefView.of(game.realm()));
            case "wait" -> pass(RealmGame.number(parts, 1));
            case "day" -> nextDay();
            case "near" -> near(parts);
            case "place" -> place(parts);
            case "view" -> Json.write(Extract.of(game.view(0), parts.size() > 1 ? parts.get(1) : ""));
            case "orders" -> Json.write(Map.of("commands", OrderList.COMMANDS, "orders", OrderList.ORDERS));
            case "speed", "welcome" -> refusal("Time moves only with wait.");
            default -> game.act(parts);
        };
    }

    private String pass(int seconds) {
        if (seconds < 1 || seconds > MAX_WAIT) throw new IllegalArgumentException("Wait 1 to " + MAX_WAIT + " seconds.");
        Realm realm = game.realm();
        List<Map<String, Object>> news = new ArrayList<>();
        // The town keeps only some messages, so the news of each second are taken at once.
        for (int second = 0; second < seconds; second++) news.addAll(newsOfNextSecond(realm));
        Map<String, Object> view = BriefView.of(realm);
        view.put("news", news);
        return Json.write(view);
    }

    private static List<Map<String, Object>> newsOfNextSecond(Realm realm) {
        int last = BriefView.lastNews(realm);
        for (int tick = 0; tick < Realm.TICKS_PER_SECOND; tick++) realm.advance();
        return BriefView.newsAfter(realm, last);
    }

    private String nextDay() {
        game.realm().dawn(BriefView.day(game.realm()) + 1);
        return Json.write(BriefView.of(game.realm()));
    }

    private String near(List<String> parts) {
        return Json.write(Map.of("near", Surveyor.near(game.realm(), RealmGame.part(parts, 1), from(parts))));
    }

    private String place(List<String> parts) {
        Structure structure = Structure.valueOf(RealmGame.part(parts, 1));
        double[] from = from(parts);
        int x = (int) from[0];
        int y = (int) from[1];
        int[] tile = Surveyor.place(game.realm(), structure, x, y);
        if (tile == null) return refusal(Surveyor.refusal(game.realm(), structure, x, y));
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("ok", true);
        view.put("x", tile[0]);
        view.put("y", tile[1]);
        return Json.write(view);
    }

    /** The place in the line, or the town center. */
    private double[] from(List<String> parts) {
        return parts.size() > 2 ? new double[]{RealmGame.decimal(parts, 2), RealmGame.decimal(parts, 3)} : Surveyor.home(game.realm());
    }

    private static String refusal(String text) {
        return Json.write(Map.of("ok", false, "text", text));
    }

    /** Java names the full class of a wrong word. The agent needs only the word and the type. */
    private static String reason(IllegalArgumentException e) {
        String text = e.getMessage() == null ? "Not an order." : e.getMessage();
        return text.replaceFirst("No enum constant .*\\.(\\w+)\\.(.*)", "There is no $1 with the name $2.")
                .replaceFirst("For input string: (.*)", "$1 is not a number.");
    }
}
