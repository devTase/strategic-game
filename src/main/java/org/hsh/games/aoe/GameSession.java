package org.hsh.games.aoe;

import org.hsh.games.aoe.bots.Bot;
import org.hsh.games.aoe.bots.BotRoster;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.engine.Mode;
import org.hsh.games.aoe.engine.Origin;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.World;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** One match: the world, its bots, and at most one person. This object is what a save file contains. */
public final class GameSession implements Serializable {
    private static final long serialVersionUID = 1;
    /** Faction id of the person. In a simulation, a bot has this seat. */
    public static final int PLAYER = 0;

    private final World world;
    private final List<Bot> bots = new ArrayList<>();

    private GameSession(World world) {
        this.world = world;
    }

    public static GameSession withPlayer(String name, Origin origin, int bots, Difficulty difficulty, MatchLength length, Mode mode, long seed) {
        GameSession session = new GameSession(new World(seed, length.ticks, mode));
        session.world.addPlayer(name, true, origin);
        session.addBots(bots, name, difficulty, new Random(seed + 1));
        return session;
    }

    /** A new match with the choices of the player. It continues the daily streak. */
    public static GameSession withPlayer(Profile choice, long seed) {
        GameSession session = withPlayer(choice.name, choice.origin, choice.bots, choice.difficulty, choice.length, choice.mode, seed);
        session.world.restoreDailyDrop(PLAYER, choice.lastDropDay, choice.dropStreak);
        return session;
    }

    public static GameSession botsOnly(int bots, Difficulty difficulty, int endTick, Mode mode, long seed) {
        GameSession session = new GameSession(new World(seed, endTick, mode));
        session.addBots(bots, "", difficulty, new Random(seed + 1));
        return session;
    }

    private void addBots(int count, String playerName, Difficulty difficulty, Random random) {
        for (BotRoster.Seat seat : BotRoster.pick(count, playerName, random)) {
            int id = world.addPlayer(seat.name(), false, seat.personality().origin);
            bots.add(new Bot(id, seat.personality(), difficulty, random.nextLong()));
        }
    }

    /** One tick of the world. Then each bot can act. */
    public void tick() {
        world.advance();
        if (world.isOver()) return;
        for (Bot bot : bots) bot.act(world.viewOf(bot.factionId()));
    }

    public Difficulty difficulty() {
        return bots.getFirst().difficulty();
    }

    public PlayerView playerView() {
        return world.viewOf(PLAYER);
    }

    public World world() {
        return world;
    }

    public List<Bot> bots() {
        return List.copyOf(bots);
    }
}
