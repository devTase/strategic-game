package org.hsh.games.aoe.realm;

import java.util.List;

import static org.hsh.games.aoe.realm.Helm.BRACE;
import static org.hsh.games.aoe.realm.Helm.FIRE;
import static org.hsh.games.aoe.realm.Helm.TURN;

/** The monsters of the unknown sea. Each one has one special attack, and {@link Broadsides} has the fight. */
public enum Leviathan {
    PINCHBOTTOM("Old Pinchbottom", 1, 1, "A crab with a small lighthouse on its back. He keeps it clean.", "He takes the ship with one claw", "He blows out the lamp and walks home. Sideways.", new Beat(FIRE, 18)),
    BURBLEBACK("Burbleback", 1, 1.005, "A fat whale with a garden on its head. The roses are its pride.", "It jumps, and a large wave comes", "It dives, and one rose stays on the water.", new Beat(BRACE, 20)),
    DIMLIGHT("Mother Dimlight", 2, 1, "First there is only a friendly lamp. Then there is the rest of her.", "The lamp goes out, and she bites from that side", "She turns the lamp down and wishes you a good night.", new Beat(TURN, 18)),
    HOARBELLY("Hoarbelly", 3, 1.03, "A walrus as large as a hill, with ice in its beard. He only wanted to sleep.", "He breathes three blocks of ice", "He goes back to sleep. Now everybody is quiet.", new Beat(BRACE, 18), new Beat(BRACE, 15), new Beat(BRACE, 15)),
    KETTLEWYRM("Kettlewyrm", 4, .93, "A red eel that steams and whistles. Nobody wants the tea.", "It whistles and swells, and a shot makes it burst", "It is only warm now. It looks much happier.", new Beat(null, 20), new Beat(TURN, 16)),
    YAWN("The Yawn", 5, 1.03, "A mouth in the sea, and two sleepy eyes. It is very late for it.", "It breathes in and pulls the ship", "The mouth closes. Now the whole crew must yawn.", new Beat(TURN, 18), new Beat(FIRE, 16));

    /** One part of an attack: the button that stops it before its ticks are over. Without a button nobody may shoot. */
    record Beat(Helm answer, int ticks) {
    }

    /** What one of these needs in the first sea, as a part of what a dungeon needs, and how much more in each next sea. */
    private static final double NEED = .7;
    private static final double MORE = .15;
    private static final int LAST = 5;

    public final String label;
    /** The first sea with this monster. */
    final int sea;
    /** Its health, as a part of the normal one. An attack with more parts hurts later, so its monster has more. */
    final double health;
    public final String text;
    public final String attack;
    /** The words after a win of the ship. */
    public final String end;
    final List<Beat> beats;

    Leviathan(String label, int sea, double health, String text, String attack, String end, Beat... beats) {
        this.label = label;
        this.sea = sea;
        this.health = health;
        this.text = text;
        this.attack = attack;
        this.end = end;
        this.beats = List.of(beats);
    }

    /** The strength of a ship that is as strong as a monster of this sea. */
    static int need(Age age, int sea) {
        return (int) Math.round(Den.need(age.ordinal()) * (NEED + MORE * (Math.min(sea, LAST) - 1)));
    }
}
