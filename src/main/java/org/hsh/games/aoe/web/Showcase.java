package org.hsh.games.aoe.web;

import org.hsh.games.aoe.GameSession;
import org.hsh.games.aoe.bots.Bot;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.bots.Personality;
import org.hsh.games.aoe.engine.Mode;
import org.hsh.games.aoe.engine.PlayerView;

import java.util.function.LongSupplier;

/** A match between bots behind the menu, seen from the seat of one of them. It never touches the saved match. */
final class Showcase {
    private static final int BOTS = 5;
    private static final int SPEED = 3;
    /** The page opens in a city where the players already control some districts. */
    private static final int HEAD_START = 700;
    private static final double SECONDS_AFTER_THE_END = 20;

    private final LongSupplier seeds;
    private GameSession session;
    private int seat;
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

    void onTime(double seconds) {
        if (session.world().isOver()) {
            secondsOver += seconds;
            if (secondsOver > SECONDS_AFTER_THE_END) restart();
            return;
        }
        debt += seconds * SPEED;
        for (; debt >= 1 && !session.world().isOver(); debt--) session.tick();
    }

    PlayerView view() {
        return session.world().viewOf(seat);
    }
}
