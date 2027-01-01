package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** A town without rivals and without wild animals, so only the story changes something. */
abstract class StoryScene {
    static final int P = Realm.PLAYER;
    static final int SECOND = Realm.TICKS_PER_SECOND;

    final Realm realm = new Realm(7, Realm.SIZE, 0, Level.NORMAL);
    final Lord lord = realm.lords.getFirst();
    final Plot plot = lord.plot;
    final Site home = realm.centre(P);

    void run(int ticks) {
        for (int i = 0; i < ticks; i++) {
            realm.units.values().removeIf(u -> u.owner == Realm.WILD && !u.kind.isStory());
            realm.advance();
        }
    }

    /** This mission of a chapter is open. */
    void open(Chapter chapter, int act) {
        plot.chapter = chapter.ordinal();
        plot.act = act;
        plot.hasBegun = true;
        run(SECOND);
        assertTrue(plot.isSet, "no place");
    }

    /** Soldiers that nobody can defeat. */
    List<Unit> guard(double x, double y, int count) {
        List<Unit> group = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Unit unit = realm.add(P, Kind.SWORDSMAN, x, y);
            unit.most = unit.hp = 1_000_000;
            group.add(unit);
        }
        return group;
    }

    void go(List<Unit> group, double x, double y) {
        for (Unit unit : group) {
            unit.rest();
            unit.x = x;
            unit.y = y;
        }
        realm.census.jump();
    }

    Foes foes() {
        return realm.plots.foes;
    }

    /** One enemy of the story, far from everybody. */
    Unit foe(Kind kind) {
        return foes().put(kind, home.centreX() + 20, home.centreY());
    }

    boolean hasNews(String text) {
        return lord.notices.stream().anyMatch(n -> n.text().equals(text));
    }
}
