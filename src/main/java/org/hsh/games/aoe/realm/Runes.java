package org.hsh.games.aoe.realm;

/** The long but certain way to a mythic hero: titans and dungeons leave runes, and enough of them call one. Only the player finds them. */
final class Runes {
    /** For one hero. */
    static final int NEED = 30;
    private static final int DUNGEON = 1;
    private static final int TITAN = 3;

    private Runes() {
    }

    static void titan(Realm realm, Lord lord, Unit titan) {
        lord.titans++;
        find(realm, lord, TITAN, titan.x, titan.y);
    }

    static void dungeon(Realm realm, Lord lord, double x, double y) {
        lord.dens++;
        find(realm, lord, DUNGEON, x, y);
    }

    static void find(Realm realm, Lord lord, int count, double x, double y) {
        if (lord.id != Realm.PLAYER) return;
        lord.runes += count;
        lord.tell(Notice.Tone.GOOD, (count == 1 ? "You find a rune: " : "You find " + count + " runes: ") + Math.min(lord.runes, NEED) + " of " + NEED + ".", x, y);
        if (lord.runes < NEED) return;
        lord.runes -= NEED;
        realm.fortune.callMythic(lord, x, y);
    }
}
