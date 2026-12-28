package org.hsh.games.aoe.console;

import java.util.Arrays;
import java.util.List;

/**
 * A grid of cells. Each cell has one character of one column, so frames cannot break.
 * Emoji are not permitted here: terminals do not agree about their width (see CanvasTest).
 */
public final class Canvas {
    private static final String LEVELS = "▁▂▃▄▅▆▇█";

    private final int width;
    private final int height;
    private final char[][] symbols;
    private final Tone[][] tones;
    private final boolean[][] bold;
    private final boolean[][] inverse;

    public Canvas(int width, int height) {
        this.width = width;
        this.height = height;
        this.symbols = new char[height][width];
        this.tones = new Tone[height][width];
        this.bold = new boolean[height][width];
        this.inverse = new boolean[height][width];
        for (char[] row : symbols) Arrays.fill(row, ' ');
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public Area area() {
        return new Area(0, 0, width, height);
    }

    // --- Text ---

    public void text(int x, int y, String text, Tone tone) {
        text(x, y, text, tone, false, width - x);
    }

    public void strong(int x, int y, String text, Tone tone) {
        text(x, y, text, tone, true, width - x);
    }

    /** Text in an area. It ends with … if it is too long. */
    public void line(Area area, int row, String text, Tone tone) {
        cell(area, row, 0, text, tone, area.width());
    }

    /** Text in one column of a table. */
    public void cell(Area area, int row, int column, String text, Tone tone, int columns) {
        if (row < 0 || row >= area.height()) return;
        text(area.x() + column, area.y() + row, text, tone, false, Math.min(columns, area.width() - column));
    }

    public void cellRight(Area area, int row, int column, String text, Tone tone, int columns) {
        cell(area, row, column + Math.max(0, columns - text.length()), text, tone, columns);
    }

    private void text(int x, int y, String text, Tone tone, boolean strong, int max) {
        if (max <= 0 || y < 0 || y >= height) return;
        String shown = text.length() > max ? text.substring(0, max - 1) + "…" : text;
        for (int i = 0; i < shown.length() && x + i < width; i++) {
            if (x + i < 0) continue;
            symbols[y][x + i] = shown.charAt(i);
            tones[y][x + i] = tone;
            bold[y][x + i] = strong;
        }
    }

    public void highlight(Area area, int row) {
        int y = area.y() + row;
        if (row < 0 || row >= area.height() || y >= height) return;
        for (int x = Math.max(0, area.x() - 1); x < Math.min(width, area.x() + area.width() + 1); x++) inverse[y][x] = true;
    }

    // --- Shapes ---

    /** Draws a frame with a title and returns the area for its content. */
    public Area panel(Area a, String title, Tone tone) {
        String edge = "─".repeat(Math.max(0, a.width() - 2));
        text(a.x(), a.y(), "╭" + edge + "╮", Tone.FRAME);
        for (int y = a.y() + 1; y < a.y() + a.height() - 1; y++) {
            text(a.x(), y, "│", Tone.FRAME);
            text(a.x() + a.width() - 1, y, "│", Tone.FRAME);
        }
        text(a.x(), a.y() + a.height() - 1, "╰" + edge + "╯", Tone.FRAME);
        text(a.x() + 2, a.y(), " " + title + " ", tone, true, a.width() - 4);
        return a.inner();
    }

    public void bar(Area area, int row, int column, int columns, double ratio, Tone tone) {
        int full = (int) Math.round(Math.clamp(ratio, 0, 1) * columns);
        cell(area, row, column, "█".repeat(full), tone, columns);
        cell(area, row, column + full, "░".repeat(columns - full), Tone.DIM, columns - full);
    }

    /** A small chart of the last values, scaled between the lowest and the highest. */
    public void sparkline(Area area, int row, int column, int columns, List<Double> values, Tone tone) {
        List<Double> shown = last(values, columns);
        double low = shown.stream().mapToDouble(v -> v).min().orElse(0);
        double high = shown.stream().mapToDouble(v -> v).max().orElse(1);
        sparkline(area, row, column, columns, values, tone, low, high);
    }

    private static List<Double> last(List<Double> values, int count) {
        return values.subList(Math.max(0, values.size() - count), values.size());
    }

    /** The same chart with a fixed scale, to compare many charts. */
    public void sparkline(Area area, int row, int column, int columns, List<Double> values, Tone tone, double low, double high) {
        List<Double> shown = last(values, columns);
        StringBuilder chart = new StringBuilder();
        for (double value : shown) {
            int level = high - low < 1e-9 ? 3 : (int) Math.round(Math.clamp((value - low) / (high - low), 0, 1) * (LEVELS.length() - 1));
            chart.append(LEVELS.charAt(level));
        }
        cell(area, row, column, chart.toString(), tone, columns);
    }

    // --- Output ---

    public String plainLine(int y) {
        char[] line = symbols[y].clone();
        // Plain text has no colour, so an arrow shows the selected row.
        for (int x = 0; x < width; x++) {
            if (!inverse[y][x]) continue;
            line[x] = '>';
            break;
        }
        return new String(line);
    }

    public String ansiLine(int y) {
        StringBuilder out = new StringBuilder();
        String style = "";
        for (int x = 0; x < width; x++) {
            Tone tone = tones[y][x] == null ? Tone.TEXT : tones[y][x];
            String next = "\u001B[0;" + (bold[y][x] ? "1;" : "") + (inverse[y][x] ? "7;" : "") + "38;5;" + tone.code + "m";
            if (!next.equals(style)) {
                out.append(next);
                style = next;
            }
            out.append(symbols[y][x]);
        }
        return out.append("\u001B[0m").toString();
    }
}
