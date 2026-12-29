package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.Contract;
import org.hsh.games.aoe.engine.ContractBoard;
import org.hsh.games.aoe.engine.LogEntry;
import org.hsh.games.aoe.engine.PlayerView;

import java.util.List;

/** Contracts, the full news feed and the chat. */
final class JobsTab extends Tab {
    private static final int PAGE = 5;
    private int skip;

    JobsTab(MatchScene match) {
        super(match);
    }

    @Override
    String title() {
        return "Jobs";
    }

    @Override
    String hints() {
        return "[↑↓] Contract  [Enter] Take  [←→] Scroll news  [C]hat";
    }

    @Override
    void draw(Canvas canvas, Area area) {
        ContractBoard board = me().contracts();
        int rows = ContractBoard.OFFERS + 4;
        contracts(canvas, canvas.panel(area.top(rows), "CONTRACTS  " + me().stats().contracts() + " done", Tone.YELLOW), board);
        news(canvas, canvas.panel(area.below(rows), "NEWS", Tone.VIOLET), view(), skip);
    }

    private void contracts(Canvas canvas, Area area, ContractBoard board) {
        Contract active = board.active();
        if (active == null) canvas.line(area, 0, "No active contract", Tone.DIM);
        else {
            int done = board.progress(me());
            canvas.cell(area, 0, 0, active.goal(), Tone.CYAN, 34);
            canvas.bar(area, 0, 35, 10, (double) done / active.amount(), Tone.CYAN);
            canvas.cell(area, 0, 47, done + "/" + active.amount(), Tone.TEXT, 11);
            canvas.cell(area, 0, 59, clock(board.deadline() - view().tick()), Tone.ORANGE, 5);
            canvas.cell(area, 0, 65, "+" + active.reward(), Tone.YELLOW, 11);
        }
        List<Contract> offers = board.offers();
        int chosen = selected(offers.size());
        for (int i = 0; i < offers.size(); i++) {
            canvas.cell(area, i + 1, 0, offers.get(i).goal(), active == null ? Tone.TEXT : Tone.DIM, 34);
            canvas.cell(area, i + 1, 47, clock(ContractBoard.TIME_LIMIT), Tone.DIM, 11);
            canvas.cell(area, i + 1, 65, "+" + offers.get(i).reward(), active == null ? Tone.YELLOW : Tone.DIM, 11);
            if (i == chosen) canvas.highlight(area, i + 1);
        }
        canvas.line(area, ContractBoard.OFFERS + 1, "New offers in " + clock(Math.max(0, board.nextOffers() - view().tick())), Tone.DIM);
    }

    /** The newest line is at the top. Long lines continue on the next row. */
    static void news(Canvas canvas, Area area, PlayerView view, int skip) {
        List<LogEntry> entries = view.news();
        int width = area.width() - 7;
        int line = 0;
        for (int i = skip; i < entries.size() && line < area.height(); i++) {
            LogEntry entry = entries.get(i);
            canvas.cell(area, line, 0, clock(entry.tick()), Tone.DIM, 6);
            String rest = entry.text();
            while (!rest.isEmpty() && line < area.height()) {
                int cut = rest.length() <= width ? rest.length() : rest.lastIndexOf(' ', width);
                if (cut <= 0) cut = width;
                canvas.cell(area, line++, 7, rest.substring(0, cut), Tone.of(entry.kind()), width);
                rest = rest.substring(cut).strip();
            }
        }
    }

    @Override
    void onKey(Key key) {
        if (moved(key, me().contracts().offers().size())) return;
        if (key.is(Key.Kind.ENTER)) send(new Command.TakeContract(row));
        else if (key.is(Key.Kind.LEFT)) skip = Math.max(0, skip - PAGE);
        else if (key.is(Key.Kind.RIGHT)) skip = Math.clamp(skip + PAGE, 0, Math.max(0, view().news().size() - PAGE));
        else if (key.is('c')) match.ask("Say", text -> send(new Command.Say(text)));
    }
}
