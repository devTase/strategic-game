package org.hsh.games.aoe.web;

import org.hsh.games.aoe.GameSession;
import org.hsh.games.aoe.bots.Bot;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.bots.Personality;
import org.hsh.games.aoe.engine.Mode;

import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

/** A match between bots for the city page, seen from the seat of one of them. It never touches the saved match. */
final class Showcase {
    static final List<Integer> SPEEDS = List.of(0, 1, 3, 10, 30);
    private static final int BOTS = 5;
    /** The page opens in a city where the players already control some districts. */
    private static final int HEAD_START = 700;
    private static final double SECONDS_AFTER_THE_END = 20;

    private final LongSupplier seeds;
    private GameSession session;
    private int seat;
    private int speed = 3;
    private double debt;
    private double secondsOver;

    Showcase(LongSupplier seeds) {
        this.seeds = seeds;
        restart();
    }

    private void restart() {
        session = GameSession.botsOnly(BOTS, Difficulty.HARD, 0, Mode.CLASSIC, seeds.getAsLong());
        // A warlord sends many armies, and the map can show only the armies of its own seat.
        seat = session.bots().stream().filter(b -> b.personality() == Personality.WARLORD).mapToInt(Bot::factionId).findFirst().orElse(0);
        for (int i = 0; i < HEAD_START && !session.world().isOver(); i++) session.tick();
        secondsOver = 0;
        debt = 0;
    }

    synchronized void onTime(double seconds) {
        if (session.world().isOver()) {
            secondsOver += seconds;
            if (secondsOver > SECONDS_AFTER_THE_END) restart();
            return;
        }
        debt += seconds * speed;
        for (; debt >= 1 && !session.world().isOver(); debt--) session.tick();
    }

    /** Returns false if the speed does not exist. */
    synchronized boolean setSpeed(int wanted) {
        if (!SPEEDS.contains(wanted)) return false;
        speed = wanted;
        return true;
    }

    synchronized String state() {
        Map<String, Object> page = CityView.of(session.world().viewOf(seat));
        page.put("speed", speed);
        return Json.write(page);
    }
}
