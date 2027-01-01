package org.hsh.games.aoe.web;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** One part of a large view, in a size that an agent can read. */
final class Extract {
    /** A part with more characters than this is only described. */
    static final int LONG = 8000;
    private static final int FIRST = 10;

    private Extract() {
    }

    /** @param path names and numbers with a point between two of them, or an empty text for the names of all parts */
    static Object of(Map<String, Object> view, String path) {
        if (path.isEmpty()) return Map.of("names", names(view));
        Object part = view;
        for (String name : path.split("\\.")) part = step(part, name);
        return Json.write(part).length() > LONG ? describe(part) : Collections.singletonMap("value", part);
    }

    private static Object step(Object part, String name) {
        return switch (part) {
            case Map<?, ?> map -> valueOf(map, name);
            case List<?> list when isIndex(name, list) -> list.get(Integer.parseInt(name));
            case null, default -> throw new IllegalArgumentException("There is no part " + name + " here.");
        };
    }

    /** The keys can be texts or values of an enum. */
    private static Object valueOf(Map<?, ?> map, String name) {
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey().toString().equals(name)) return entry.getValue();
        }
        throw new IllegalArgumentException("There is no part " + name + ". The names here are " + names(map) + ".");
    }

    private static boolean isIndex(String name, List<?> list) {
        return name.matches("\\d{1,7}") && Integer.parseInt(name) < list.size();
    }

    private static List<String> names(Map<?, ?> map) {
        return map.keySet().stream().map(Object::toString).sorted().toList();
    }

    private static Object describe(Object part) {
        return switch (part) {
            case Map<?, ?> map -> Map.of("isShort", true, "names", names(map));
            case List<?> list -> Map.of("isShort", true, "count", list.size(), "first", list.subList(0, Math.min(FIRST, list.size())));
            default -> Map.of("isShort", true, "count", part.toString().length());
        };
    }
}
