package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/** The enormous boss that a clan fights now: its health, what each town did to it, and the attacks that are left. */
final class Chase implements Serializable {
    private static final long serialVersionUID = 1;

    final int number;
    final Behemoth boss;
    /** The health at the start, and now. */
    int most;
    int health;
    /** Real days before it goes away. */
    int days;
    /** The prize for all of the damage. */
    final int gold;
    final int gems;
    /** The damage of each town, also of one that is not in the clan any more. */
    final Map<Integer, Integer> done = new LinkedHashMap<>();

    Chase(int number, Behemoth boss, int health, int days, int gold, int gems) {
        this.number = number;
        this.boss = boss;
        this.most = health;
        this.health = health;
        this.days = days;
        this.gold = gold;
        this.gems = gems;
    }

    int done(int town) {
        return done.getOrDefault(town, 0);
    }

    /** The part of the health that a town took, from 0 to 1. */
    double part(int town) {
        return (double) done(town) / most;
    }

    /** Nobody does more damage than the boss has health. */
    int hurt(int town, int damage) {
        int real = Math.min(damage, health);
        health -= real;
        done.merge(town, real, Integer::sum);
        return real;
    }
}
