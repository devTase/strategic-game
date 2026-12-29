package org.hsh.games.aoe.web;

import org.hsh.games.aoe.GameSession;
import org.hsh.games.aoe.LivingCity;
import org.hsh.games.aoe.MatchLength;
import org.hsh.games.aoe.PlayedMatch;
import org.hsh.games.aoe.Profile;
import org.hsh.games.aoe.Storage;
import org.hsh.games.aoe.bots.BotRoster;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.engine.Achievement;
import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Mode;
import org.hsh.games.aoe.engine.Names;
import org.hsh.games.aoe.engine.Origin;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.Result;
import org.hsh.games.aoe.engine.Stats;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

import static org.hsh.games.aoe.web.CityView.object;

/**
 * The game behind the page. It has three screens: the start, with a match between bots behind the menu, the match
 * of the player, and the living city of the player. Requests and the clock come from different threads, so each method is synchronized.
 */
final class WebGame implements Page {
    private static final List<String> FILES = List.of("index.html", "style.css", "living.css", "draw.js", "skyline.js", "tactical.js",
            "panels.js", "life.js", "heroes.js", "living.js", "show.js", "sound.js", "app.js", "icon.svg");
    static final List<Integer> SPEEDS = List.of(0, 1, 3, 10, 30);
    /** Without a page that asks for the city, nobody plays. The clock then stops, so a closed window loses nothing. */
    private static final double SECONDS_ALONE = 3;

    /** The living city does its missing ticks in parts of this length, so the page gets answers between them. */
    private static final long CITY_MILLIS = 40;

    private final Storage storage;
    private final LongSupplier today;
    private final LongSupplier seeds;
    private final LongSupplier now;
    private final Profile profile;
    private final Showcase showcase;
    private PlayedMatch match;
    private LivingCity city;
    private Map<String, Object> saved;
    private Map<String, Object> savedCity;
    private boolean isSaveBroken;
    private boolean isCityBroken;
    /** The page starts from zero when this number changes. */
    private int number;
    private int speed;
    private double debt;
    private double silence;

    WebGame(Storage storage, LongSupplier today, LongSupplier seeds, LongSupplier now) {
        this.storage = storage;
        this.today = today;
        this.seeds = seeds;
        this.now = now;
        this.profile = Profile.from(storage.loadProfile());
        this.showcase = new Showcase(seeds);
        openStart();
    }

    private void openStart() {
        match = null;
        city = null;
        number++;
        var living = storage.loadCity(now).map(LivingCity::view);
        isCityBroken = living.isEmpty() && storage.hasCity();
        savedCity = living.map(v -> object("name", v.me().name(), "phase", v.me().phase().level(), "stars", v.me().account().stars(),
                "heroes", v.me().account().heroes().size(), "stage", v.me().account().stage())).orElse(null);
        var session = storage.loadMatch();
        isSaveBroken = session.isEmpty() && storage.hasMatch();
        saved = session.map(s -> object("name", s.playerView().me().name(), "phase", s.playerView().me().phase().level(),
                "tick", s.playerView().tick(), "bots", s.bots().size())).orElse(null);
    }

    private void open(GameSession session) {
        match = new PlayedMatch(session, storage, profile, true);
        number++;
        speed = 1;
        debt = 0;
    }

    // --- Clock ---

    @Override
    public synchronized void onTime(double seconds) {
        if (city != null) {
            city.run(CITY_MILLIS);
            return;
        }
        boolean wasAlone = silence > SECONDS_ALONE;
        silence += seconds;
        if (silence > SECONDS_ALONE) {
            if (!wasAlone && match != null) match.leave();
        } else if (match == null) {
            showcase.onTime(seconds);
        } else {
            debt += seconds * speed;
            int ticks = (int) debt;
            debt -= ticks;
            match.run(ticks);
        }
    }

    @Override
    public synchronized void close() {
        if (match != null) match.leave();
        if (city != null) city.leave();
    }

    // --- Requests ---

    @Override
    public String folder() {
        return "web";
    }

    @Override
    public List<String> files() {
        return FILES;
    }

    @Override
    public String statePath() {
        return "/api/city";
    }

    @Override
    public String state(String query) {
        return state();
    }

    synchronized String state() {
        silence = 0;
        if (city != null) city.seen();
        return Json.write(page());
    }

    /** @throws IllegalArgumentException if the page asks for something that does not exist */
    @Override
    public synchronized String act(List<String> parts) {
        silence = 0;
        if (city != null) city.seen();
        Result result = switch (parts.getFirst()) {
            case "start" -> start(parts);
            case "resume" -> resume();
            case "city" -> openCity(parts);
            case "leave" -> leave();
            case "drop" -> claimDrop();
            case "speed" -> setSpeed(Integer.parseInt(parts.get(1)));
            default -> {
                var command = Actions.parse(parts);
                if (city != null) yield city.caughtUp() < 1 ? new Result(false, "One moment, your city wakes up.") : city.view().execute(command);
                yield match == null ? new Result(false, "Start a match first.") : match.view().execute(command);
            }
        };
        Map<String, Object> page = page();
        page.put("answer", object("ok", result.ok(), "text", result.message()));
        return Json.write(page);
    }

    private Result start(List<String> parts) {
        if (parts.size() != 7) throw new IllegalArgumentException("A match needs 6 choices");
        Origin origin = Origin.valueOf(parts.get(2));
        int bots = Integer.parseInt(parts.get(3));
        Difficulty difficulty = Difficulty.valueOf(parts.get(4));
        MatchLength length = MatchLength.valueOf(parts.get(5));
        Mode mode = Mode.valueOf(parts.get(6));
        if (bots < 1 || bots > BotRoster.MAX_BOTS) throw new IllegalArgumentException("Not a possible number of bots: " + bots);
        String name = Names.clean(parts.get(1));
        if (name.length() < Names.MIN) return new Result(false, "The name needs " + Names.MIN + " characters or more.");
        if (match != null || city != null) return new Result(false, "Leave the match first.");
        profile.name = name;
        profile.origin = origin;
        profile.bots = bots;
        profile.difficulty = difficulty;
        profile.length = length;
        profile.mode = mode;
        open(GameSession.withPlayer(profile, seeds.getAsLong()));
        try {
            storage.saveProfile(profile.toProperties());
        } catch (IOException e) {
            return new Result(false, "Could not save your choices: " + e.getMessage());
        }
        return new Result(true, "");
    }

    /** Reads the file again, because the console can have changed it. */
    private Result resume() {
        if (match != null || city != null) return new Result(true, "");
        var session = storage.loadMatch();
        if (session.isEmpty()) {
            openStart();
            return new Result(false, "There is no match to continue.");
        }
        open(session.get());
        return new Result(true, "");
    }

    /** Continues the living city. If there is none, it begins one with the name and the origin of the request. */
    private Result openCity(List<String> parts) {
        if (match != null || city != null) return new Result(false, "Leave the match first.");
        var saved = storage.loadCity(now);
        if (saved.isPresent()) {
            city = saved.get();
        } else {
            if (parts.size() != 3) throw new IllegalArgumentException("A city needs a name and an origin");
            Origin origin = Origin.valueOf(parts.get(2));
            String name = Names.clean(parts.get(1));
            if (name.length() < Names.MIN) return new Result(false, "The name needs " + Names.MIN + " characters or more.");
            profile.name = name;
            profile.origin = origin;
            try {
                storage.keepBrokenCity();
                storage.saveProfile(profile.toProperties());
            } catch (IOException e) {
                return new Result(false, "Could not save your choices: " + e.getMessage());
            }
            city = LivingCity.begin(name, origin, seeds.getAsLong(), storage, now);
            city.save();
        }
        city.seen();
        number++;
        return new Result(true, "");
    }

    private Result leave() {
        if (city != null) {
            if (!city.leave()) return new Result(false, city.takeProblem());
            openStart();
            return new Result(true, "");
        }
        if (match == null) return new Result(true, "");
        if (!match.isOver() && !match.save()) return new Result(false, match.takeProblem());
        openStart();
        return new Result(true, "");
    }

    /** The career remembers the day too, so a new match does not give the same drop again. */
    private Result claimDrop() {
        if (match == null) return new Result(false, "Start a match first.");
        Result result = match.view().execute(new Command.ClaimDrop(today.getAsLong()));
        if (!result.ok()) return result;
        profile.lastDropDay = match.view().me().lastDropDay();
        profile.dropStreak = match.view().me().dropStreak();
        try {
            storage.saveProfile(profile.toProperties());
        } catch (IOException e) {
            return new Result(false, "Could not save the day of the drop: " + e.getMessage());
        }
        return result;
    }

    private Result setSpeed(int wanted) {
        if (!SPEEDS.contains(wanted)) throw new IllegalArgumentException("Unknown speed: " + wanted);
        speed = wanted;
        return new Result(true, "");
    }

    // --- What the page shows ---

    private Map<String, Object> page() {
        PlayerView view = city != null ? city.view() : match == null ? showcase.view() : match.view();
        Map<String, Object> page = CityView.of(view);
        page.put("number", number);
        if (city != null) {
            page.put("problem", city.takeProblem());
            page.put("base", BaseView.of(view));
            page.put("life", CityLife.of(view, today.getAsLong()));
            page.put("living", LivingView.of(city));
            return page;
        }
        if (match == null) {
            page.put("start", startPage());
            return page;
        }
        page.put("speed", speed);
        page.put("problem", match.takeProblem());
        page.put("base", BaseView.of(view));
        page.put("life", CityLife.of(view, today.getAsLong()));
        if (match.isOver()) {
            page.put("end", endPage(view));
        }
        return page;
    }

    private Map<String, Object> endPage(PlayerView view) {
        Stats stats = view.me().stats();
        return object("won", view.victory().winner() == view.me().id(), "career", match.career(),
                "scores", view.ranking().stream().map(p -> object("id", p.id(), "name", p.name(), "score", p.score(), "history", view.scoreHistory(p.id()))).toList(),
                "facts", List.of(fact("Constructions", stats.built()), fact("Raids won", stats.raidsWon()), fact("Raids lost", stats.raidsLost()),
                        fact("Raids repelled", stats.raidsRepelled()), fact("Spy missions", stats.spySuccesses()), fact("Contracts", stats.contracts()),
                        fact("Operatives lost", stats.operativesLost()), fact("Achievements", view.me().achievements().size())));
    }

    private static Map<String, Object> fact(String name, Object value) {
        return object("name", name, "value", value);
    }

    private Map<String, Object> careerPage() {
        int level = profile.level();
        return object("name", profile.name, "title", profile.title(), "level", level, "xp", profile.xp,
                "from", Profile.xpFor(level), "to", Profile.xpFor(level + 1), "fastestWin", profile.fastestWin,
                "facts", List.of(fact("Matches", profile.matches), fact("Wins", profile.wins), fact("Wins on easy", profile.winsOn(Difficulty.EASY)),
                        fact("Wins on normal", profile.winsOn(Difficulty.NORMAL)), fact("Wins on hard", profile.winsOn(Difficulty.HARD)),
                        fact("Best streak", profile.bestStreak), fact("Best score", profile.bestScore)),
                "achievements", List.of(Achievement.values()).stream().map(a -> object("name", a.label, "goal", a.goal, "done", profile.achievements.contains(a))).toList());
    }

    private Map<String, Object> startPage() {
        return object("career", careerPage(), "saved", saved, "broken", isSaveBroken, "city", savedCity, "cityBroken", isCityBroken,
                "choice", object("name", profile.name, "origin", profile.origin, "bots", profile.bots, "difficulty", profile.difficulty,
                        "length", profile.length, "mode", profile.mode),
                "nameLength", Names.MAX, "maxBots", BotRoster.MAX_BOTS,
                "origins", List.of(Origin.values()).stream().map(o -> object("id", o, "name", o.label, "effect", o.effect)).toList(),
                "difficulties", List.of(Difficulty.values()).stream().map(d -> object("id", d, "name", d.label)).toList(),
                "lengths", List.of(MatchLength.values()).stream().map(l -> object("id", l, "name", l.label,
                        "effect", l.ticks == 0 ? "No time limit" : l.ticks / 60 + " minutes at speed 1×")).toList(),
                "modes", Mode.matches().stream().map(m -> object("id", m, "name", m.label, "effect", m.effect)).toList());
    }
}
