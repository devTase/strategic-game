package org.hsh.games.aoe.engine;

/** Cleans text from players. Only characters of one console column pass, so tables stay aligned. */
public final class Names {
    public static final int MIN = 3;
    public static final int MAX = 14;

    private Names() {
    }

    public static String printable(String text) {
        if (text == null) return "";
        StringBuilder clean = new StringBuilder();
        text.codePoints().filter(Names::isPrintable).forEach(clean::appendCodePoint);
        return clean.toString();
    }

    public static boolean isPrintable(int c) {
        return c >= ' ' && c <= '~' || c >= 0xA1 && c <= 0x17F && c != 0xAD;
    }

    public static String clean(String name) {
        String text = printable(name).strip();
        return text.substring(0, Math.min(MAX, text.length())).strip();
    }
}
