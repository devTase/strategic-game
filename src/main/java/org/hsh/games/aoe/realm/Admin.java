package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;

/** What only the owner of the game can do. The game starts it with an option, and never from the page. */
public final class Admin {
    /** More than the price of each thing in the game. */
    static final int GEMS = 9_999;
    static final int STOCK = 99_999;
    static final int PLACES = 99_999;
    /** Soldiers who come at once. */
    static final int LEVY = 100;
    /** The soldiers look for a place in this distance from the town center. */
    private static final int AROUND = 40;

    private Admin() {
    }

    /** Fills the gems and the stock of the player again. The town has room for everybody. */
    public static void refill(Realm realm) {
        Lord lord = realm.lords.get(Realm.PLAYER);
        lord.gems = Math.max(lord.gems, GEMS);
        lord.places = PLACES;
        for (int i = 0; i < lord.stock.length; i++) lord.stock[i] = Math.max(lord.stock[i], STOCK);
    }

    /** The kinds of soldiers that can come at once. */
    public static List<Kind> kinds() {
        return Arrays.stream(Kind.values()).filter(k -> k.home != null && k.canJoin()).toList();
    }

    /** A hundred soldiers of one kind stand beside the town center. They need no room. */
    public static Reply levy(Realm realm, Kind kind) {
        Site centre = realm.centre(Realm.PLAYER);
        if (centre == null || !kinds().contains(kind)) return Reply.no("They cannot come.");
        int door = realm.doorTo(centre, centre.centreX(), centre.y + centre.structure.size + 1.0);
        Flood land = new Flood(realm.size, door, AROUND, realm::isOpen).atLeast(LEVY);
        for (int i = 0; i < LEVY; i++) {
            int tile = land.tile(i % land.count());
            int column = tile % realm.size;
            int row = tile / realm.size;
            realm.add(Realm.PLAYER, kind, column + .5, row + .5);
        }
        return Reply.OK;
    }

    /** The town gets all buildings, walls and towers, with the best level. */
    public static Reply complete(Realm realm) {
        Site centre = realm.centre(Realm.PLAYER);
        if (centre == null) return Reply.no("You have no town center.");
        new Fortress(realm, realm.lords.get(Realm.PLAYER), centre).complete();
        return Reply.OK;
    }
}
