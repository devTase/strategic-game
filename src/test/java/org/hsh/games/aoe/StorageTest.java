package org.hsh.games.aoe;

import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.Mode;
import org.hsh.games.aoe.engine.Origin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class StorageTest {
    @TempDir
    Path folder;

    private static String state(GameSession session) {
        StringBuilder text = new StringBuilder("" + session.world().tick());
        for (Faction f : session.world().factions()) text.append(' ').append(session.world().score(f));
        return text.toString();
    }

    @Test
    void aLoadedMatchContinuesExactlyLikeTheOriginal() throws IOException {
        Storage storage = new Storage(folder.resolve("new/folder"));
        GameSession original = GameSession.withPlayer("Tester", Origin.NOMAD, 4, Difficulty.HARD, MatchLength.ENDLESS, Mode.CLASSIC, 3);
        for (int i = 0; i < 1200; i++) original.tick();
        storage.saveMatch(original);
        GameSession loaded = storage.loadMatch().orElseThrow();
        for (int i = 0; i < 600; i++) {
            original.tick();
            loaded.tick();
        }
        assertEquals(state(original), state(loaded));
    }

    @Test
    void aDamagedOrForeignSaveIsRefused() throws IOException {
        Storage storage = new Storage(folder);
        assertTrue(storage.loadMatch().isEmpty());
        Files.writeString(folder.resolve("match.sav"), "not a save");
        assertTrue(storage.loadMatch().isEmpty());
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(folder.resolve("match.sav")))) {
            out.writeObject(new File("x"));
        }
        assertTrue(storage.loadMatch().isEmpty());
    }

    @Test
    void theProfileSurvivesBadValues() throws IOException {
        Storage storage = new Storage(folder);
        Profile profile = new Profile();
        profile.name = "Neo";
        profile.wins = 4;
        profile.origin = Origin.SOLDIER;
        profile.difficulty = Difficulty.HARD;
        storage.saveProfile(profile.toProperties());
        Profile loaded = Profile.from(storage.loadProfile());
        assertEquals("Neo", loaded.name);
        assertEquals(4, loaded.wins);
        assertEquals(Origin.SOLDIER, loaded.origin);
        assertEquals(Difficulty.HARD, loaded.difficulty);

        Properties bad = new Properties();
        bad.setProperty("bots", "900");
        bad.setProperty("difficulty", "GOD");
        bad.setProperty("name", "\u001B[31m");
        Profile safe = Profile.from(bad);
        assertEquals(5, safe.bots);
        assertEquals(Difficulty.NORMAL, safe.difficulty);
        assertFalse(safe.name.contains("\u001B"));
    }

    @Test
    void aCareerGrowsWithEachMatchAndSurvivesTheFile() {
        Profile profile = new Profile();
        for (int seed = 0; seed < 3; seed++) {
            GameSession session = GameSession.withPlayer("Tester", Origin.NOMAD, 2, Difficulty.EASY, MatchLength.BLITZ, Mode.CLASSIC, seed);
            while (!session.world().isOver()) session.tick();
            int before = profile.xp;
            assertEquals(profile.record(session), profile.xp - before);
        }
        Profile loaded = Profile.from(profile.toProperties());
        assertEquals(profile.toProperties(), loaded.toProperties());
        assertEquals(3, loaded.matches);
        assertEquals(1, loaded.level());
        loaded.xp = Profile.xpFor(4);
        assertEquals(4, loaded.level());
        assertEquals("Runner", loaded.title());
        assertTrue(loaded.bestScore > 0);
    }

    @Test
    void anOldProfileGetsExperienceForItsMatches() {
        Properties old = new Properties();
        old.setProperty("matches", "3");
        old.setProperty("wins", "1");
        assertEquals(500, Profile.from(old).xp);
    }
}
