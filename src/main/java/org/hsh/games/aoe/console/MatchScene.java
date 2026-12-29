package org.hsh.games.aoe.console;

import org.hsh.games.aoe.GameSession;
import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.Names;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.ResourceType;
import org.hsh.games.aoe.engine.Result;
import org.hsh.games.aoe.engine.Rules;
import org.hsh.games.aoe.engine.TechPhase;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

/** The match: header, tabs, page, message line and key hints. It also owns the clock. */
final class MatchScene implements Scene {
    private static final int[] SPEEDS = {1, 3, 10, 30};
    private static final int HEADER = 3;
    private static final int FOOTER = 2;
    private static final int MESSAGE_FRAMES = 80;
    private static final int AUTOSAVE_TICKS = 300;
    private static final int PROMPT_LENGTH = 60;

    final StrikeForce strike = new StrikeForce();
    private final App app;
    private final GameSession session;
    private final List<Tab> tabs;
    private int tab;
    private int speed;
    private boolean paused;
    private double tickDebt;
    private Result message;
    private int messageFrames;
    private Prompt prompt;
    private boolean resultSaved;
    private String career = "";

    /** Something that the player answers with Y or N. */
    private record Question(String text, int ticks, Command yes, Command no) {
    }

    private record Prompt(String label, StringBuilder text, Consumer<String> action) {
    }

    MatchScene(App app, GameSession session) {
        this.app = app;
        this.session = session;
        this.tabs = List.of(new OverviewTab(this), new CrewTab(this), new BuildTab(this), new ArmyTab(this),
                new RivalsTab(this), new CityTab(this), new MarketTab(this), new SkillsTab(this), new CellTab(this), new JobsTab(this), new OpsTab(this));
    }

    PlayerView view() {
        return session.playerView();
    }

    void report(Result result) {
        message = result;
        messageFrames = MESSAGE_FRAMES;
    }

    /** Opens a text line. The action gets the text when the player presses Enter. */
    void ask(String label, Consumer<String> action) {
        prompt = new Prompt(label, new StringBuilder(), action);
    }

    // --- Clock ---

    @Override
    public void onTime(double seconds) {
        if (messageFrames > 0) messageFrames--;
        if (paused || prompt != null) return;
        tickDebt += seconds * SPEEDS[speed];
        int ticks = (int) tickDebt;
        tickDebt -= ticks;
        run(ticks);
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks && view().victory() == null; i++) {
            session.tick();
            if (app.isLive() && view().tick() % AUTOSAVE_TICKS == 0) save();
        }
        if (view().victory() != null && !resultSaved) finish();
    }

    private void finish() {
        resultSaved = true;
        int before = app.profile.level();
        int xp = app.profile.record(session);
        career = "+" + xp + " XP, level " + app.profile.level() + " " + app.profile.title() + (app.profile.level() > before ? ", level up!" : "");
        app.saveProfile();
        try {
            app.storage.deleteMatch();
        } catch (IOException e) {
            report(new Result(false, "Could not delete the old save: " + e.getMessage()));
        }
    }

    /** Returns true if the match is safe on the disk. */
    private boolean save() {
        try {
            app.storage.saveMatch(session);
            return true;
        } catch (IOException e) {
            report(new Result(false, "Could not save: " + e.getMessage()));
            return false;
        }
    }

    @Override
    public void onExit() {
        if (app.isLive() && view().victory() == null) save();
    }

    // --- Keys ---

    @Override
    public void onKey(Key key) {
        if (key.is(Key.Kind.WAIT)) {
            messageFrames = 0;
            run(key.ticks());
        } else if (view().victory() != null) {
            if (key.is(Key.Kind.ENTER) || key.is('q')) app.show(new TitleScene(app));
        } else if (prompt != null) {
            onPromptKey(key);
        } else if (key.is(Key.Kind.TAB)) {
            tab = (tab + 1) % tabs.size();
        } else if (key.is(Key.Kind.SYMBOL) && Character.isDigit(key.symbol())) {
            tab = Math.floorMod(key.symbol() - '1', 10);
        } else if (key.is(Key.Kind.SYMBOL) && onGlobalKey(Character.toLowerCase(key.symbol()))) {
            return;
        } else {
            tabs.get(tab).onKey(key);
        }
    }

    private boolean onGlobalKey(char symbol) {
        switch (symbol) {
            case 'p', ' ' -> paused = !paused;
            case '+', '=' -> speed = Math.min(SPEEDS.length - 1, speed + 1);
            case '-' -> speed = Math.max(0, speed - 1);
            case 'o' -> tab = tabs.size() - 1;
            case 'y', 'n' -> {
                Question question = question();
                if (question == null) return false;
                report(view().execute(symbol == 'y' ? question.yes : question.no));
            }
            case 'd' -> claimDrop();
            case 's' -> {
                if (save()) report(new Result(true, "Match saved."));
            }
            case 'q' -> {
                if (save()) app.show(new TitleScene(app));
            }
            case '?', 'h' -> app.show(new HelpScene(app, this));
            default -> {
                return false;
            }
        }
        return true;
    }

    private void claimDrop() {
        Result result = view().execute(new Command.ClaimDrop(app.today.getAsLong()));
        report(result);
        if (!result.ok()) return;
        app.profile.lastDropDay = view().me().lastDropDay();
        app.profile.dropStreak = view().me().dropStreak();
        app.saveProfile();
    }

    private void onPromptKey(Key key) {
        switch (key.kind()) {
            case ESCAPE -> prompt = null;
            case BACKSPACE -> prompt.text.setLength(Math.max(0, prompt.text.length() - 1));
            case SYMBOL -> {
                if (prompt.text.length() < PROMPT_LENGTH && Names.isPrintable(key.symbol())) prompt.text.append(key.symbol());
            }
            case ENTER -> {
                Prompt done = prompt;
                prompt = null;
                done.action.accept(done.text.toString());
            }
            default -> { }
        }
    }

    // --- Drawing ---

    @Override
    public void draw(Canvas canvas) {
        drawHeader(canvas);
        drawResources(canvas);
        Question question = view().victory() == null ? question() : null;
        Area body = new Area(0, HEADER, canvas.width(), canvas.height() - HEADER - FOOTER - (question == null ? 0 : 1));
        if (view().victory() != null) {
            EndPanel.draw(canvas, body, view(), career);
            canvas.text(1, canvas.height() - 1, "[Enter] Main menu", Tone.DIM);
            return;
        }
        drawTabs(canvas);
        tabs.get(tab).draw(canvas, body);
        if (question != null) {
            canvas.strong(1, canvas.height() - 3, "? " + question.text + "  [Y]es [N]o" + (question.ticks > 0 ? "  " + Tab.clock(question.ticks) : ""), Tone.YELLOW);
        }
        drawMessage(canvas, canvas.height() - 2);
        canvas.text(1, canvas.height() - 1, tabs.get(tab).hints(), Tone.DIM);
        String global = "[P]ause [+-] Speed [?] Help [Q]uit";
        if (tabs.get(tab).hints().length() + global.length() + 4 <= canvas.width()) {
            canvas.text(canvas.width() - global.length() - 1, canvas.height() - 1, global, Tone.DIM);
        }
    }

    private void drawHeader(Canvas canvas) {
        PlayerView view = view();
        Faction me = view.me();
        int place = view.ranking().stream().map(PlayerView.Rival::id).toList().indexOf(me.id()) + 1;
        canvas.strong(1, 0, me.name(), Tone.PINK);
        canvas.text(17, 0, "Phase " + me.phase().level() + "/" + TechPhase.values().length + " " + me.phase().label, Tone.CYAN);
        canvas.text(46, 0, "#" + place + "  " + view.score() + " pts", Tone.YELLOW);
        String time = Tab.clock(view.tick()) + (view.endTick() > 0 ? "/" + Tab.clock(view.endTick()) : "");
        String clock = time + (paused ? "  ‖ PAUSED" : "  ► " + SPEEDS[speed] + "x");
        canvas.text(canvas.width() - clock.length() - 1, 0, clock, paused ? Tone.ORANGE : Tone.GREEN);
    }

    private void drawResources(Canvas canvas) {
        Faction me = view().me();
        int step = Math.min(14, (canvas.width() - 2) / ResourceType.values().length);
        int x = 1;
        for (ResourceType type : ResourceType.values()) {
            boolean open = Tab.isUnlocked(me, type);
            canvas.text(x, 1, type.code, open ? Tone.of(type) : Tone.DIM);
            canvas.text(x + 4, 1, open ? Tab.compact(me.amount(type)) : "-", open ? Tone.TEXT : Tone.DIM);
            x += step;
        }
    }

    private void drawTabs(Canvas canvas) {
        boolean wide = canvas.width() >= 110;
        int x = 1;
        for (int i = 0; i < tabs.size(); i++) {
            String label = (i == 10 ? "O" : String.valueOf((i + 1) % 10)) + " " + tabs.get(i).title();
            if (i == tab) canvas.strong(x, 2, label, Tone.PINK);
            else canvas.text(x, 2, label, Tone.DIM);
            x += label.length() + (wide ? 2 : 1);
        }
    }

    /** The open question, or null. */
    private Question question() {
        PlayerView view = view();
        Faction me = view.me();
        if (view.truceOfferFrom() >= 0) {
            return new Question(view.nameOf(view.truceOfferFrom()) + " offers a truce of " + Tab.clock(Rules.TRUCE_TICKS),
                    view.truceOfferTicks(), new Command.AnswerTruce(true), new Command.AnswerTruce(false));
        }
        if (me.dilemma() != null) {
            return new Question(me.dilemma().question + " (" + me.dilemma().cost(me) + ")", me.dilemmaUntil() - view.tick(),
                    new Command.AnswerDilemma(true), new Command.AnswerDilemma(false));
        }
        if (view.invitation() != null) {
            return new Question(view.nameOf(me.inviteFrom()) + " invites you to " + view.invitation(), 0,
                    new Command.AnswerInvite(true), new Command.AnswerInvite(false));
        }
        return null;
    }

    /** The most important thing now: a text line, the last answer, danger, or the event of the city. */
    private void drawMessage(Canvas canvas, int y) {
        PlayerView view = view();
        if (prompt != null) {
            canvas.text(1, y, prompt.label + ": " + prompt.text + "_", Tone.CYAN);
        } else if (message != null && messageFrames > 0) {
            canvas.text(1, y, message.message(), message.ok() ? Tone.GREEN : Tone.RED);
        } else if (!view.threats().isEmpty()) {
            PlayerView.Threat threat = view.threats().getFirst();
            canvas.strong(1, y, "! " + threat.attacker() + " attacks " + threat.place() + " in " + clockOf(threat.ticks())
                    + (threat.power() < 0 ? "" : ", strength " + threat.power() + " against your " + view.defence()), Tone.RED);
        } else if (view.dominator() != null) {
            canvas.strong(1, y, "! " + view.dominator() + " wins by domination in " + clockOf(view.dominationTicksLeft()), Tone.RED);
        } else if (view.event() != null) {
            canvas.text(1, y, "* " + view.event().label + ": " + view.event().effect + " (" + clockOf(view.eventTicksLeft()) + ")", Tone.VIOLET);
        } else if (view.me().isHungry()) {
            canvas.text(1, y, "! No energy. Send more operatives to gather it.", Tone.RED);
        } else if (view.me().lastDropDay() < app.today.getAsLong()) {
            canvas.text(1, y, "* Your daily drop is ready. [D]", Tone.YELLOW);
        } else if (view.me().contracts().active() == null && !view.me().contracts().offers().isEmpty()) {
            canvas.text(1, y, "* Fixers have contracts for you. See tab 0.", Tone.YELLOW);
        } else if (view.tick() < view.mode().peace) {
            canvas.text(1, y, "The city is at peace for " + clockOf(view.mode().peace - view.tick()), Tone.DIM);
        }
    }

    private static String clockOf(int ticks) {
        return Tab.clock(ticks);
    }
}
