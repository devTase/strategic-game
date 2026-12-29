package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A rebel cell: an alliance with a shared vault. Its level gives income to all members. */
public final class Cell implements Serializable {
    private static final long serialVersionUID = 1967257158563618250L;

    private final int id;
    private final String name;
    final List<Integer> members = new ArrayList<>();
    final Map<Integer, Integer> given = new HashMap<>();
    int level;
    int vault;

    Cell(int id, String name, int leader) {
        this.id = id;
        this.name = name;
        members.add(leader);
    }

    public int id() {
        return id;
    }

    public String name() {
        return name;
    }

    /** Faction ids. The first one is the leader. */
    public List<Integer> members() {
        return Collections.unmodifiableList(members);
    }

    public int leader() {
        return members.getFirst();
    }

    public int level() {
        return level;
    }

    /** Value in the vault, on the way to the next level. */
    public int vault() {
        return vault;
    }

    public int givenBy(int factionId) {
        return given.getOrDefault(factionId, 0);
    }

    public String rankOf(int factionId) {
        if (factionId == leader()) return "Cell Leader";
        int value = givenBy(factionId);
        return value >= 12_000 ? "Operator" : value >= 3_000 ? "Infiltrator" : "Hacker";
    }
}
