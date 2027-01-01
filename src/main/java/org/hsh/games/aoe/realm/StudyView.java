package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/** What the page gets about the university: the tree one time, and then only the steps and the work that goes on. */
final class StudyView {
    private StudyView() {
    }

    static Map<String, Object> rules() {
        List<Object> branches = Arrays.stream(Branch.values()).map(b -> (Object) Map.of("id", b, "label", b.label)).toList();
        Map<String, Object> researches = new LinkedHashMap<>();
        for (Research research : Research.values()) researches.put(research.name(), rule(research));
        return Map.of("branches", branches, "researches", researches);
    }

    private static Map<String, Object> rule(Research research) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("branch", research.branch);
        one.put("label", research.label);
        one.put("text", research.text);
        one.put("part", research.part);
        one.put("steps", research.steps);
        one.put("age", research.age.ordinal());
        one.put("needs", research.needs.stream().map(n -> List.of(n, research.needed(n))).toList());
        one.put("prices", IntStream.rangeClosed(1, research.steps).mapToObj(i -> RealmView.price(research.price(i))).toList());
        one.put("ticks", IntStream.rangeClosed(1, research.steps).mapToObj(research::ticks).toList());
        return one;
    }

    /** The steps are in the order of the rules. */
    static Map<String, Object> state(Realm realm, Lord lord) {
        Academy academy = new Academy(realm, lord);
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("steps", Arrays.stream(lord.studies).boxed().toList());
        view.put("isOpen", academy.isOpen());
        view.put("speed", academy.speed());
        view.put("isAuto", lord.isAutoStudy && Passes.isActive(lord));
        view.put("now", lord.study == null ? null : List.of(lord.study.research, academy.left(), 1 - lord.study.left / lord.study.ticks));
        return view;
    }
}
