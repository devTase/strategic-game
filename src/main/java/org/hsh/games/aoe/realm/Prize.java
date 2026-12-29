package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** What was in a chest: a card of a hero or a thing, and always some gold and gems. The page shows each number one time. */
public record Prize(int number, Champion hero, boolean isNew, boolean isStar, Gear gear, int gold, int gems) implements Serializable {
}
