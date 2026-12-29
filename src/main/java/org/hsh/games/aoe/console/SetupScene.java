package org.hsh.games.aoe.console;

import org.hsh.games.aoe.GameSession;
import org.hsh.games.aoe.MatchLength;
import org.hsh.games.aoe.Profile;
import org.hsh.games.aoe.bots.BotRoster;
import org.hsh.games.aoe.bots.Difficulty;
import org.hsh.games.aoe.engine.Mode;
import org.hsh.games.aoe.engine.Names;
import org.hsh.games.aoe.engine.Origin;

/** Choices for a new match. */
final class SetupScene implements Scene {
    private static final int NAME = 0;
    private static final int ORIGIN = 1;
    private static final int BOTS = 2;
    private static final int LEVEL = 3;
    private static final int LENGTH = 4;
    private static final int MODE = 5;
    private static final int START = 6;

    private final App app;
    private final Profile choice;
    private final StringBuilder name;
    private int row;
    private String message = "";

    SetupScene(App app) {
        this.app = app;
        this.choice = app.profile;
        this.name = new StringBuilder(choice.name);
    }

    @Override
    public void draw(Canvas canvas) {
        Area form = canvas.panel(new Area(canvas.width() / 2 - 36, canvas.height() / 2 - 6, 72, 12), "NEW MATCH", Tone.PINK);
        field(canvas, form, NAME, "Your name", name + (row == NAME ? "_" : ""));
        field(canvas, form, ORIGIN, "Origin", arrows(ORIGIN, choice.origin.label) + "  " + choice.origin.effect);
        field(canvas, form, BOTS, "Bots", arrows(BOTS, String.valueOf(choice.bots)));
        field(canvas, form, LEVEL, "Difficulty", arrows(LEVEL, choice.difficulty.label));
        String limit = choice.length.ticks == 0 ? "no time limit" : choice.length.ticks / 60 + " min at speed 1x";
        field(canvas, form, LENGTH, "Length", arrows(LENGTH, choice.length.label) + "  " + limit);
        field(canvas, form, MODE, "Mode", arrows(MODE, choice.mode.label) + "  " + choice.mode.effect);
        canvas.cell(form, 7, 0, "Start the match", row == START ? Tone.CYAN : Tone.GREEN, 20);
        if (row == START) canvas.highlight(form, 7);
        canvas.line(form, 9, message, Tone.RED);
        if (app.storage.hasMatch()) canvas.text(form.x(), form.y() + 11, "A new match replaces your saved match.", Tone.YELLOW);
        canvas.text(1, canvas.height() - 1, "[↑↓] Select  [←→] Change  [Enter] Next  [Esc] Back", Tone.DIM);
    }

    private void field(Canvas canvas, Area form, int index, String label, String value) {
        canvas.cell(form, index, 0, label, Tone.DIM, 14);
        canvas.cell(form, index, 14, value, index == row ? Tone.CYAN : Tone.TEXT, 54);
    }

    private String arrows(int index, String value) {
        return index == row ? "◄ " + value + " ►" : "  " + value;
    }

    @Override
    public void onKey(Key key) {
        switch (key.kind()) {
            case ESCAPE -> app.show(new TitleScene(app));
            case UP -> row = Math.max(NAME, row - 1);
            case DOWN, TAB -> row = Math.min(START, row + 1);
            case ENTER -> {
                if (row == START) start();
                else row++;
            }
            case LEFT -> change(-1);
            case RIGHT -> change(1);
            case BACKSPACE -> {
                if (row == NAME && !name.isEmpty()) name.setLength(name.length() - 1);
            }
            case SYMBOL -> {
                if (row == NAME && name.length() < Names.MAX && Names.isPrintable(key.symbol())) name.append(key.symbol());
            }
            default -> { }
        }
    }

    private void change(int step) {
        switch (row) {
            case ORIGIN -> choice.origin = next(Origin.values(), choice.origin.ordinal() + step);
            case BOTS -> choice.bots = Math.clamp(choice.bots + step, 1, BotRoster.MAX_BOTS);
            case LEVEL -> choice.difficulty = next(Difficulty.values(), choice.difficulty.ordinal() + step);
            case LENGTH -> choice.length = next(MatchLength.values(), choice.length.ordinal() + step);
            case MODE -> choice.mode = next(Mode.values(), choice.mode.ordinal() + step);
            default -> { }
        }
    }

    private static <T> T next(T[] values, int index) {
        return values[Math.floorMod(index, values.length)];
    }

    private void start() {
        String clean = Names.clean(name.toString());
        if (clean.length() < Names.MIN) {
            message = "The name needs " + Names.MIN + " characters or more.";
            row = NAME;
            return;
        }
        choice.name = clean;
        app.saveProfile();
        GameSession session = GameSession.withPlayer(clean, choice.origin, choice.bots, choice.difficulty, choice.length, choice.mode, app.seeds.getAsLong());
        session.world().restoreDailyDrop(GameSession.PLAYER, choice.lastDropDay, choice.dropStreak);
        app.show(new MatchScene(app, session));
    }
}
