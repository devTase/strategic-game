package org.hsh.games.aoe.web;

import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.Map;
import java.util.SequencedMap;

/** Writes maps, lists, texts, numbers and booleans as JSON. The page only reads, so there is no parser. */
final class Json {
    private Json() {
    }

    static String write(Object value) {
        StringBuilder out = new StringBuilder();
        write(value, out);
        return out.toString();
    }

    private static void write(Object value, StringBuilder out) {
        switch (value) {
            case null -> out.append("null");
            case Map<?, ?> map -> {
                out.append('{');
                for (Iterator<? extends Map.Entry<?, ?>> i = entries(map).iterator(); i.hasNext(); ) {
                    Map.Entry<?, ?> entry = i.next();
                    text(entry.getKey().toString(), out);
                    out.append(':');
                    write(entry.getValue(), out);
                    if (i.hasNext()) out.append(',');
                }
                out.append('}');
            }
            case Iterable<?> list -> {
                out.append('[');
                for (Iterator<?> i = list.iterator(); i.hasNext(); ) {
                    write(i.next(), out);
                    if (i.hasNext()) out.append(',');
                }
                out.append(']');
            }
            case Double number when !Double.isFinite(number) -> out.append("null");
            case Number number -> out.append(number);
            case Boolean flag -> out.append(flag);
            default -> text(value.toString(), out);
        }
    }

    /** The order of a map such as {@code Map.of} changes with each start of Java. Sorted by name, equal games give equal texts. */
    private static Collection<? extends Map.Entry<?, ?>> entries(Map<?, ?> map) {
        if (map instanceof SequencedMap<?, ?> || map instanceof EnumMap<?, ?>) return map.entrySet();
        return map.entrySet().stream().sorted(Comparator.comparing(e -> e.getKey().toString())).toList();
    }

    private static void text(String text, StringBuilder out) {
        out.append('"');
        for (char c : text.toCharArray()) {
            if (c == '"' || c == '\\') out.append('\\').append(c);
            else if (c < ' ') out.append(String.format("\\u%04x", (int) c));
            else out.append(c);
        }
        out.append('"');
    }
}
