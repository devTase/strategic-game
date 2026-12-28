package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.Command;
import org.hsh.games.aoe.engine.LogEntry;
import org.hsh.games.aoe.engine.PlayerView;

import java.util.List;

/** The full news feed and the chat. */
final class NewsTab extends Tab {
    NewsTab(MatchScene match) {
        super(match);
    }

    @Override
    String title() {
        return "News";
    }

    @Override
    String hints() {
        return "[↑↓] Scroll  [C]hat";
    }

    @Override
    void draw(Canvas canvas, Area area) {
        news(canvas, canvas.panel(area, "NEWS", Tone.VIOLET), view(), selected(view().news().size()));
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
        if (moved(key, view().news().size())) return;
        if (key.is('c')) match.ask("Say", text -> send(new Command.Say(text)));
    }
}
