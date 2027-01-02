package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** One building on the map, also while villagers still build it. ({@code x}, {@code y}) is its first tile. */
public final class Site implements Serializable {
    private static final long serialVersionUID = 1;

    /** A unit, an age or a craft that waits in the building. Two of the three are null. A unit can belong to a squad, and {@code count} is 0 for one soldier, also in old saves. */
    public record Item(Kind kind, Age age, Craft craft, int level, int squad, int count) implements Serializable {
        static Item of(Kind kind) {
            return of(kind, 0);
        }

        static Item of(Kind kind, int squad) {
            return new Item(kind, null, null, 0, squad, 0);
        }

        /** Many soldiers who train together. */
        static Item group(Kind kind, int count) {
            return new Item(kind, null, null, 0, 0, count);
        }

        static Item of(Age age) {
            return new Item(null, age, null, 0, 0, 0);
        }

        static Item of(Craft craft, int level) {
            return new Item(null, null, craft, level, 0, 0);
        }

        int size() {
            return Math.max(1, count);
        }

        Price price() {
            return kind != null ? kind.price.times(size()) : age != null ? age.price : craft.price(level);
        }

        /** A large group needs more time, but each soldier of it less. */
        public int ticks() {
            return kind != null ? (int) (kind.ticks * Math.sqrt(size())) : age != null ? age.ticks : craft.ticks(level);
        }

        public String name() {
            return kind != null ? kind.name() : age != null ? age.name() : craft.name();
        }
    }

    public final int id;
    public final int owner;
    public final Structure structure;
    int x;
    int y;
    double hp;
    /** Its health without damage. */
    double most;
    /** What the town paid for it. Null in old saves. */
    Price paid;
    double work;
    boolean isReady;
    final List<Item> queue = new ArrayList<>();
    int progress;
    boolean isWaitingForRoom;
    /** Where new units go. Negative if the player did not choose a place. */
    double rallyX = -1;
    double rallyY = -1;
    int rallyNode;
    int wait;
    /** 0 for a building without levels. */
    int level;
    /** The tick when the next level is ready, or 0 if nobody works on it. */
    int levelAt;
    /** More health from a colony, as a part of one. */
    double bronze;
    /** Soldiers who stand on it. They are not on the map. */
    List<Unit> guards = new ArrayList<>();

    Site(int id, int owner, Structure structure, int x, int y) {
        this.id = id;
        this.owner = owner;
        this.structure = structure;
        this.x = x;
        this.y = y;
        this.most = structure.hp;
        this.hp = Math.max(1, most / 10);
    }

    void finish() {
        isReady = true;
        work = structure.work;
        hp = most;
    }

    /** Gives it the material of this age and the health of its level. The part of its health that is left stays the same. */
    void improve(Age age) {
        double now = structure.hp(age) * Upgrades.health(level) * (1 + bronze);
        if (now == most) return;
        hp = isDamaged() ? hp * now / most : now;
        most = now;
    }

    /** Nobody is in it any more. */
    void empty() {
        guards.clear();
        queue.clear();
    }

    Price paid() {
        return paid == null ? structure.price : paid;
    }

    /** A person can walk over it. A wall that is not complete stops nobody. */
    boolean isFlat() {
        return structure == Structure.FARM || structure == Structure.SPIKES || structure.isBarrier() && !isReady;
    }

    public int hp() {
        return (int) Math.ceil(hp);
    }

    public boolean isReady() {
        return isReady;
    }

    public List<Item> queue() {
        return List.copyOf(queue);
    }

    /** The guards who shoot with the arrows of the building. The soldiers on a wall or a castle have their own ({@link Garrison}). */
    List<Unit> crew() {
        return structure.guards() > 0 ? guards : List.of();
    }

    /** False for a tower without guards, too. */
    boolean canShoot() {
        return structure.arrows() > 0 && (structure.guards() == 0 || !guards.isEmpty());
    }

    boolean isDamaged() {
        return hp < most;
    }

    double centreX() {
        return x + structure.size / 2.0;
    }

    double centreY() {
        return y + structure.size / 2.0;
    }

    boolean covers(int tileX, int tileY) {
        return tileX >= x && tileY >= y && tileX < x + structure.size && tileY < y + structure.size;
    }
}
