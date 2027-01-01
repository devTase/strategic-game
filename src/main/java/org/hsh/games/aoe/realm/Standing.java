package org.hsh.games.aoe.realm;

/** What a people of the sea thinks about the town, from its trust, and how well it pays. */
public enum Standing {
    STRANGERS("Strangers", 0, 1), GUESTS("Guests", 25, 1.15), FRIENDS("Friends", 50, 1.3), FAMILY("Family", 100, 1.3);

    public final String label;
    final int trust;
    final double pay;

    Standing(String label, int trust, double pay) {
        this.label = label;
        this.trust = trust;
        this.pay = pay;
    }

    static Standing of(int trust) {
        Standing best = STRANGERS;
        for (Standing one : values()) if (trust >= one.trust) best = one;
        return best;
    }
}
