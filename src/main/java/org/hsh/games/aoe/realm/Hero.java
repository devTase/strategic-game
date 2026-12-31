package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

/** One hero of a town: the level, the stars and the things. {@code unit} is its place on the map. */
final class Hero implements Serializable {
    private static final long serialVersionUID = 1;
    static final int MAX_LEVEL = 30;
    /** The {@link #unit} of a hero who is on a mission. */
    static final int AWAY = -1;
    /** Cards for each star. */
    private static final int[] CARDS = {2, 3, 5, 8, 12};

    final Champion champion;
    int level = 1;
    int experience;
    /** Cards since the last star. The first card is the hero. */
    int cards;
    int stars;
    final Map<Slot, Gear> gear = new EnumMap<>(Slot.class);
    /** Number of the unit on the map, 0 while the hero is in the hall, or {@link #AWAY}. */
    int unit;
    /** The hero can leave the hall from this tick on. */
    int readyAt;
    /** The hero can use the {@link Power} from this tick on. */
    int powerAt;
    /** The squad of the hero while it is in the hall, so it comes back to the same one. */
    int squad;

    Hero(Champion champion) {
        this.champion = champion;
    }

    private double factor() {
        return (1 + .07 * (level - 1)) * (1 + .15 * stars);
    }

    int hp() {
        return (int) Math.round((champion.hp * factor() + gear.values().stream().mapToInt(Gear::hp).sum()) * (1 + sum(Buff.HEALTH) / 100.0));
    }

    /** What all things of the hero give of this. */
    int sum(Buff buff) {
        int sum = 0;
        for (Gear one : gear.values()) sum += one.sum(buff);
        return sum;
    }

    /** How strong the hero is without things. */
    double strength() {
        return factor() * (champion.hp + 10 * champion.attack);
    }

    /** All cards of this hero, with those for the stars. */
    int allCards() {
        return 1 + cards + Arrays.stream(CARDS).limit(stars).sum();
    }

    /** How much harder the hero hits this enemy. */
    double against(Kind enemy) {
        int sum = 0;
        for (Gear one : gear.values()) for (Trait trait : one.traits()) if (trait.buff().isAgainst(enemy)) sum += trait.amount();
        return 1 + sum / 100.0;
    }

    int attack() {
        Gear weapon = gear.get(Slot.WEAPON);
        return (int) Math.round((champion.attack * factor() + (weapon == null ? 0 : weapon.power())) * (1 + sum(Buff.ATTACK) / 100.0));
    }

    int armour() {
        return champion.armour + level / 8 + stars / 2 + sum(Buff.ARMOUR);
    }

    double speed() {
        Gear boots = gear.get(Slot.BOOTS);
        return Kind.HERO.speed * (1 + ((boots == null ? 0 : boots.percent()) + sum(Buff.SPEED)) / 100.0);
    }

    /** Experience for the next level. */
    int needed() {
        return 30 + 25 * level;
    }

    /** True if the hero has a new level. */
    boolean learn(int lesson) {
        if (level >= MAX_LEVEL) return false;
        Gear charm = gear.get(Slot.CHARM);
        experience += (int) Math.round(lesson * (1 + (charm == null ? 0 : charm.percent()) / 100.0));
        int before = level;
        while (level < MAX_LEVEL && experience >= needed()) {
            experience -= needed();
            level++;
        }
        if (level == MAX_LEVEL) experience = 0;
        return level > before;
    }

    /** The same with what the town of the hero learned. */
    boolean learn(Lord lord, int lesson) {
        return learn((int) Math.round(lesson * (1 + lord.gain(Research.HERO_TALES))));
    }

    /** Cards for the next star, or 0 if there is none. */
    int cardsNeeded() {
        return stars < CARDS.length ? CARDS[stars] : 0;
    }

    /** One more card of a hero that the town has already. True if it gives a star. */
    boolean addCard() {
        if (cardsNeeded() == 0 || ++cards < cardsNeeded()) return false;
        cards = 0;
        stars++;
        return true;
    }
}
