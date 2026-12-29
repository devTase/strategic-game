package org.hsh.games.aoe.realm;

/** The ground of one tile. {@code code} is its letter for the page. */
public enum Terrain {
    GRASS('g', true, true), DRY('d', true, true), SAND('s', true, true), FORD('f', true, false), WATER('w', false, false), SNOW('n', true, true);

    public final char code;
    public final boolean isOpen;
    public final boolean canBuild;

    Terrain(char code, boolean isOpen, boolean canBuild) {
        this.code = code;
        this.isOpen = isOpen;
        this.canBuild = canBuild;
    }
}
