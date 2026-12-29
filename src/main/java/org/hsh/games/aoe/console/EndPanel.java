package org.hsh.games.aoe.console;

import org.hsh.games.aoe.engine.PlayerView;
import org.hsh.games.aoe.engine.Victory;

import java.util.List;
import java.util.stream.IntStream;

/** The result of a match. */
final class EndPanel {
    private EndPanel() {
    }

    static void draw(Canvas canvas, Area area, PlayerView view, String career) {
        Victory victory = view.victory();
        boolean won = victory.winner() == view.me().id();
        Area panel = canvas.panel(area, won ? "VICTORY" : "DEFEAT", won ? Tone.GREEN : Tone.RED);
        canvas.line(panel, 0, (won ? "You" : view.nameOf(victory.winner())) + " " + victory.kind().label + ".", won ? Tone.GREEN : Tone.RED);
        int best = view.ranking().getFirst().score();
        int line = 2;
        canvas.cell(panel, line, 0, "PLAYER", Tone.DIM, 16);
        canvas.cell(panel, line, 18, "PHASE", Tone.DIM, 6);
        canvas.cell(panel, line, 25, "CITY", Tone.DIM, 5);
        canvas.cell(panel, line, 31, "SCORE", Tone.DIM, 6);
        for (PlayerView.Rival player : view.ranking()) {
            line++;
            Tone tone = player.id() == view.me().id() ? Tone.PINK : Tone.TEXT;
            canvas.cell(panel, line, 0, player.name(), tone, 16);
            canvas.cell(panel, line, 18, String.valueOf(player.phase().level()), tone, 6);
            canvas.cell(panel, line, 25, String.valueOf(player.districts()), tone, 5);
            canvas.cell(panel, line, 31, String.valueOf(player.score()), Tone.YELLOW, 6);
            int columns = panel.width() - 39;
            canvas.sparkline(panel, line, 39, columns, fullMatch(view.scoreHistory(player.id()), columns), tone, 0, best);
        }
        var stats = view.me().stats();
        String[] facts = {"Constructions " + stats.built(), "Raids won " + stats.raidsWon() + ", lost " + stats.raidsLost() + ", repelled " + stats.raidsRepelled(),
                "Spy missions " + stats.spySuccesses(), "Operatives lost " + stats.operativesLost(), "Achievements " + view.me().achievements().size()};
        line += 2;
        canvas.line(panel, line++, career, Tone.CYAN);
        for (String fact : facts) canvas.line(panel, line++, fact, Tone.TEXT);
    }

    /** Picks values at equal distances, so that the chart shows the match from the start to the end. */
    private static List<Double> fullMatch(List<Integer> history, int columns) {
        if (history.size() <= columns) return history.stream().map(Integer::doubleValue).toList();
        return IntStream.range(0, columns)
                .mapToObj(i -> (double) history.get(i * (history.size() - 1) / (columns - 1)))
                .toList();
    }
}
