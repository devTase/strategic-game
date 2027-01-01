package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The battalions of a town and its wars. No number here is a tick of the realm or a place on the map, so all of it moves
 * with the town to another land.
 */
final class Host implements Serializable {
    private static final long serialVersionUID = 1;
    /** The list has only the last ones. */
    private static final int MOST_TRIUMPHS = 30;

    final List<Battalion> battalions = new ArrayList<>();
    int lastBattalion;
    /** The battle that goes on, or null, and how many there were. */
    War war;
    int wars;
    int won;
    int lost;
    int laurels;
    /** The best {@link Glory} that the town had. */
    int glory;
    final List<Triumph> triumphs = new ArrayList<>();
    /** The great enemy that offers a battle, or null, and the ticks until it leaves or the next one comes. */
    Menace menace;
    Menace lastMenace = Menace.TROLLS;
    int menaceLeft;
    /** The towns that lost a war, and the ticks until they have a new army. */
    final Map<Integer, Integer> rests = new TreeMap<>();
    /** The towns that the player rules or can rule. It stays in the land when the town moves. */
    Dominion dominion = new Dominion();

    Battalion battalion(int id) {
        return battalions.stream().filter(b -> b.id == id).findFirst().orElse(null);
    }

    int ready() {
        return battalions.stream().mapToInt(Battalion::ready).sum();
    }

    void add(Triumph triumph) {
        triumphs.addFirst(triumph);
        while (triumphs.size() > MOST_TRIUMPHS) triumphs.removeLast();
    }
}
