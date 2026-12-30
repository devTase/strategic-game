package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** One visit of a group in a dungeon. Its people are not on the map. */
final class Delve implements Serializable {
    private static final long serialVersionUID = 1;

    /** For the page. {@code from} and {@code to} are units, or monsters below 0. A heal has an {@code amount} below 0. */
    record Hit(int tick, int from, int to, int amount) implements Serializable {
    }

    final int number;
    final Den den;
    final int level;
    final List<Unit> people;
    /** The place of the entrance. */
    int x;
    int y;
    /** The room where the group is. 0 at the entrance. */
    int room;
    /** Null at the entrance. */
    Chamber chamber;
    /** What this room was before the group opened the door, for the page. */
    boolean isSecret;
    /** The group walks into the room until this tick. */
    int readyAt;
    final List<Foe> foes = new ArrayList<>();
    /** The doors to the next room. Empty during a fight and after the boss. */
    final List<Chamber> doors = new ArrayList<>();
    final List<Hit> hits = new ArrayList<>();
    double gold;
    double stuff;
    int gems;
    /** Normal chests that the group carries. */
    int chests;
    boolean isWon;
    int fallen;
    /** The war cries that are left, and the tick when the last one ends. */
    int cries;
    int cryUntil;
    private int lastFoe;
    /** Ticks that the dungeon is in front of the map, because the player lets time go faster here. */
    int ahead;

    Delve(int number, Den den, int level, List<Unit> people, int x, int y) {
        this.number = number;
        this.den = den;
        this.level = level;
        this.people = people;
        this.x = x;
        this.y = y;
    }

    /** All ticks of a visit are in the time of the dungeon. */
    int time(Realm realm) {
        return realm.ticks() + ahead;
    }

    int nextFoe() {
        return --lastFoe;
    }

    boolean isFight() {
        return !foes.isEmpty();
    }

    boolean has(Talent talent) {
        return people.stream().anyMatch(u -> u.hero != null && u.hero.champion.talent == talent);
    }

    boolean isLed() {
        return people.stream().anyMatch(u -> u.hero != null);
    }

    void shift(int dx, int dy, int before, int now) {
        x += dx;
        y += dy;
        for (Unit unit : people) unit.shift(dx, dy, before, now);
    }
}
