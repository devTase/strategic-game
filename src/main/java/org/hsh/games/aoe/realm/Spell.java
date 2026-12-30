package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** One {@link Power} that a hero used some moments ago. {@link Powers} removes it when it is over. */
final class Spell implements Serializable {
    private static final long serialVersionUID = 1;

    final Power power;
    final int owner;
    /** The number of the hero on the map. A power that helps people goes with the hero. */
    final int hero;
    final int at;
    double x;
    double y;
    /** The strength of the hero at the start. */
    final double strength;
    /** The places of the hits, as x and y one after the other. */
    final ArrayList<Double> hits = new ArrayList<>();
    /** The enemies who cannot move because of it. */
    final ArrayList<Integer> held = new ArrayList<>();

    Spell(Power power, Unit hero, int at, double strength) {
        this.power = power;
        this.owner = hero.owner;
        this.hero = hero.id;
        this.at = at;
        this.x = hero.x;
        this.y = hero.y;
        this.strength = strength;
    }

    void mark(double hitX, double hitY) {
        hits.addAll(List.of(hitX, hitY));
    }

    void shift(int dx, int dy) {
        x += dx;
        y += dy;
        for (int i = 0; i < hits.size(); i++) hits.set(i, hits.get(i) + (i % 2 == 0 ? dx : dy));
    }
}
