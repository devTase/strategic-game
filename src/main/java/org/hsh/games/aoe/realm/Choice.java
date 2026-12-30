package org.hsh.games.aoe.realm;

/** The answers to an {@link Omen}. */
public enum Choice {
    PAY(Omen.DRAGON, "Pay the tribute", "It takes the food and leaves the fields alone", new Price(110, 0, 60, 0)),
    HIDE(Omen.DRAGON, "Hide", "Some fields burn, and nobody makes it angry", Price.FREE),
    DEFEND(Omen.DRAGON, "Shoot it down", "Your towers and archers shoot. More fields burn, but you win its gold if it flees", Price.FREE),
    JOIN(Omen.TOURNEY, "Ride", "", new Price(0, 0, 60, 0)),
    DECLINE(Omen.TOURNEY, "Stay at home", "", Price.FREE),
    RIDE(Omen.TOURNEY, "Ride again", "", Price.FREE),
    LEAVE(Omen.TOURNEY, "Take the prize", "", Price.FREE),
    CURE(Omen.PLAGUE, "Buy medicine", "All are healthy in a moment, and work harder to thank you", new Price(12, 0, 14, 0)),
    REST(Omen.PLAGUE, "Send them to bed", "The sick do not work for 1:30, and nobody else catches it", Price.FREE),
    WORK(Omen.PLAGUE, "Work on", "The plague goes around for 2:30, and some of the sick can die", Price.FREE);

    public final Omen omen;
    public final String label;
    public final String text;
    /** For the first age, and the medicine is for one villager. */
    final Price price;

    Choice(Omen omen, String label, String text, Price price) {
        this.omen = omen;
        this.label = label;
        this.text = text;
        this.price = price;
    }
}
