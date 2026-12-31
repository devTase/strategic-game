package org.hsh.games.aoe.realm;

/** The powers in the black tower. Who takes the throne chooses one of them, and keeps it until the throne is lost. */
public enum Boon {
    FIRE("Rain of Fire", "Fire falls on up to 12 enemies near your town. If nobody is there, it falls on the enemies at the tower", "No enemy is near your town or the tower", 3000, 0),
    PACT("Demon Pact", "Eight demons fight for you for 3 minutes. They come to your town if it is under attack, or else to the tower", "Your demons are here already", 6000, 1800),
    BLESSING("Black Blessing", "Your heroes get all their health back, can use their powers again and hit 40% harder for 2 minutes", "You have no hero on the map", 4200, 1200);

    public final String label;
    public final String effect;
    /** The reason if there is nothing to do. */
    final String nobody;
    /** Ticks until the holder can use it again. */
    public final int rest;
    /** Ticks that it goes on. */
    final int ticks;

    Boon(String label, String effect, String nobody, int rest, int ticks) {
        this.label = label;
        this.effect = effect;
        this.nobody = nobody;
        this.rest = rest;
        this.ticks = ticks;
    }
}
