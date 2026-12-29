package org.hsh.games.aoe;

import org.hsh.games.aoe.engine.PlayerView;

import java.io.IOException;

/** The match of a person: it saves itself while it runs, and it goes into the career when it ends. */
public final class PlayedMatch {
    private static final int AUTOSAVE_TICKS = 300;

    private final GameSession session;
    private final Storage storage;
    private final Profile profile;
    private final boolean savesItself;
    private String career = "";
    private String problem;
    private boolean isRecorded;

    /** @param savesItself false for scripts and tests, which save only when they ask for it */
    public PlayedMatch(GameSession session, Storage storage, Profile profile, boolean savesItself) {
        this.session = session;
        this.storage = storage;
        this.profile = profile;
        this.savesItself = savesItself;
    }

    public PlayerView view() {
        return session.playerView();
    }

    public GameSession session() {
        return session;
    }

    public boolean isOver() {
        return view().victory() != null;
    }

    /** What this match added to the career, or an empty text before the end. */
    public String career() {
        return career;
    }

    /** Returns the last problem with the files one time, or null. */
    public String takeProblem() {
        String last = problem;
        problem = null;
        return last;
    }

    public void run(int ticks) {
        for (int i = 0; i < ticks && !isOver(); i++) {
            session.tick();
            if (savesItself && !isOver() && view().tick() % AUTOSAVE_TICKS == 0) save();
        }
        if (isOver() && !isRecorded) finish();
    }

    private void finish() {
        isRecorded = true;
        int before = profile.level();
        int xp = profile.record(session);
        career = "+" + xp + " XP, level " + profile.level() + " " + profile.title() + (profile.level() > before ? ", level up!" : "");
        try {
            storage.saveProfile(profile.toProperties());
            storage.deleteMatch();
        } catch (IOException e) {
            problem = "Could not save the result: " + e.getMessage();
        }
    }

    /** Returns true if the match is safe on the disk. */
    public boolean save() {
        try {
            storage.saveMatch(session);
            return true;
        } catch (IOException e) {
            problem = "Could not save: " + e.getMessage();
            return false;
        }
    }

    /** The player goes away. A match that is over has no save. */
    public void leave() {
        if (savesItself && !isOver()) save();
    }
}
