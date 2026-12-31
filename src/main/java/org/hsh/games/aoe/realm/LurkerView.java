package org.hsh.games.aoe.realm;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the page shows about the lurker of the player. */
public final class LurkerView {
    /** Clockwise from the right side of the screen. */
    private static final String[] SIDES = {"east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east"};
    /** Nearer to the town than this he has no direction. */
    private static final double NEAR = 30;

    private LurkerView() {
    }

    /** Puts the data of the lurker into the state of the page. */
    public static Map<String, Object> add(Map<String, Object> state, Realm realm) {
        state.put("lurker", of(realm, realm.lords.getFirst()));
        return state;
    }

    private static Map<String, Object> of(Realm realm, Lord lord) {
        Lurker man = lord.lurker;
        Unit unit = Lurker.unit(realm, lord.id);
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("unit", unit == null ? 0 : unit.id);
        one.put("isOut", unit != null && man.mode != Lurker.Mode.BACK);
        one.put("rest", unit != null ? 0 : Math.max(0, man.restUntil - realm.ticks()));
        one.put("to", unit == null || man.targetX < 0 ? null : List.of(man.targetX + .5, man.targetY + .5));
        one.put("text", text(realm, man, unit));
        return one;
    }

    private static String text(Realm realm, Lurker man, Unit unit) {
        if (unit == null) return realm.ticks() < man.restUntil ? "Rests" : "At home";
        if (man.isRunning(realm.ticks())) return "Runs from enemies";
        return switch (man.mode) {
            case BACK -> "Comes home";
            case SENT -> "Walks to your place";
            case HOME, EXPLORE -> "Explores " + where(realm.centre(unit.owner), unit);
        };
    }

    /** The side as the player sees it: up on the screen is north. */
    private static String where(Site home, Unit unit) {
        if (home == null) return "the land";
        double dx = unit.x - home.centreX();
        double dy = unit.y - home.centreY();
        if (Math.hypot(dx, dy) < NEAR) return "near the town";
        int side = (int) Math.round(Math.atan2(dx + dy, dx - dy) / (Math.PI / 4));
        return "the " + SIDES[Math.floorMod(side, SIDES.length)];
    }
}
