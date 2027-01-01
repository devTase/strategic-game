package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Where a {@link Bundle} gives its gems. Nobody pays here. A real purchase needs a payment provider and a server that
 * confirms it, and only that server may call this.
 */
public final class Till {
    private Till() {
    }

    public static Reply give(Realm realm, Bundle bundle) {
        Lord lord = realm.lords.get(Realm.PLAYER);
        lord.gems += bundle.gems;
        lord.shop.paid += bundle.gems;
        return Reply.OK;
    }

    static List<Object> rules() {
        return Arrays.stream(Bundle.values()).map(b -> (Object) Map.of("id", b, "label", b.label, "gems", b.gems, "cents", b.cents)).toList();
    }
}
