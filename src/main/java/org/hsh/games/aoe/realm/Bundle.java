package org.hsh.games.aoe.realm;

/** Gems for real money, when there is a payment provider. {@link Till} has the rules. */
public enum Bundle {
    HANDFUL("A handful of gems", 80, 99),
    POUCH("A pouch of gems", 450, 499),
    CASKET("A casket of gems", 1000, 999),
    VAULT("A vault of gems", 2200, 1999);

    final String label;
    final int gems;
    /** Cents of a euro. */
    final int cents;

    Bundle(String label, int gems, int cents) {
        this.label = label;
        this.gems = gems;
        this.cents = cents;
    }
}
