package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.List;

/** News from the unknown sea for the page, which shows each one a single time. */
record Report(int number, Type type, String title, String text, String subject, List<Yield> yields) implements Serializable {
    enum Type {
        EVENT, FIND, ISLAND, TRIBE, PLACE, TREASURE, MONSTER, WIN, LOSS, DIVE, TRADE, FRIEND, FAMILY, CALM, SEA, COLONY, HOME
    }
}
