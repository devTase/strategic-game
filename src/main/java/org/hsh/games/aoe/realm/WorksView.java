package org.hsh.games.aoe.realm;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the page gets about the buildings of {@link Works}. */
final class WorksView {
    private WorksView() {
    }

    /** How many of them a town can have, and the distances that the page draws. */
    static Map<String, Object> rules() {
        Map<String, Object> rules = new LinkedHashMap<>();
        for (Structure s : Structure.values()) if (s.isForPlayer()) rules.put(s.name(), Map.of("most", s.most(), "range", range(s)));
        return rules;
    }

    private static double range(Structure structure) {
        return switch (structure) {
            case WELL -> Works.WELL_RANGE;
            case INFIRMARY -> Infirmary.RANGE;
            case TRAINING_YARD -> Works.YARD_RANGE;
            case BEACON -> Beacon.RANGE;
            default -> 0;
        };
    }

    static Map<String, Object> state(Realm realm, Lord lord) {
        Map<String, Object> facts = new LinkedHashMap<>();
        for (Site site : realm.census.sites(lord.id)) if (site.structure.isForPlayer() && site.isReady) facts.put(String.valueOf(site.id), fact(realm, lord, site));
        Site tavern = Works.all(realm, lord, Structure.TAVERN).findFirst().orElse(null);
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("facts", facts);
        view.put("tavern", tavern == null ? null : Map.of("waiting", Tavern.waiting(realm, lord, tavern), "tables", Tavern.TABLES, "next", Tavern.next(realm, lord, tavern),
                "offers", Tavern.offers(lord.age).stream().map(k -> List.of(k, RealmView.price(Tavern.price(k)))).toList()));
        return view;
    }

    /** What a building does now, in numbers. */
    private static String fact(Realm realm, Lord lord, Site site) {
        double factor = 1 + Upgrades.bonus(site);
        return switch (site.structure) {
            case WELL -> "%s health each second for %s".formatted(one(Works.MEND * factor), count(near(realm, lord, site), "building"));
            case GRANARY -> "Farms give " + Works.harvest(factor - 1) + "% in the winter";
            case TAVERN -> count(Tavern.waiting(realm, lord, site), "mercenary", "mercenaries") + " at the tables";
            case LIGHTHOUSE -> "Ships are " + one(100 * (Works.SAIL + factor - 1)) + "% faster";
            case INFIRMARY -> Math.round(100 * Infirmary.part(site)) + "% come back. Beds taken: " + lord.estate.patients.size() + " of " + Infirmary.BEDS;
            case TRAINING_YARD -> count(Works.pupils(realm, lord, site).size(), "hero", "heroes") + " learn, " + Math.round(Works.LESSON * factor) * 6 + " points each minute";
            case BEACON -> "Sees enemies up to " + Math.round(Beacon.range(site)) + " tiles away";
            case MENAGERIE -> "Eggs hatch " + Math.round(Works.WARMTH * factor) * 10 + "% sooner. Animals at home: " + lord.pets.stream().filter(p -> p.unit == 0).count();
            case UNIVERSITY -> "Research goes " + Math.round(100 * (factor - 1 + lord.gain(Research.LIBRARIES))) + "% faster";
            default -> Math.round(Works.interest(lord, factor)) + " gold each minute";
        };
    }

    private static int near(Realm realm, Lord lord, Site well) {
        return (int) realm.census.sites(lord.id).stream().filter(s -> s != well && !s.structure.isPiece() && Works.gap(well, s.centreX(), s.centreY()) <= Works.WELL_RANGE).count();
    }

    /** At most one digit after the point. */
    private static String one(double value) {
        double round = Math.round(value * 10) / 10.0;
        return round == Math.rint(round) ? String.valueOf((long) round) : String.valueOf(round);
    }

    private static String count(int number, String word) {
        return count(number, word, word + "s");
    }

    private static String count(int number, String one, String many) {
        return number + " " + (number == 1 ? one : many);
    }
}
