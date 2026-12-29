package org.hsh.games.aoe.realm;

/** What a squad with a hero can do outside the map. The numbers are for the first age. */
public enum Mission {
    WOLVES("Wolves in the old forest", "The shepherds lose a sheep each night.", Length.SHORT, new Price(220, 0, 40, 0), 3, 40, false),
    MERCHANTS("The road of the merchants", "Ride with their carts to the next market.", Length.SHORT, new Price(0, 0, 180, 0), 3, 30, false),
    PILGRIMS("The walk of the pilgrims", "They carry little, but they thank with their hearts.", Length.SHORT, new Price(80, 0, 40, 0), 6, 30, false),
    FORT("The fort of the bandits", "Behind its gate is what they took for years.", Length.MEDIUM, new Price(0, 200, 450, 0), 6, 110, false),
    RUINS("The old ruins", "Nobody knows who built them, or what is still inside.", Length.MEDIUM, new Price(0, 0, 60, 250), 4, 80, true),
    TOURNAMENT("The tournament of the king", "The best riders of the land are there.", Length.MEDIUM, new Price(0, 0, 150, 0), 10, 200, false),
    BEAST("The beast of the black lake", "Three villages are empty already.", Length.LONG, new Price(300, 0, 700, 0), 14, 420, true),
    CROWN("The lost crown", "The last king who wore it went north.", Length.LONG, new Price(0, 0, 900, 0), 20, 300, true),
    ISLAND("The island in the fog", "Its forests and mines belong to nobody.", Length.LONG, new Price(900, 900, 300, 500), 10, 260, true);

    /** How long a mission takes, and how strong the squad must be. A long one is for the time without the game. */
    enum Length {
        SHORT(3, 35), MEDIUM(12, 65), LONG(180, 100);

        final int ticks;
        final int need;

        Length(int minutes, int need) {
            this.ticks = minutes * 60 * Realm.TICKS_PER_SECOND;
            this.need = need;
        }
    }

    public final String label;
    public final String text;
    final Length length;
    final Price loot;
    final int gems;
    final int lesson;
    /** A chest comes with a success. After a long mission it is a royal one. */
    public final boolean hasChest;

    Mission(String label, String text, Length length, Price loot, int gems, int lesson, boolean hasChest) {
        this.label = label;
        this.text = text;
        this.length = length;
        this.loot = loot;
        this.gems = gems;
        this.lesson = lesson;
        this.hasChest = hasChest;
    }

    public boolean isLong() {
        return length == Length.LONG;
    }
}
