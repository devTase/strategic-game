package org.hsh.games.aoe.console;

import java.util.ArrayList;
import java.util.List;

final class TitleScene implements Scene {
    private static final String[] LOGO = {
            "█▄ █ █▀▀ █▀█ █▄ █   █▀█ █▀▀ █▄▄ █▀▀ █   █   █ █▀█ █▄ █",
            "█ ▀█ ██▄ █▄█ █ ▀█   █▀▄ ██▄ █▄█ ██▄ █▄▄ █▄▄ █ █▄█ █ ▀█"};
    private static final String CONTINUE = "Continue";
    private static final String NEW = "New match";
    private static final String CAREER = "Career";
    private static final String HELP = "How to play";
    private static final String QUIT = "Quit";

    private final App app;
    private final List<String> options = new ArrayList<>();
    private int row;
    private String message = "";

    TitleScene(App app) {
        this.app = app;
        if (app.storage.hasMatch()) options.add(CONTINUE);
        options.addAll(List.of(NEW, CAREER, HELP, QUIT));
    }

    @Override
    public void draw(Canvas canvas) {
        int middle = canvas.width() / 2;
        int top = canvas.height() / 2 - 8;
        canvas.strong(middle - LOGO[0].length() / 2, top, LOGO[0], Tone.PINK);
        canvas.strong(middle - LOGO[1].length() / 2, top + 1, LOGO[1], Tone.CYAN);
        center(canvas, top + 3, "Build your cell. Hack the city. Reach Exo-Reality first.", Tone.DIM);
        Area menu = canvas.panel(new Area(middle - 15, top + 5, 30, options.size() + 2), "MENU", Tone.PINK);
        for (int i = 0; i < options.size(); i++) {
            canvas.line(menu, i, options.get(i), i == row ? Tone.CYAN : Tone.TEXT);
            if (i == row) canvas.highlight(menu, i);
        }
        if (app.profile.matches > 0) {
            center(canvas, top + 13, "Level " + app.profile.level() + " " + app.profile.title(), Tone.YELLOW);
        }
        center(canvas, top + 15, message, Tone.RED);
        canvas.text(1, canvas.height() - 1, "[↑↓] Select  [Enter] Open", Tone.DIM);
    }

    private static void center(Canvas canvas, int y, String text, Tone tone) {
        canvas.text(Math.max(0, (canvas.width() - text.length()) / 2), y, text, tone);
    }

    @Override
    public void onKey(Key key) {
        if (key.is(Key.Kind.UP)) row = Math.max(0, row - 1);
        else if (key.is(Key.Kind.DOWN)) row = Math.min(options.size() - 1, row + 1);
        else if (key.is('q')) app.quit();
        else if (key.is(Key.Kind.ENTER)) open(options.get(row));
    }

    private void open(String option) {
        switch (option) {
            case CONTINUE -> app.storage.loadMatch().ifPresentOrElse(
                    session -> app.show(new MatchScene(app, session)),
                    () -> message = "This save is damaged, or it is from an older version.");
            case NEW -> app.show(new SetupScene(app));
            case CAREER -> app.show(new CareerScene(app));
            case HELP -> app.show(new HelpScene(app, this));
            default -> app.quit();
        }
    }
}
