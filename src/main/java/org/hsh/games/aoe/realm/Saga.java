package org.hsh.games.aoe.realm;

/** The sagas, one after the other. Each one is a road of prizes with a companion in the middle and a greater one at its end. New ones go to the end. */
public enum Saga {
    EMBER("The Ember Road", "Smoke rises in the north, and nobody goes there twice.", Champion.ULRIC, null, null, Beast.DRAKE),
    STORM("The Storm Rider", "A knight rides in front of the thunder.", null, Beast.GRIFFIN, Champion.CEDRIC, null),
    CROWN("The Road of the Queen", "She lost a throne, and she wants a better one.", Champion.ISOLDE, null, Champion.MAERWYN, null);

    public final String label;
    public final String text;
    /** Who waits in the middle of the road: a hero or an animal. The other one is null. */
    final Champion friend;
    final Beast animal;
    /** Who waits at the end. */
    final Champion lastFriend;
    final Beast lastAnimal;

    Saga(String label, String text, Champion friend, Beast animal, Champion lastFriend, Beast lastAnimal) {
        this.label = label;
        this.text = text;
        this.friend = friend;
        this.animal = animal;
        this.lastFriend = lastFriend;
        this.lastAnimal = lastAnimal;
    }

    Saga next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
