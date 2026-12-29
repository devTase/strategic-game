package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** One building on the map, also while villagers still build it. ({@code x}, {@code y}) is its first tile. */
public final class Site implements Serializable {
    private static final long serialVersionUID = 1;

    /** A unit, an age or a craft that waits in the building. Two of the three are null. A unit can belong to a squad. */
    public record Item(Kind kind, Age age, Craft craft, int level, int squad) implements Serializable {
        static Item of(Kind kind) {
            return of(kind, 0);
        }

        static Item of(Kind kind, int squad) {
            return new Item(kind, null, null, 0, squad);
        }

        static Item of(Age age) {
            return new Item(null, age, null, 0, 0);
        }

        static Item of(Craft craft, int level) {
            return new Item(null, null, craft, level, 0);
        }

        Price price() {
            return kind != null ? kind.price : age != null ? age.price : craft.price(level);
        }

        public int ticks() {
            return kind != null ? kind.ticks : age != null ? age.ticks : craft.ticks(level);
        }

        public String name() {
            return kind != null ? kind.name() : age != null ? age.name() : craft.name();
        }
    }

    public final int id;
    public final int owner;
    public final Structure structure;
    public final int x;
    public final int y;
    double hp;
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
    /** Soldiers who stand on it. They are not on the map. */
    List<Unit> guards = new ArrayList<>();

    Site(int id, int owner, Structure structure, int x, int y) {
        this.id = id;
        this.owner = owner;
        this.structure = structure;
        this.x = x;
        this.y = y;
        this.hp = Math.max(1, structure.hp / 10.0);
    }

    void finish() {
        isReady = true;
        work = structure.work;
        hp = structure.hp;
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

    /** False for a tower without guards, too. */
    boolean canShoot() {
        return structure.arrows() > 0 && (structure.guards() == 0 || !guards.isEmpty());
    }

    boolean isDamaged() {
        return hp < structure.hp;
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
