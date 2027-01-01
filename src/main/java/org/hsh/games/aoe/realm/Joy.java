package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.List;

/**
 * New ornaments, clothes and a new level of beauty that came at the same moment. The page shows each number one time.
 *
 * @param beauty null without a new level
 */
record Joy(int number, List<Ornament> ornaments, List<Attire> clothes, Beauty beauty, int gems) implements Serializable {
}
