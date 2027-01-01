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
        if (realm.centre(Realm.PLAYER) == null || !kinds().contains(kind)) return Reply.no("They cannot come.");
        Levy.stand(realm, Realm.PLAYER, kind, LEVY);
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
