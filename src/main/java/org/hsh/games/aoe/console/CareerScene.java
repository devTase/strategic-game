package org.hsh.games.aoe.console;

import org.hsh.games.aoe.Profile;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.engine.Achievement;

/** Level, records and all achievements of the player, over all matches. */
final class CareerScene implements Scene {
    private final App app;

    CareerScene(App app) {
        this.app = app;
    }

    @Override
    public void draw(Canvas canvas) {
        Profile p = app.profile;
        Area page = new Area(canvas.width() / 2 - 40, canvas.height() / 2 - 12, 80, 23);
        Area top = canvas.panel(page.top(9), p.name.toUpperCase() + ", " + p.title().toUpperCase(), Tone.PINK);
        int from = Profile.xpFor(p.level());
        int to = Profile.xpFor(p.level() + 1);
        canvas.cell(top, 0, 0, "Level " + p.level(), Tone.CYAN, 10);
        canvas.bar(top, 0, 11, 40, (double) (p.xp - from) / (to - from), Tone.CYAN);
        canvas.cell(top, 0, 53, p.xp + "/" + to + " XP", Tone.TEXT, 22);
        fact(canvas, top, 2, 0, "Matches", String.valueOf(p.matches));
        fact(canvas, top, 3, 0, "Wins", String.valueOf(p.wins));
        fact(canvas, top, 4, 0, "Best streak", String.valueOf(p.bestStreak));
        fact(canvas, top, 5, 0, "Best score", String.valueOf(p.bestScore));
        fact(canvas, top, 6, 0, "Fastest win", p.fastestWin == 0 ? "-" : Tab.clock(p.fastestWin));
        for (Difficulty level : Difficulty.values()) {
            fact(canvas, top, 2 + level.ordinal(), 40, "Wins on " + level.label, String.valueOf(p.winsOn(level)));
        }
        Achievement[] all = Achievement.values();
        Area list = canvas.panel(page.below(9), "ACHIEVEMENTS " + p.achievements.size() + "/" + all.length, Tone.YELLOW);
        for (Achievement a : all) {
            boolean done = p.achievements.contains(a);
            canvas.cell(list, a.ordinal() / 3, a.ordinal() % 3 * 25, (done ? "■ " : "□ ") + a.label, done ? Tone.GREEN : Tone.DIM, 24);
        }
        canvas.text(1, canvas.height() - 1, "[Esc] Back", Tone.DIM);
    }

    private static void fact(Canvas canvas, Area area, int line, int column, String label, String value) {
        canvas.cell(area, line, column, label, Tone.DIM, 16);
        canvas.cell(area, line, column + 17, value, Tone.TEXT, 12);
    }

    @Override
    public void onKey(Key key) {
        app.show(new TitleScene(app));
    }
}
