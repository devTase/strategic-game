package org.hsh.games.aoe.realm;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** The tiles that a town knows, or sees now. It keeps only the parts of the map where the town was, because a world is large. */
final class Sight implements Serializable {
    @Serial
    private static final long serialVersionUID = 1;
    /** Tiles on each side of a block. A block has one bit for each tile. */
    private static final int BLOCK = 32;

    private final int size;
    private final int side;
    /** Null for a block without a tile. */
    private final long[][] blocks;
    /** The revision of the realm in which each block changed the last time, so the page gets only the new ones. */
    private final long[] stamps;

    Sight(int size) {
        this.size = size;
        side = (size + BLOCK - 1) / BLOCK;
        blocks = new long[side * side][];
        stamps = new long[side * side];
    }

    /** From a save of an older version. */
    static Sight of(boolean[] tiles) {
        Sight sight = new Sight((int) Math.sqrt(tiles.length));
        for (int tile = 0; tile < tiles.length; tile++) if (tiles[tile]) sight.add(tile % sight.size, tile / sight.size);
        return sight;
    }

    boolean has(int x, int y) {
        long[] block = blocks[y / BLOCK * side + x / BLOCK];
        return block != null && (block[bit(x, y) >> 6] >>> bit(x, y) & 1) != 0;
    }

    boolean has(int tile) {
        return has(tile % size, tile / size);
    }

    /** True if one tile of this building is here. */
    boolean touches(Site site) {
        for (int y = site.y; y < site.y + site.structure.size; y++) {
            for (int x = site.x; x < site.x + site.structure.size; x++) if (has(x, y)) return true;
        }
        return false;
    }

    /** False if the tile was there before. */
    boolean add(int x, int y) {
        int number = y / BLOCK * side + x / BLOCK;
        if (blocks[number] == null) blocks[number] = new long[BLOCK * BLOCK / Long.SIZE];
        int word = bit(x, y) >> 6;
        long before = blocks[number][word];
        blocks[number][word] |= 1L << bit(x, y);
        return blocks[number][word] != before;
    }

    void stamp(int x, int y, long revision) {
        stamps[y / BLOCK * side + x / BLOCK] = revision;
    }

    /** The number of each block that is new since a revision, with its tiles: four in each character. */
    List<List<Object>> since(long revision) {
        List<List<Object>> list = new ArrayList<>();
        for (int number = 0; number < blocks.length; number++) {
            if (blocks[number] != null && (revision == 0 || stamps[number] > revision)) list.add(List.of(number, text(blocks[number])));
        }
        return list;
    }

    private static String text(long[] block) {
        StringBuilder text = new StringBuilder(BLOCK * BLOCK / 4);
        for (long word : block) for (int i = 0; i < Long.SIZE; i += 4) text.append(Character.forDigit((int) (word >>> i & 15), 16));
        return text.toString();
    }

    void remove(int x, int y) {
        long[] block = blocks[y / BLOCK * side + x / BLOCK];
        if (block != null) block[bit(x, y) >> 6] &= ~(1L << bit(x, y));
    }

    void fill() {
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) add(x, y);
    }

    /** The same tiles on a larger map. */
    Sight moved(int dx, int dy, int now) {
        Sight moved = new Sight(now);
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) if (has(x, y)) moved.add(x + dx, y + dy);
        return moved;
    }

    private static int bit(int x, int y) {
        return y % BLOCK * BLOCK + x % BLOCK;
    }

    int size() {
        return size;
    }
}
