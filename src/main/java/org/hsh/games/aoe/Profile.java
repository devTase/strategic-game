package org.hsh.games.aoe;

import org.hsh.games.aoe.bots.BotRoster;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.engine.Names;
import org.hsh.games.aoe.engine.Origin;

import java.util.Properties;

/** What the game remembers between matches: the last choices, the daily streak and the results. */
public final class Profile {
    public String name = "Runner";
    public Origin origin = Origin.NOMAD;
    public int bots = 3;
    public Difficulty difficulty = Difficulty.NORMAL;
    public MatchLength length = MatchLength.STANDARD;
    public long lastDropDay = -1;
    public int dropStreak;
    public int matches;
    public int wins;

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
