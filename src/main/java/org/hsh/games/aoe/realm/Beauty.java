package org.hsh.games.aoe.realm;

/** The levels of beauty of a town, one after the other. A town keeps the best one and gets its gems one time. */
public enum Beauty {
    TIDY_HAMLET("Tidy Hamlet", 15, 5), FRIENDLY_VILLAGE("Friendly Village", 50, 10), BLOOMING_VILLAGE("Blooming Village", 110, 15),
    FAIR_TOWN("Fair Town", 180, 20), SHINING_TOWN("Shining Town", 260, 30), JEWEL("Jewel of the Land", 350, 50);

    public final String label;
    final int least;
    final int gems;

    Beauty(String label, int least, int gems) {
        this.label = label;
        this.least = least;
        this.gems = gems;
    }
}
