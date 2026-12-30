package org.hsh.games.aoe.realm;

/** What only the owner of the game can do. The game starts it with an option, and never from the page. */
public final class Admin {
    /** More than the price of each thing in the game. */
    static final int GEMS = 9_999;

    private Admin() {
    }

    /** Fills the gems of the player again. */
    public static void refill(Realm realm) {
        Lord lord = realm.lords.get(Realm.PLAYER);
        lord.gems = Math.max(lord.gems, GEMS);
    }
}
