package org.hsh.games.aoe;

import org.hsh.games.aoe.bots.BotRoster;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.engine.Achievement;
import org.hsh.games.aoe.engine.Mode;
import org.hsh.games.aoe.engine.Names;
import org.hsh.games.aoe.engine.Origin;
import org.hsh.games.aoe.engine.PlayerView;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

/** What the game remembers between matches: the last choices, the daily streak and the results. */
public final class Profile {
    public String name = "Runner";
    public Origin origin = Origin.NOMAD;
    public int bots = 3;
    public Difficulty difficulty = Difficulty.NORMAL;
    public MatchLength length = MatchLength.STANDARD;
    public Mode mode = Mode.CLASSIC;
    public long lastDropDay = -1;
    public int dropStreak;
    public int matches;
    public int wins;
    public int xp;
    public int streak;
    public int bestStreak;
    public int bestScore;
    /** Ticks of the fastest win, or 0. */
    public int fastestWin;
    public final Set<Achievement> achievements = EnumSet.noneOf(Achievement.class);
    private final EnumMap<Difficulty, Integer> winsByLevel = new EnumMap<>(Difficulty.class);

    private static final int LEVELS_PER_TITLE = 3;
    private static final List<String> TITLES = List.of("Street Rat", "Runner", "Code Thief", "Netrunner", "Chrome Veteran",
            "Shadow Broker", "City Legend", "Ghost of the Grid");

    // --- Career ---

    /** Total experience that a level needs. */
    public static int xpFor(int level) {
        return 150 * level * (level - 1);
    }

    public int level() {
        int level = 1;
        while (xp >= xpFor(level + 1)) level++;
        return level;
    }

    public String title() {
        return TITLES.get(Math.min(TITLES.size() - 1, (level() - 1) / LEVELS_PER_TITLE));
    }

    public int winsOn(Difficulty difficulty) {
        return winsByLevel.getOrDefault(difficulty, 0);
    }

    /** Adds a complete match to the career. Returns the new experience. */
    int record(PlayerView view, Difficulty played) {
        boolean won = view.victory().winner() == view.me().id();
        int gained = 50 + view.score() / 10 + (won ? 200 * (played.ordinal() + 1) : 0);
        xp += gained;
        matches++;
        bestScore = Math.max(bestScore, view.score());
        achievements.addAll(view.me().achievements());
        streak = won ? streak + 1 : 0;
        bestStreak = Math.max(bestStreak, streak);
        if (won) {
            wins++;
            winsByLevel.merge(played, 1, Integer::sum);
            fastestWin = fastestWin == 0 ? view.tick() : Math.min(fastestWin, view.tick());
        }
        return gained;
    }

    public int record(GameSession session) {
        return record(session.playerView(), session.difficulty());
    }

    // --- File ---

    /** Values that are missing or wrong keep their defaults. */
    public static Profile from(Properties p) {
        Profile profile = new Profile();
        String name = Names.clean(p.getProperty("name", profile.name));
        if (name.length() >= Names.MIN) profile.name = name;
        profile.origin = choice(Origin.class, p, "origin", profile.origin);
        profile.bots = Math.clamp(number(p, "bots", profile.bots), 1, BotRoster.MAX_BOTS);
        profile.difficulty = choice(Difficulty.class, p, "difficulty", profile.difficulty);
        profile.length = choice(MatchLength.class, p, "length", profile.length);
        profile.lastDropDay = number(p, "lastDropDay", -1);
        profile.dropStreak = Math.max(0, number(p, "dropStreak", 0));
        profile.matches = Math.max(0, number(p, "matches", 0));
        profile.wins = Math.max(0, number(p, "wins", 0));
        profile.mode = choice(Mode.class, p, "mode", profile.mode);
        // Matches from before the career existed count too.
        profile.xp = Math.max(0, number(p, "xp", 100 * profile.matches + 200 * profile.wins));
        profile.streak = Math.max(0, number(p, "streak", 0));
        profile.bestStreak = Math.max(0, number(p, "bestStreak", 0));
        profile.bestScore = Math.max(0, number(p, "bestScore", 0));
        profile.fastestWin = Math.max(0, number(p, "fastestWin", 0));
        for (Difficulty level : Difficulty.values()) {
            int count = number(p, "wins." + level, 0);
            if (count > 0) profile.winsByLevel.put(level, count);
        }
        List<String> done = List.of(p.getProperty("achievements", "").split(","));
        for (Achievement a : Achievement.values()) if (done.contains(a.name())) profile.achievements.add(a);
        return profile;
    }

    public Properties toProperties() {
        Properties p = new Properties();
        p.setProperty("name", name);
        p.setProperty("origin", origin.name());
        p.setProperty("bots", String.valueOf(bots));
        p.setProperty("difficulty", difficulty.name());
        p.setProperty("length", length.name());
        p.setProperty("lastDropDay", String.valueOf(lastDropDay));
        p.setProperty("dropStreak", String.valueOf(dropStreak));
        p.setProperty("matches", String.valueOf(matches));
        p.setProperty("wins", String.valueOf(wins));
        p.setProperty("mode", mode.name());
        p.setProperty("xp", String.valueOf(xp));
        p.setProperty("streak", String.valueOf(streak));
        p.setProperty("bestStreak", String.valueOf(bestStreak));
        p.setProperty("bestScore", String.valueOf(bestScore));
        p.setProperty("fastestWin", String.valueOf(fastestWin));
        winsByLevel.forEach((level, count) -> p.setProperty("wins." + level, String.valueOf(count)));
        p.setProperty("achievements", achievements.stream().map(Achievement::name).collect(Collectors.joining(",")));
        return p;
    }

    private static int number(Properties p, String key, int otherwise) {
        try {
            return Integer.parseInt(p.getProperty(key, "").strip());
        } catch (NumberFormatException e) {
            return otherwise;
        }
    }

    private static <E extends Enum<E>> E choice(Class<E> type, Properties p, String key, E otherwise) {
        try {
            return Enum.valueOf(type, p.getProperty(key, "").strip());
        } catch (IllegalArgumentException e) {
            return otherwise;
        }
    }
}
