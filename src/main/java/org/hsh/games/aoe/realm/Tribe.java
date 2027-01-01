package org.hsh.games.aoe.realm;

/** The peoples who live on islands of the unknown sea. Each of the first seas has one of them. */
public enum Tribe {
    PATCHWRIGHTS("The Patchwrights", "Marrow Quill", Stuff.WOOD, Stuff.GOLD, Ornament.PATCHWORK_MAST,
            "They build one large town from all ships that ever sank. No two walls match, and they are proud of it.",
            "This plank is Edgar. Do not step on Edgar.",
            "Another plank! I will call her Maud.",
            "We gave your ship a second skin. It has a name too.",
            "Your galleons have 10% more health at sea"),
    HUMFOLK("The Humfolk", "Ossa Lull", Stuff.FOOD, Stuff.STONE, Ornament.HUMMING_STONE,
            "They live in sea caves and hum instead of shouting. The caves do the rest.",
            "Welcome, welcome. The second one was the cave.",
            "Mmm. The cave says thank you, and so do I.",
            "We hum when something large comes near. You will hear us earlier now.",
            "You see the sign of a monster 0.5 seconds longer"),
    SNAILHERDS("The Snailherds", "Nib Saltwhistle", Stuff.STONE, Stuff.FOOD, Ornament.SNAIL_SHELL,
            "They take giant sea snails to the meadows below the water. They are never late, and never early.",
            "I am nine, and I am the chief. The snails voted.",
            "Good stone. The snails will look at it for a week.",
            "Take a barrel from us each time. The snails carried it, so it is not fresh.",
            "One barrel of each expedition is free"),
    CORKKEEPERS("The Corkkeepers", "Keeper Pell", Stuff.GOLD, Stuff.WOOD, Ornament.LETTER_TREE,
            "They collect each bottle with a letter and answer all of them. Some of them wait for 100 years.",
            "There you are. I have a letter for you already.",
            "I will write this down. Then I will put it in a bottle.",
            "We read all letters about these waters. Now your chart knows them too.",
            "The chart shows the signs one row farther");

    public final String label;
    public final String speaker;
    final Stuff asks;
    final Stuff pays;
    /** The ornament that is their treasure. */
    final Ornament keepsake;
    public final String about;
    /** What the speaker says at the first visit, after a trade, and as a friend. */
    public final String hello;
    public final String thanks;
    public final String friend;
    public final String help;

    Tribe(String label, String speaker, Stuff asks, Stuff pays, Ornament keepsake, String about, String hello, String thanks, String friend, String help) {
        this.label = label;
        this.speaker = speaker;
        this.asks = asks;
        this.pays = pays;
        this.keepsake = keepsake;
        this.about = about;
        this.hello = hello;
        this.thanks = thanks;
        this.friend = friend;
        this.help = help;
    }

    /** The people of this sea, or null. */
    static Tribe of(int sea) {
        return sea <= values().length ? values()[sea - 1] : null;
    }
}
