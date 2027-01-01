package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/** Finds things and places for an agent that does not see the map. It uses only what the player knows, and it changes nothing. */
public final class Surveyor {
    private static final int MOST_NEAR = 5;
    private static final int MOST_DANGERS = 10;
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
    public static List<Map<String, Object>> near(Realm realm, String name, double[] place) {
        boolean isGrowth = Arrays.stream(Growth.values()).anyMatch(g -> g.name().equals(name));
        return isGrowth ? nodes(realm, Growth.valueOf(name), place) : strangers(realm, Kind.valueOf(name), place);
    }

    private static List<Map<String, Object>> nodes(Realm realm, Growth growth, double[] place) {
        Lord lord = realm.lords.get(Realm.PLAYER);
        return realm.nodes.values().stream().filter(n -> n.growth == growth && lord.known.has(n.x, n.y))
                .sorted(Comparator.comparingDouble(n -> distance(n.x, n.y, place))).limit(MOST_NEAR).map(Surveyor::node).toList();
    }

    private static Map<String, Object> node(Node node) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", node.id);
        one.put("x", node.x);
        one.put("y", node.y);
        one.put("amount", node.amount);
        return one;
    }

    private static List<Map<String, Object>> strangers(Realm realm, Kind kind, double[] place) {
        return nearest(seen(realm).filter(u -> u.kind == kind && u.owner != Realm.PLAYER), place, MOST_NEAR);
    }

    /** The enemies that the player sees and that can hurt somebody, the nearest to the town first. */
    static List<Map<String, Object>> dangers(Realm realm) {
        return nearest(seen(realm).filter(u -> u.kind.attack > 0 && realm.isEnemy(Realm.PLAYER, u.owner)), home(realm), MOST_DANGERS);
    }

    private static Stream<Unit> seen(Realm realm) {
        return realm.units.values().stream().filter(u -> realm.isVisible(Realm.PLAYER, u.x, u.y));
    }

    private static List<Map<String, Object>> nearest(Stream<Unit> units, double[] place, int most) {
        return units.sorted(Comparator.comparingDouble(u -> distance(u.x, u.y, place))).limit(most).map(Surveyor::stranger).toList();
    }

    private static double distance(double x, double y, double[] place) {
        return Math.hypot(x - place[0], y - place[1]);
    }

    private static Map<String, Object> stranger(Unit unit) {
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("id", unit.id);
        one.put("kind", unit.kind);
        one.put("owner", unit.owner);
        one.put("x", RealmView.round(unit.x));
        one.put("y", RealmView.round(unit.y));
        one.put("hp", unit.hp);
        return one;
    }

    /** The nearest tile for the top left corner of a building, or null. */
    public static int[] place(Realm realm, Structure structure, int x, int y) {
        if (!realm.isInside(x, y)) return null;
        for (int radius = 0; radius <= AROUND; radius++) {
            int[] tile = placeAtEdge(realm, structure, x, y, radius);
            if (tile != null) return tile;
        }
        return null;
    }

    /** Looks only at the edge of the square around the tile, because the smaller squares had no place. */
    private static int[] placeAtEdge(Realm realm, Structure structure, int x, int y, int radius) {
        for (int ty = y - radius; ty <= y + radius; ty++) {
            boolean isFullRow = Math.abs(ty - y) == radius;
            int step = isFullRow ? 1 : 2 * radius;
            for (int tx = x - radius; tx <= x + radius; tx += step) {
                if (obstacle(realm, structure, tx, ty) == null) return new int[]{tx, ty};
            }
        }
        return null;
    }

    /** Why {@link #place} found nothing: a rule of the building, or only the land. */
    public static String refusal(Realm realm, Structure structure, int x, int y) {
        if (!realm.isInside(x, y)) return "That is outside the map.";
        String obstacle = obstacle(realm, structure, x, y);
        boolean isOnlyLand = Objects.equals(obstacle, realm.obstacle(realm.lords.get(Realm.PLAYER), structure, x, y));
        return isOnlyLand ? "There is no place for this building in a distance of " + AROUND + " tiles." : obstacle;
    }

    private static String obstacle(Realm realm, Structure structure, int x, int y) {
        return Works.obstacle(realm, realm.lords.get(Realm.PLAYER), structure, x, y);
    }
}
