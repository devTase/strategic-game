package org.hsh.games.aoe.realm;

/** The titles for won wars. A town gets the prize of each one time. */
public enum Glory {
    CAPTAIN("Captain", 0, 0), COMMANDER("Commander", 2, 15), MARSHAL("Marshal", 7, 25), WARLORD("Warlord", 16, 40), CONQUEROR("Conqueror", 32, 60), LEGEND("Legend of War", 60, 100);

    public final String label;
    /** The laurels that a town needs. */
    public final int laurels;
    /** A royal chest comes with the gems. */
    public final int gems;

    Glory(String label, int laurels, int gems) {
        this.label = label;
        this.laurels = laurels;
        this.gems = gems;
    }

    static Glory of(int laurels) {
        Glory best = CAPTAIN;
        for (Glory glory : values()) if (laurels >= glory.laurels) best = glory;
        return best;
    }
}
