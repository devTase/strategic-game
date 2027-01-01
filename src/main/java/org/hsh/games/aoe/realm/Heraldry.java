package org.hsh.games.aoe.realm;

import java.text.Normalizer;
import java.util.List;
import java.util.regex.Pattern;

/** The names and banners of the clans that the player finds, and the rule for the name of his own. */
final class Heraldry {
    static final int LONGEST = 20;
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N} .'-]{0,18}[\\p{L}\\p{N}.]");

    record Arms(String name, Banner banner) {
    }

    /** The colours are the ones of {@link Banner#COLOURS}: crimson, ivory, charcoal, silver, wine and bronze. */
    static final List<Arms> ALL = List.of(
            new Arms("Oaken Shield", new Banner(Weave.PLAIN, Emblem.OAK, 1, 5)),
            new Arms("Seven Lanterns", new Banner(Weave.HALVES, Emblem.TOWER, 2, 1)),
            new Arms("Crimson Dawn", new Banner(Weave.CHEVRON, Emblem.SUN, 0, 1)),
            new Arms("Old Tusk", new Banner(Weave.QUARTERS, Emblem.BOAR, 3, 4)),
            new Arms("Silver Key", new Banner(Weave.CROSS, Emblem.KEY, 4, 3)),
            new Arms("Night Forge", new Banner(Weave.STRIPES, Emblem.ANVIL, 2, 5)),
            new Arms("Pale Star", new Banner(Weave.PLAIN, Emblem.STAR, 4, 1)),
            new Arms("Last Harbour", new Banner(Weave.STRIPES, Emblem.SHIP, 3, 2)),
            new Arms("Stone Oath", new Banner(Weave.QUARTERS, Emblem.TOWER, 1, 2)));

    private Heraldry() {
    }

    static String clean(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ");
    }

    /** Null if a new clan can have this clean name, or the reason why not. */
    static String obstacle(Fellowship fellowship, String name) {
        if (!NAME.matcher(name).matches()) return "A name has 2 to " + LONGEST + " letters or numbers.";
        return fellowship.others.stream().anyMatch(c -> c.name.equalsIgnoreCase(name)) ? "A different clan has this name." : null;
    }
}
