package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;

/** The ages of a town. {@code price} and {@code ticks} are for the step into this age. */
public enum Age {
    DARK("Dark Age", Price.FREE, 0, 100, 0, 1),
    FEUDAL("Feudal Age", new Price(500, 0, 0, 0), 900, 100, 0, 1),
    GUILDS("Age of Guilds", new Price(700, 0, 150, 0), 900, 100, 5, 2),
    CASTLES("Age of Castles", new Price(900, 0, 300, 0), 1000, 105, 10, 2),
    FAITH("Age of Faith", new Price(1100, 0, 450, 0), 1000, 110, 15, 2),
    KNIGHTS("Age of Knights", new Price(1300, 0, 600, 0), 1100, 115, 20, 3),
    CROWN("Age of the Crown", new Price(1500, 0, 750, 0), 1100, 120, 25, 3),
    STEEL("Age of Steel", new Price(1700, 300, 900, 0), 1200, 125, 30, 3),
    POWDER("Age of Powder", new Price(1900, 0, 1100, 200), 1200, 130, 35, 4),
    GOLDEN("Golden Age", new Price(2200, 500, 1400, 300), 1500, 140, 45, 4);

    /** Different buildings of an age that a town needs before the next one, if this age has so many. */
    private static final int BUILDINGS = 2;

    public final String label;
    public final Price price;
    public final int ticks;
    /** The largest number of people. */
    public final int people;
    /** Soldiers hit harder and villagers gather faster by this part, in percent. */
    public final int bonus;
    /** Heroes that can be on the map at the same time. */
    public final int heroes;

    Age(String label, Price price, int ticks, int people, int bonus, int heroes) {
        this.label = label;
        this.price = price;
        this.ticks = ticks;
        this.people = people;
        this.bonus = bonus;
        this.heroes = heroes;
    }

    public boolean isLast() {
        return ordinal() == values().length - 1;
    }

    public Age next() {
        return isLast() ? this : values()[ordinal() + 1];
    }

    /** Buildings of this age that count for the step into the next one. */
    public List<Structure> landmarks() {
        return Arrays.stream(Structure.values()).filter(s -> s.age == this && s.isLandmark()).toList();
    }

    public int landmarksNeeded() {
        return Math.min(BUILDINGS, landmarks().size());
    }

    /** What a town paid to be in this age. */
    int cost() {
        return Arrays.stream(values()).filter(a -> a.compareTo(this) <= 0).mapToInt(a -> a.price.sum()).sum();
    }
}
