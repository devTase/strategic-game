package org.hsh.games.aoe.realm;

import java.util.List;

import static org.hsh.games.aoe.realm.Yield.Type.BARRELS;
import static org.hsh.games.aoe.realm.Yield.Type.CHEST;
import static org.hsh.games.aoe.realm.Yield.Type.FOOD;
import static org.hsh.games.aoe.realm.Yield.Type.GEMS;
import static org.hsh.games.aoe.realm.Yield.Type.GOLD;
import static org.hsh.games.aoe.realm.Yield.Type.HASTE;
import static org.hsh.games.aoe.realm.Yield.Type.HULL;
import static org.hsh.games.aoe.realm.Yield.Type.ISLE;
import static org.hsh.games.aoe.realm.Yield.Type.LATE;
import static org.hsh.games.aoe.realm.Yield.Type.LESSON;
import static org.hsh.games.aoe.realm.Yield.Type.PEACE;
import static org.hsh.games.aoe.realm.Yield.Type.SIGHT;
import static org.hsh.games.aoe.realm.Yield.Type.WOOD;
import static org.hsh.games.aoe.realm.Yield.Type.WRECK;

/** Something strange at sea, with two answers. All words of the events are here. */
public enum Incident {
    BARREL_MAN("The man in the barrel", "A man floats by in a barrel. He says that he likes it there.",
            new Way("Take him on board", Yield.of(BARRELS, 1), 100, new Outcome("He asks for a second barrel, for his feet. Then he shows you a wreck.", Yield.of(WRECK, 1)), null),
            new Way("Wave to him", null, 100, new Outcome("He waves back with a fish. Then he throws it.", Yield.of(FOOD, 60)), null)),
    BOTTLE("The singing bottle", "A bottle sings your name. It is a little out of tune.",
            new Way("Open it", null, 50, new Outcome("The song flies away. Five gems stay in the bottle.", Yield.of(GEMS, 5)), new Outcome("The song is in your head now. The helmsman hums it and turns too late.", Yield.of(LATE, 30))),
            new Way("Sell it", null, 100, new Outcome("A gull buys it. You ask no questions.", Yield.of(GOLD, 80)), null)),
    CAPTAINS("Two captains", "Two small ships stopped here ten years ago. Each one waits for the other to go first.",
            new Way("Decide for the left one", null, 100, new Outcome("The left one goes first. The right one says that he wanted that.", Yield.of(GOLD, 120)), null),
            new Way("Stay for supper", null, 100, new Outcome("Both cook. Both wait for you to eat first.", Yield.of(GOLD, 120), Yield.of(WOOD, 120), Yield.of(LATE, 60)), null)),
    FOG("The polite fog", "The fog asks if it may come in. It has wiped its feet.",
            new Way("Let it in", null, 100, new Outcome("It tells you what it saw today. It talks slowly.", Yield.of(SIGHT, 1), Yield.of(LATE, 60)), null),
            new Way("Say no", null, 100, new Outcome("It understands. It leaves a card."), null)),
    GULLS("The gull parliament", "Two hundred gulls vote about your mast. You have one vote.",
            new Way("Give them fish", Yield.of(FOOD, 80), 100, new Outcome("They vote for you. Then all of them push.", Yield.of(HASTE, 50)), null),
            new Way("Vote", null, 50, new Outcome("You win by one vote. The gulls pay their taxes in fish.", Yield.of(FOOD, 100)), new Outcome("You lose. The deck is white now."))),
    OFFENDED("The island that was not there", "There is no island here on any chart. It looks a little offended.",
            new Way("Draw it in", null, 100, new Outcome("The island sits up straight for its picture.", Yield.of(ISLE, 1)), null),
            new Way("Say sorry", null, 100, new Outcome("It accepts. It even gives you something shiny.", Yield.of(GEMS, 3)), null)),
    RACE("The slow race", "An old woman on a sea snail wants to race. She has already started.",
            new Way("Race", Yield.of(GOLD, 80), 60, new Outcome("You win by a nose. The snail has a very long nose.", Yield.of(GOLD, 240)), new Outcome("She wins. She wants to race again tomorrow.")),
            new Way("Let her win", null, 100, new Outcome("She winks. A barrel rolls on your deck.", Yield.of(BARRELS, 1)), null)),
    LIBRARY("The wet library", "Books swim around the ship as fish do. One of them looks at you.",
            new Way("Read it", null, 100, new Outcome("It is about heroes. It gets one detail wrong.", Yield.of(LESSON, 40)), null),
            new Way("Dry them", null, 100, new Outcome("A collector pays for dry books. The wet ones swim on.", Yield.of(GOLD, 100)), null)),
    MOON("The moon on a rope", "Somebody tied the moon to a rock. The knot is quite good.",
            new Way("Cut the rope", null, 100, new Outcome("The moon goes up, and the sea goes with it. So do you.", Yield.of(HASTE, 50)), null),
            new Way("Learn the knot", null, 100, new Outcome("You use it for the sails at once. Nothing falls off any more.", Yield.of(HULL, 20)), null)),
    COOK("The ghost cook", "A ghost opens the kitchen of a wreck. He only wants someone to taste the soup.",
            new Way("Taste it", null, 70, new Outcome("He cries, and it rains in the kitchen. He gives you two barrels.", Yield.of(BARRELS, 2)), new Outcome("It needs salt. He throws the pot, and the deck gets a hole.", Yield.of(HULL, -10))),
            new Way("Take the pots", null, 100, new Outcome("They are heavy and old. One of them sighs.", Yield.of(GOLD, 100)), null)),
    WATER_DOOR("The door in the water", "A door floats in the sea. Someone knocks from below.",
            new Way("Open it", null, 50, new Outcome("A hand puts a chest on the deck. It closes the door again.", Yield.of(CHEST, 1)), new Outcome("A wet cat walks in. It brought food.", Yield.of(FOOD, 60))),
            new Way("Knock back", null, 100, new Outcome("Three gems come through the keyhole. Then a small \"thank you\".", Yield.of(GEMS, 3)), null)),
    SMALL_KING("The very small king", "A king as large as a thumb says that this sea is his. He asks for a tax.",
            new Way("Pay", Yield.of(GOLD, 60), 100, new Outcome("He speaks to one of the monsters. It is very sorry.", Yield.of(PEACE, 1)), null),
            new Way("Bow", null, 100, new Outcome("His navy brings wood. It takes all four of them.", Yield.of(WOOD, 60)), null));

    /** One answer. {@code cost} is null if it is free, and {@code bad} is null if the chance of the good end is 100%. */
    public record Way(String label, Yield cost, int chance, Outcome good, Outcome bad) {
    }

    /** What an answer brings, and the words for it. */
    public record Outcome(String text, List<Yield> yields) {
        Outcome(String text, Yield... yields) {
            this(text, List.of(yields));
        }
    }

    public final String label;
    public final String text;
    final List<Way> ways;

    Incident(String label, String text, Way one, Way two) {
        this.label = label;
        this.text = text;
        ways = List.of(one, two);
    }
}
