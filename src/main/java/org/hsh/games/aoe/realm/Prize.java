package org.hsh.games.aoe.realm;

import java.io.Serializable;

/**
 * What was in a chest: a card of a hero or a thing, and always some gold and gems. After a mission it has {@code offer}
 * in place of them, and tells if the squad lost and how many soldiers fell. A gift has only a {@code title}, its
 * {@code loot} and gems. A dungeon has its name as {@code title}, and a relic comes alone. The page shows each number one time.
 */
public record Prize(int number, Champion hero, boolean isNew, boolean isStar, Gear gear, int gold, int gems, Offer offer, boolean isLost, int fallen,
                    String title, Price loot, Relic relic) implements Serializable {
}
