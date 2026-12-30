package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;

/** The collections of the museum. A complete one helps the town for ever. */
public enum Trove {
    KINGS("Treasure of the Old Kings", "Miners work 10% faster", .10),
    HARVEST("Gifts of the Harvest", "Farmers, fishers and lumberjacks work 10% faster", .10),
    WARRIORS("Arms of the Heroes", "Soldiers and heroes hit 8% harder", .08),
    TRAVELLERS("Things of the Travellers", "Everybody walks 8% faster", .08);

    public final String label;
    public final String effect;
    final double bonus;

    Trove(String label, String effect, double bonus) {
        this.label = label;
        this.effect = effect;
        this.bonus = bonus;
    }

    List<Find> finds() {
        return Arrays.stream(Find.values()).filter(f -> f.trove == this).toList();
    }
}
