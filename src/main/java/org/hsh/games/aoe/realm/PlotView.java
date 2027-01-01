package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** What the page gets about the story, and the next goal of the player at the top. */
public final class PlotView {
    /** After this goal the story comes to the top, until it is over. */
    static final Goal FIRST_GOALS = Goal.MISSION;

    private PlotView() {
    }

    /** All words of the story. The black tower stays for the whole game, so the lines about it do not change. */
    static Map<String, Object> rules(Realm realm) {
        List<Object> chapters = new ArrayList<>();
        for (Chapter c : Chapter.values()) {
            Map<String, Object> one = new LinkedHashMap<>();
            one.put("title", c.title);
            one.put("acts", c.acts.stream().map(Act::label).toList());
            one.put("finale", c.finale());
            one.put("boss", c.boss.kind);
            one.put("army", c.boss.army);
            one.put("gems", c.boss.gems);
            one.put("bounty", bounty(c.bounty));
            one.put("lines", lines(c, realm.throne != null));
            chapters.add(one);
        }
        return Map.of("chapters", chapters, "gems", Plots.GEMS, "held", Trials.HELD, "speakers", Arrays.stream(Speaker.values()).collect(Collectors.toMap(Speaker::name, s -> s.label)));
    }

    private static Map<String, Object> lines(Chapter chapter, boolean hasTower) {
        Map<String, Object> lines = new LinkedHashMap<>();
        for (Moment m : Moment.values()) lines.put(m.name(), Script.lines(chapter, m, hasTower).stream().map(l -> List.of(l.speaker(), l.text())).toList());
        return lines;
    }

    private static Map<String, Object> bounty(Chapter.Bounty bounty) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("chests", bounty.chests());
        one.put("royals", bounty.royals());
        one.put("gear", bounty.gear());
        one.put("hero", bounty.hero());
        one.put("beast", bounty.beast());
        return one;
    }

    static Map<String, Object> state(Realm realm, Lord lord) {
        Plot plot = lord.plot;
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("chapter", plot.chapter);
        view.put("act", plot.act);
        view.put("step", plot.isOver() ? null : step(realm, lord));
        view.put("talks", plot.talks.stream().map(t -> List.of(t.chapter().ordinal(), t.moment())).toList());
        view.put("heard", plot.heard);
        view.put("spots", plot.spots.stream().map(s -> spot(realm, plot, s)).toList());
        view.put("walk", plot.walk == null ? null : walk(plot.walk));
        view.put("wave", plot.wave);
        view.put("candles", plot.candles);
        return view;
    }

    private static Map<String, Object> spot(Realm realm, Plot plot, Spot s) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("prop", s.prop);
        one.put("place", List.of(RealmView.round(s.x), RealmView.round(s.y)));
        one.put("from", List.of(RealmView.round(s.fromX), RealmView.round(s.fromY)));
        one.put("age", realm.ticks() - s.since);
        one.put("isDone", s.isDone);
        one.put("isNext", s == plot.target() && (plot.isOver() || plot.isFinale() || plot.mission().aim().isStory()));
        one.put("work", s.prop == Prop.BEACON ? RealmView.round((double) s.work / Trials.BEACON_SECONDS) : s.prop == Prop.TOLL_HOUSE ? realm.ticks() - s.work : 0);
        return one;
    }

    private static Map<String, Object> walk(Walk walk) {
        return Map.of("place", List.of(RealmView.round(walk.x), RealmView.round(walk.y)), "health", RealmView.round((double) walk.health / Walk.HEALTH), "isHurt", walk.isHurt, "isWalking", walk.isLed);
    }

    /** The present mission or the boss. The place is null if the player needs none. */
    private static Map<String, Object> step(Realm realm, Lord lord) {
        Plot plot = lord.plot;
        Act act = plot.isFinale() ? null : plot.mission();
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("label", act == null ? plot.now().finale() : act.label());
        one.put("done", act == null ? 0 : Math.min(act.amount(), act.done(realm, lord)));
        one.put("amount", act == null ? 1 : act.amount());
        one.put("unit", act == null ? "" : act.aim() == Aim.HOLD ? "seconds" : act.aim() == Aim.ESCORT ? "percent" : "");
        one.put("place", place(plot, act));
        return one;
    }

    private static List<Double> place(Plot plot, Act act) {
        if (act != null && !act.aim().isStory() || !plot.isSet) return null;
        if (plot.walk != null) return List.of(RealmView.round(plot.walk.x), RealmView.round(plot.walk.y));
        Spot spot = plot.target();
        return spot == null ? null : List.of(RealmView.round(spot.x), RealmView.round(spot.y));
    }

    /** The place at the top: first the goals of a new town, then the story, and after it the goals again. */
    static Map<String, Object> goal(Realm realm, Lord lord) {
        if (lord.isFallen) return null;
        if (lord.goal > FIRST_GOALS.ordinal() && !lord.plot.isOver()) return step(realm, lord);
        if (lord.goal >= Goal.values().length || Goal.values()[lord.goal].amount(realm) == 0) return null;
        Goal goal = Goal.values()[lord.goal];
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("label", goal.label);
        view.put("done", Math.min(goal.amount(realm), goal.done(realm, lord)));
        view.put("amount", goal.amount(realm));
        return view;
    }
}
