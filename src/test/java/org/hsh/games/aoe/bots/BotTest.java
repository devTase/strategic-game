package org.hsh.games.aoe.bots;

import org.hsh.games.aoe.GameSession;
import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.Mode;
import org.hsh.games.aoe.engine.Origin;
import org.hsh.games.aoe.engine.World;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class BotTest {
    private static String play(long seed) {
        GameSession session = GameSession.botsOnly(4, Difficulty.HARD, 1500, Mode.CLASSIC, seed);
        while (!session.world().isOver()) session.tick();
        StringBuilder result = new StringBuilder();
        for (Faction f : session.world().factions()) result.append(f.name()).append(session.world().score(f)).append(' ');
        return result.toString();
    }

    @Test
    void theSameSeedGivesTheSameMatch() {
        assertEquals(play(5), play(5));
        assertNotEquals(play(5), play(6));
    }

    @Test
    void botsUseAllPartsOfTheGame() {
        int contracts = 0, raids = 0, spies = 0, traded = 0, districts = 0, skills = 0;
        for (int seed = 0; seed < 6; seed++) {
            GameSession session = GameSession.botsOnly(4, Difficulty.HARD, 12_000, Mode.CLASSIC, seed);
            while (!session.world().isOver()) session.tick();
            for (Faction f : session.world().factions()) {
                assertTrue(f.phase().level() >= 5, f.name() + " is stuck in phase " + f.phase().level());
                contracts += f.stats().contracts();
                raids += f.stats().raidsWon();
                spies += f.stats().spySuccesses();
                traded += f.stats().tradedValue();
                districts += session.world().districtsOf(f.id());
                skills += f.skillLevels();
            }
        }
        assertTrue(contracts > 0 && raids > 0 && spies > 0 && traded > 0 && districts > 0 && skills > 0,
                "contracts " + contracts + " raids " + raids + " spies " + spies + " traded " + traded + " districts " + districts + " skills " + skills);
    }

    /** The same style on both sides, so only the difficulty decides. */
    @Test
    void aHardBotBeatsAnEasyBot() {
        int hardWins = 0;
        for (int seed = 0; seed < 8; seed++) {
            World world = new World(seed, 3000, Mode.CLASSIC);
            Bot easy = new Bot(world.addPlayer("Easy", false, Origin.FIXER), Personality.BROKER, Difficulty.EASY, seed);
            Bot hard = new Bot(world.addPlayer("Hard", false, Origin.FIXER), Personality.BROKER, Difficulty.HARD, seed + 1);
            while (!world.isOver()) {
                world.advance();
                easy.act(world.viewOf(0));
                hard.act(world.viewOf(1));
            }
            if (world.victory().winner() == 1) hardWins++;
        }
        assertTrue(hardWins >= 7, "hard won " + hardWins + " of 8");
    }

    @Test
    void eachBotHasItsOwnNameAndNotTheNameOfThePlayer() {
        for (int seed = 0; seed < 20; seed++) {
            List<String> names = BotRoster.pick(BotRoster.MAX_BOTS, "oni-9", new Random(seed)).stream().map(BotRoster.Seat::name).toList();
            assertEquals(BotRoster.MAX_BOTS, names.stream().distinct().count());
            assertFalse(names.contains("Oni-9"));
        }
    }
}
