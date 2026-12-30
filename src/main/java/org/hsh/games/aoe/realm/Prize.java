package org.hsh.games.aoe.realm;

import java.io.Serializable;

/**
 * What was in a chest: a card of a hero or a thing, and always some gold and gems. After a mission it has {@code offer}
 * in place of them, and tells if the squad lost and how many soldiers fell. A gift has only a {@code title}, its
 * {@code loot} and gems. A dungeon has its name as {@code title}, and a relic comes alone. An egg, an animal and a
 * thing for the museum come alone too, and {@code isStar} tells that the animal grew up. The page shows each number one time.
 */
public record Prize(int number, Champion hero, boolean isNew, boolean isStar, Gear gear, int gold, int gems, Offer offer, boolean isLost, int fallen,
                    String title, Price loot, Relic relic, Rarity egg, Beast beast, int stage, Find find) implements Serializable {
    Prize(int number, Champion hero, boolean isNew, boolean isStar, Gear gear, int gold, int gems, Offer offer, boolean isLost, int fallen, String title, Price loot, Relic relic) {
        this(number, hero, isNew, isStar, gear, gold, gems, offer, isLost, fallen, title, loot, relic, null, null, 0, null);
    }

    static Prize egg(int number, Rarity rarity) {
        return new Prize(number, null, true, false, null, 0, 0, null, false, 0, null, null, null, rarity, null, 0, null);
    }

    static Prize beast(int number, Beast beast, int stage, boolean isNew, boolean isGrown) {
        return new Prize(number, null, isNew, isGrown, null, 0, 0, null, false, 0, null, null, null, null, beast, stage, null);
    }

    static Prize find(int number, Find find, Price loot, int gems) {
        return new Prize(number, null, true, false, null, 0, gems, null, false, 0, null, loot, null, null, null, 0, find);
    }
}
