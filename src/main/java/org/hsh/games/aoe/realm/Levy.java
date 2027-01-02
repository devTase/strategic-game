package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.List;

/** Soldiers who come at once, without a building that trains them. */
final class Levy {
    /** They look for a place in this distance from the building. */
    private static final int AROUND = 40;

    private Levy() {
    }

    /** They stand beside the town center. The caller examines the room. */
    static void stand(Realm realm, int owner, Kind kind, int count) {
        stand(realm, realm.centre(owner), kind, count);
    }

    /** They stand beside a building of their town. */
    static List<Unit> stand(Realm realm, Site home, Kind kind, int count) {
        int door = realm.doorTo(home, home.centreX(), home.y + home.structure.size + 1.0);
        Flood land = new Flood(realm.size, door, AROUND, realm::isOpen).atLeast(count);
        List<Unit> group = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int tile = land.tile(i % land.count());
            int column = tile % realm.size;
            int row = tile / realm.size;
            group.add(realm.add(home.owner, kind, column + .5, row + .5));
        }
        return group;
    }
}
