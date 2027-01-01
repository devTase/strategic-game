package org.hsh.games.aoe.realm;

import java.io.Serial;
import java.io.Serializable;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * What the lurker finds: chests, bosses, towns and the sea that the town did not know, and small things that he brings
 * home. The dungeons tell about themselves (see {@link Lookout}).
 */
final class Finds implements Serializable {
    @Serial
    private static final long serialVersionUID = 1;

    /** So often there is a chance to find something. */
    static final int SECONDS = 60;
    /** How much of each resource he can bring, before the age of the town. */
    private static final int[] AMOUNTS = {30, 30, 20, 20};
    /** He notes what is in this distance, a little farther than he sees. */
    private static final double AHEAD = 6;

    /** Things near him that the town does not know yet. */
    private final Set<Integer> ahead = new LinkedHashSet<>();
    /** A tile of the sea near him that the town does not know yet, or 0. */
    private int sea;
    private boolean knowsSea;

    void forget() {
        sea = 0;
    }

    /** Puts a small thing into the bag, in one of two tries. */
    void pick(Realm realm, Lord lord, int[] bag) {
        if (lord.luck(realm.ticks()).nextBoolean()) return;
        Stuff stuff = Stuff.values()[lord.luck(realm.ticks()).nextInt(Stuff.values().length)];
        Price found = Merchant.scaled(lord, Price.only(stuff, AMOUNTS[stuff.ordinal()]));
        bag[stuff.ordinal()] += found.of(stuff);
    }

    /** A thing is news if he was near it before the town knew its place. */
    void look(Realm realm, Lord lord, Unit man) {
        for (Node chest : realm.census.nodes(Growth.CHEST)) {
            if (isNew(lord, man, chest.id, chest.x, chest.y)) lord.tell(Notice.Tone.NEWS, "The lurker finds a chest.", chest.x + .5, chest.y + .5);
        }
        for (Unit unit : realm.census.units(Realm.WILD)) {
            Boss boss = Boss.of(unit.kind);
            if (boss != null && !unit.kind.isStory() && isNew(lord, man, unit.id, unit.tileX(), unit.tileY())) lord.tell(Notice.Tone.NEWS, "The lurker sees " + boss.kind.label + ".", unit.x, unit.y);
        }
        for (Lord other : realm.lords) {
            Site town = other == lord || other.isFallen ? null : realm.centre(other.id);
            if (town != null && isNew(lord, man, town.id, town.x, town.y)) lord.tell(Notice.Tone.NEWS, "The lurker finds the town of " + other.name() + ".", town.centreX(), town.centreY());
        }
        if (!knowsSea) lookForSea(realm, lord, man);
    }

    private boolean isNew(Lord lord, Unit man, int id, int x, int y) {
        if (Math.hypot(x - man.x, y - man.y) > man.kind.sight + AHEAD) return false;
        if (!lord.known.has(x, y)) {
            ahead.add(id);
            return false;
        }
        return ahead.remove(id);
    }

    private void lookForSea(Realm realm, Lord lord, Unit man) {
        if (sea > 0 && lord.known.has(sea)) {
            knowsSea = true;
            int row = sea / realm.size;
            lord.tell(Notice.Tone.NEWS, "The lurker finds the sea.", sea % realm.size + .5, row + .5);
            return;
        }
        for (int i = 0; i < 16; i++) {
            int x = (int) (man.x + Math.cos(i * Math.PI / 8) * (man.kind.sight + 3));
            int y = (int) (man.y + Math.sin(i * Math.PI / 8) * (man.kind.sight + 3));
            if (realm.isInside(x, y) && realm.terrain(x, y) == Terrain.SEA && !lord.known.has(x, y)) sea = y * realm.size + x;
        }
    }
}
