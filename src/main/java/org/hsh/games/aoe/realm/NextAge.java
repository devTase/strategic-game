package org.hsh.games.aoe.realm;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** The step of a town into its next age: what it needs, and how far it is. */
final class NextAge {
    private final Realm realm;
    private final Lord lord;

    NextAge(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
    }

    private List<Site> own() {
        return realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady).toList();
    }

    /** The town center that prepares the next age now, or null. */
    private Site busy() {
        return own().stream().filter(s -> s.queue.stream().anyMatch(i -> i.age() != null)).findFirst().orElse(null);
    }

    /** Null if the step can start. The price is not a part of this. */
    String obstacle() {
        if (lord.age.isLast()) return "This is the last age.";
        if (busy() != null) return "Your town prepares for the next age already.";
        List<Structure> landmarks = lord.age.landmarks();
        long ready = landmarks.stream().filter(l -> own().stream().anyMatch(s -> s.structure == l)).count();
        if (ready < lord.age.landmarksNeeded()) {
            String names = landmarks.stream().map(s -> s.label.toLowerCase()).collect(Collectors.joining(", "));
            return landmarks.size() > lord.age.landmarksNeeded() ? "You need two of these: " + names + "." : "Build this first: " + names + ".";
        }
        int level = Upgrades.last(lord.age);
        return realm.upgrades.town(lord) < level ? "Your town center needs level " + level + " first." : null;
    }

    // --- For the page

    /** The step for the list of all buildings, or null while the town center has more levels in this age. */
    Map<String, Object> view() {
        if (lord.age.isLast()) return null;
        Site busy = busy();
        if (busy != null) return Map.of("site", busy.id, "part", part(busy));
        Site centre = own().stream().filter(s -> s.structure == Structure.TOWN_CENTER && s.level >= Upgrades.last(lord.age)).findFirst().orElse(null);
        return centre == null ? null : Map.of("site", centre.id, "hold", hold());
    }

    /** As in {@link LevelView}: 1 for a rule, 0 for the price, and an empty list if the step can start. */
    private List<Object> hold() {
        String obstacle = obstacle();
        if (obstacle != null) return List.of(1, obstacle);
        Price price = lord.age.next().price;
        return lord.canPay(price) ? List.of() : List.of(0, lord.missing(price));
    }

    /** The work on the step as a part of one. It waits behind what the town center trains first. */
    private static double part(Site site) {
        Site.Item first = site.queue.getFirst();
        return first.age() == null ? 0 : Math.round(100.0 * site.progress / first.ticks()) / 100.0;
    }
}
