package org.hsh.games.aoe.realm;

/** Soldiers who come at once, without a building that trains them. */
final class Levy {
    /** They look for a place in this distance from the town center. */
    private static final int AROUND = 40;

    private Levy() {
    }

    /** They stand beside the town center. The caller examines the room. */
    static void stand(Realm realm, int owner, Kind kind, int count) {
        Site centre = realm.centre(owner);
        int door = realm.doorTo(centre, centre.centreX(), centre.y + centre.structure.size + 1.0);
        Flood land = new Flood(realm.size, door, AROUND, realm::isOpen).atLeast(count);
        for (int i = 0; i < count; i++) {
            int tile = land.tile(i % land.count());
            int column = tile % realm.size;
            int row = tile / realm.size;
            realm.add(owner, kind, column + .5, row + .5);
        }
    }
}
