package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Cost;
import org.hsh.games.aoe.engine.Faction;
import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.ResourceType;

/** One page of the match screen. */
abstract class Tab {
    protected final MatchScene match;
    protected int row;

    Tab(MatchScene match) {
        this.match = match;
    }

    abstract String title();

    /** Keys of this page, for the bottom line. */
    abstract String hints();

    abstract void draw(Canvas canvas, Area area);

    /** Keys that the match screen does not use itself. */
    abstract void onKey(Key key);

    protected PlayerView view() {
        return match.view();
    }

    protected Faction me() {
        return view().me();
    }

    protected void send(Command command) {
        match.report(view().execute(command));
    }

    /** Moves the selection. Returns true if the key was an arrow up or down. */
    protected boolean moved(Key key, int rows) {
        int step = key.is(Key.Kind.UP) ? -1 : key.is(Key.Kind.DOWN) ? 1 : 0;
        if (step != 0) row = Math.clamp(row + step, 0, Math.max(0, rows - 1));
        return step != 0;
    }

    /** Keeps the selection inside a list that can get shorter. */
    protected int selected(int rows) {
        row = Math.clamp(row, 0, Math.max(0, rows - 1));
        return row;
    }

    /** First row to show, so the selected row is always on the screen. */
    protected static int firstRow(int selected, int visible) {
        return Math.max(0, selected - Math.max(1, visible) + 1);
    }

    /** Writes a cost in colour. Red parts are missing. Returns the next free column. */
    protected int cost(Canvas canvas, Area area, int line, int column, Cost cost) {
        for (var e : cost.amounts().entrySet()) {
            boolean enough = me().amount(e.getKey()) >= e.getValue();
            String text = compact(e.getValue()) + " " + e.getKey().code;
            canvas.cell(area, line, column, text, enough ? Tone.of(e.getKey()) : Tone.RED, text.length());
            column += text.length() + 2;
        }
        return column;
    }

    protected static boolean isUnlocked(Faction me, ResourceType type) {
        return type.unlockPhase <= me.phase().level();
    }

    static String compact(int number) {
        return number < 10_000 ? String.valueOf(number) : number / 1000 + "k";
    }

    static String clock(int ticks) {
        return ticks / 60 + ":" + String.format("%02d", ticks % 60);
    }
}
