package org.hsh.games.aoe;

import org.hsh.games.aoe.bots.BotRoster;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Mode;
import org.hsh.games.aoe.engine.Origin;
import org.hsh.games.aoe.engine.Pace;
import org.hsh.games.aoe.engine.PlayerView;

import java.io.IOException;
import java.io.Serializable;
import java.time.Instant;
import java.time.ZoneId;
import java.util.function.LongSupplier;

/**
 * The living city of a person. It follows the clock on the wall: one tick is {@link Pace#TICK_SECONDS} seconds, also
 * while the game is closed. When the game opens again, the world does the missing ticks first.
 */
public final class LivingCity {
    private static final long TICK_MILLIS = 1000L * Pace.TICK_SECONDS;
    /** Without a page for this time, the player is away. */
    private static final long AWAY_MILLIS = 60_000;
    private static final long SAVE_MILLIS = 60_000;
    /** The world does not do more than this at one time. A longer absence costs the player nothing, the city only slept. */
    private static final int MOST_DAYS = 14;
    /** The page shows the city again when it is so near to the present. */
    private static final int ALMOST_NOW = 120;

    /** What the file contains. {@code origin} is the time of tick 0 in milliseconds. */
    record Save(GameSession session, long origin) implements Serializable {
    }

    private final GameSession session;
    private final Storage storage;
    private final LongSupplier now;
    private long origin;
    private long lastSeen;
    private long lastSave;
    /** Ticks that were missing when the world began to catch up. */
    private int missing;
    private String problem;

    private LivingCity(GameSession session, long origin, Storage storage, LongSupplier now) {
        this.session = session;
        this.origin = origin;
        this.storage = storage;
        this.now = now;
        this.lastSeen = this.lastSave = now.getAsLong();
    }

    public static LivingCity begin(String name, Origin origin, long seed, Storage storage, LongSupplier now) {
        long start = now.getAsLong();
        GameSession session = GameSession.withPlayer(name, origin, BotRoster.MAX_BOTS, Difficulty.NORMAL, MatchLength.ENDLESS, Mode.LIVING, seed);
        session.world().setTimeOfDay(Instant.ofEpochMilli(start).atZone(ZoneId.systemDefault()).toLocalTime().toSecondOfDay() / Pace.TICK_SECONDS);
        // The first tick comes at once, because it gives the goals and the offers of the day.
        return new LivingCity(session, start - TICK_MILLIS, storage, now);
    }

    static LivingCity open(Save save, Storage storage, LongSupplier now) {
        LivingCity city = new LivingCity(save.session(), save.origin(), storage, now);
        // After a crash the file can say that the player is still there.
        city.setHere(false);
        int days = city.behind() / Pace.DAY;
        if (days >= MOST_DAYS) city.origin += (days - MOST_DAYS + 1L) * Pace.DAY * TICK_MILLIS;
        // The clock of the computer went back.
        if (city.behind() < -Pace.HOUR) city.origin = now.getAsLong() - city.view().tick() * TICK_MILLIS;
        return city;
    }

    public PlayerView view() {
        return session.playerView();
    }

    private int behind() {
        return (int) ((now.getAsLong() - origin) / TICK_MILLIS) - view().tick();
    }

    /** Seconds since the last tick, so a page can count between two ticks. */
    public double secondsInTick() {
        return Math.clamp((now.getAsLong() - origin) / 1000.0 - (double) view().tick() * Pace.TICK_SECONDS, 0, Pace.TICK_SECONDS);
    }

    /** Part of the missing time that is done, or 1 when the city is in the present. */
    public double caughtUp() {
        int behind = behind();
        return behind <= ALMOST_NOW ? 1 : Math.clamp(1 - (double) behind / Math.max(missing, behind), 0, 0.99);
    }

    private void setHere(boolean here) {
        view().execute(new Command.Presence(here));
    }

    // --- Time ---

    /** A page asked for the city. */
    public void seen() {
        // After a sleep of the computer this comes before the missing ticks, so they count as an absence.
        if (now.getAsLong() - lastSeen > AWAY_MILLIS) setHere(false);
        lastSeen = now.getAsLong();
    }

    /** Does the missing ticks, but stops after some milliseconds, so the page always gets an answer. */
    public void run(long mostMillis) {
        long stop = System.nanoTime() + mostMillis * 1_000_000;
        boolean isAlone = now.getAsLong() - lastSeen > AWAY_MILLIS;
        if (isAlone && view().me().account().isHere()) {
            setHere(false);
            save();
        }
        int behind = behind();
        missing = behind > ALMOST_NOW ? Math.max(missing, behind) : 0;
        while (behind-- > 0 && System.nanoTime() < stop) session.tick();
        if (!isAlone && caughtUp() == 1) setHere(true);
        if (now.getAsLong() - lastSave > SAVE_MILLIS) save();
    }

    // --- Files ---

    public boolean save() {
        lastSave = now.getAsLong();
        try {
            storage.saveCity(new Save(session, origin));
            return true;
        } catch (IOException e) {
            problem = "Could not save: " + e.getMessage();
            return false;
        }
    }

    public boolean leave() {
        setHere(false);
        return save();
    }

    /** Returns the last problem with the files one time, or null. */
    public String takeProblem() {
        String last = problem;
        problem = null;
        return last;
    }
}
