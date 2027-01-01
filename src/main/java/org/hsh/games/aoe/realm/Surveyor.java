package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Finds things and places for an agent that does not see the map. It uses only what the player knows, and it changes nothing. */
public final class Surveyor {
    private static final int MOST = 5;
    /** A building has its place in this distance from the wanted tile. */
    private static final int AROUND = 25;

    private Surveyor() {
    }

    /** The middle of the town center, or of the map without one. */
    public static double[] home(Realm realm) {
        Site centre = realm.centre(Realm.PLAYER);
        return centre == null ? new double[]{realm.size / 2.0, realm.size / 2.0} : new double[]{centre.centreX(), centre.centreY()};
    }

    /**
     * The nearest things of this kind that the player knows, or units of others that the player sees.
     *
     * @param name of a {@link Growth} or a {@link Kind}
     */
    public static List<Map<String, Object>> near(Realm realm, String name, double x, double y) {
        if (Arrays.stream(Growth.values()).anyMatch(g -> g.name().equals(name))) return nodes(realm, Growth.valueOf(name), x, y);
        Kind kind = Kind.valueOf(name);
        return nearest(realm.units.values().stream().filter(u -> u.kind == kind && u.owner != Realm.PLAYER && realm.isVisible(Realm.PLAYER, u.x, u.y)),
                Comparator.comparingDouble(u -> Math.hypot(u.x - x, u.y - y))).map(BriefView::stranger).toList();
    }

    private static List<Map<String, Object>> nodes(Realm realm, Growth growth, double x, double y) {
        Lord lord = realm.lords.get(Realm.PLAYER);
        return nearest(realm.nodes.values().stream().filter(n -> n.growth == growth && lord.known.has(n.x, n.y)),
                Comparator.comparingDouble(n -> Math.hypot(n.x - x, n.y - y))).map(Surveyor::node).toList();
    }

    private static <T> Stream<T> nearest(Stream<T> all, Comparator<T> distance) {
        return all.sorted(distance).limit(MOST);
    }

    private static Map<String, Object> node(Node node) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", node.id);
        one.put("x", node.x);
        one.put("y", node.y);
        one.put("amount", node.amount);
        return one;
    }

    /** The nearest tile for the top left corner of a building, or null. */
    public static int[] place(Realm realm, Structure structure, int x, int y) {
        for (int radius = 0; radius <= AROUND; radius++) {
            for (int ty = y - radius; ty <= y + radius; ty++) {
                // Only the edge of the square is new.
                int step = Math.abs(ty - y) == radius ? 1 : Math.max(1, 2 * radius);
                for (int tx = x - radius; tx <= x + radius; tx += step) if (obstacle(realm, structure, tx, ty) == null) return new int[]{tx, ty};
            }
        }
        return null;
    }

    /** Why {@link #place} found nothing: a rule of the building, or only the land. */
    public static String refusal(Realm realm, Structure structure, int x, int y) {
        String obstacle = obstacle(realm, structure, x, y);
        boolean isLand = obstacle == null || obstacle.equals(realm.obstacle(realm.lords.get(Realm.PLAYER), structure, x, y));
        return isLand ? "There is no place for this building in a distance of " + AROUND + " tiles." : obstacle;
    }

    private static String obstacle(Realm realm, Structure structure, int x, int y) {
        return Works.obstacle(realm, realm.lords.get(Realm.PLAYER), structure, x, y);
    }
}
