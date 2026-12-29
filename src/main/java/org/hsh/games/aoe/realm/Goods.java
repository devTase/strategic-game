package org.hsh.games.aoe.realm;

/** What the merchant sells. */
public enum Goods {
    LOAD(null, null),
    THING(null, null),
    CARD(null, null),
    CHEST("Chest", "A card of a hero or a thing for a hero"),
    ROYAL("Royal chest", "Always rare or better"),
    FEAST("Feast", "Villagers work 40% faster for 5 minutes"),
    DRUMS("War drums", "Soldiers hit 20% harder for 5 minutes");

    /** How long a feast or the drums help. */
    static final int TICKS = 3000;
    static final double FEAST_BONUS = .4;
    static final double DRUMS_BONUS = .2;
    static final int GEMS = 8;

    /** Null if the page takes the words from what is inside. */
    public final String label;
    public final String text;

    Goods(String label, String text) {
        this.label = label;
        this.text = text;
    }
}
