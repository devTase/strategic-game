package org.hsh.games.aoe.realm;

import java.text.Normalizer;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Who the player is: a name and a picture. The page draws the picture from its name. */
public final class Persona {
    static final int LONGEST = 16;
    static final String FIRST_FACE = "sign:CROWN";
    /** The pictures that everybody can use. A hero or an animal gives its own picture. */
    static final List<String> FACES = List.of(FIRST_FACE, "sign:HORNED_HELM", "sign:RUNE_AXE", "sign:WAR_HORN", "sign:skull", "sign:star",
            "sign:LANTERN", "sign:COMPASS", "unit:VILLAGER", "unit:MILITIA", "unit:ARCHER", "unit:KNIGHT", "unit:MONK", "unit:BERSERKER",
            "unit:HAMMERER", "unit:LONGBOWMAN", "unit:CAMEL_ARCHER", "unit:WOLF", "unit:BOAR", "unit:SKELETON", "unit:TROLL", "unit:TOAD", "unit:OGRE", "unit:CYCLOPS");
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N} .'-]{0,14}[\\p{L}\\p{N}.]");

    private Persona() {
    }

    static Reply introduce(Realm realm, Lord lord, Order.Introduce o) {
        String name = Normalizer.normalize(o.name(), Normalizer.Form.NFC).strip().replaceAll("\\s+", " ");
        if (!NAME.matcher(name).matches()) return Reply.no("A name has 2 to " + LONGEST + " letters or numbers.");
        if (realm.lords.stream().anyMatch(l -> l != lord && l.name().equalsIgnoreCase(name))) return Reply.no("A different town has this name.");
        if (!canUse(lord, o.face())) return Reply.no("You do not have this picture yet.");
        lord.title = name;
        lord.face = o.face();
        return Reply.OK;
    }

    /** A picture that the player uses now stays, also in a new game without its hero. */
    private static boolean canUse(Lord lord, String face) {
        return FACES.contains(face) || face.equals(lord.face)
                || lord.heroes.stream().anyMatch(h -> face.equals("hero:" + h.champion))
                || lord.pets.stream().anyMatch(p -> face.equals("pet:" + p.beast.kind));
    }

    /** The player keeps the name, the picture and the pass in a new game. */
    public static Realm keep(Realm old, Realm fresh) {
        Lord from = old.lords.get(Realm.PLAYER);
        Lord to = fresh.lords.get(Realm.PLAYER);
        to.title = from.title;
        to.face = from.face;
        Fairs.keep(from, to);
        to.pass = from.pass;
        Parcels.keep(from, to);
        return fresh;
    }

    static Map<String, Object> rules() {
        return Map.of("faces", FACES, "longest", LONGEST);
    }

    /** The name is empty until the player chooses one. */
    static Map<String, Object> view(Lord lord) {
        return Map.of("name", lord.title == null ? "" : lord.title, "face", lord.face == null ? FIRST_FACE : lord.face);
    }
}
