package org.hsh.games.aoe.console;

/** A rectangle on the canvas. */
public record Area(int x, int y, int width, int height) {
    Area inner() {
        return new Area(x + 2, y + 1, width - 4, height - 2);
    }

    Area left(int columns) {
        return new Area(x, y, columns, height);
    }

    Area right(int columns) {
        return new Area(x + width - columns, y, columns, height);
    }

    Area top(int rows) {
        return new Area(x, y, width, Math.min(rows, height));
    }

    Area below(int rows) {
        return new Area(x, y + rows, width, Math.max(0, height - rows));
    }
}
