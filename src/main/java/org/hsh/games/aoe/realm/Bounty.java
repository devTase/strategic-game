package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** What the town gets at one moment for its deeds and its beauty. The player sees all of it at once. */
final class Bounty {
    private final Realm realm;
    private final Lord lord;
    private final List<Ornament> ornaments = new ArrayList<>();
    private final List<Attire> clothes = new ArrayList<>();
    private Beauty beauty;
    private int gems;

    Bounty(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
    }

    /** True if it is new, and false if the town has it already. */
    boolean add(Ornament what) {
        if (!lord.decor.earned.add(what)) return false;
        lord.decor.keep(what, 1);
        return ornaments.add(what);
    }

    boolean add(Attire attire) {
        if (attire.isFromStart() || !lord.decor.clothes.add(attire)) return false;
        return clothes.add(attire);
    }

    /** The next level of beauty. */
    void add(Beauty level) {
        lord.decor.reached = level.ordinal() + 1;
        lord.gems += level.gems;
        gems += level.gems;
        beauty = level;
    }

    /** All that the deeds of the town bring now. */
    Bounty addEarned() {
        int now = lord.decor.beauty();
        for (Beauty level : Beauty.values()) if (level.ordinal() >= lord.decor.reached && level.least <= now) add(level);
        for (Ornament what : Ornament.values()) if (what.origin != null && what.origin.isReached(lord)) add(what);
        for (Attire attire : Attire.values()) if (attire.origin != null && attire.origin.isReached(lord)) add(attire);
        return this;
    }

    /** Tells the player, if there is something new. */
    void show() {
        if (beauty == null && ornaments.isEmpty() && clothes.isEmpty()) return;
        lord.decor.celebrate(ornaments, clothes, beauty, gems);
        lord.decor.changed(realm);
        if (beauty != null) tell("Your town is now a " + beauty.label);
        if (!ornaments.isEmpty()) tell(news("New ornament", ornaments.stream().map(o -> o.label).toList()));
        if (!clothes.isEmpty()) tell("New clothes: " + clothes.stream().map(c -> c.label).collect(Collectors.joining(", ")));
    }

    private static String news(String one, List<String> labels) {
        return (labels.size() > 1 ? one + "s: " : one + ": ") + String.join(", ", labels);
    }

    private void tell(String text) {
        lord.tell(Notice.Tone.GOOD, text + ".", -1, -1);
    }
}
