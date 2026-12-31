package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.List;
import java.util.Random;

/** One thing for a hero. Only the things of the player have {@code traits}, so they do not change the rivals. */
public record Gear(int id, Slot slot, Rarity rarity, int power, List<Trait> traits) implements Serializable {
    /** An old save does not have the traits. */
    public Gear {
        if (traits == null) traits = List.of();
    }

    Gear(int id, Slot slot, Rarity rarity, int power) {
        this(id, slot, rarity, power, List.of());
    }

    /** The same thing with new traits. */
    Gear rolled(Random luck) {
        return new Gear(id, slot, rarity, power, Trait.roll(rarity, luck));
    }

    public String name() {
        return (traits.isEmpty() ? "" : traits.getFirst().buff().word + " ") + slot.name(rarity);
    }

    /** Health of armour. */
    int hp() {
        return slot == Slot.ARMOUR ? power * 12 : 0;
    }

    /** Percent of boots or of a charm. */
    int percent() {
        return slot == Slot.BOOTS ? power * 2 : slot == Slot.CHARM ? power * 5 : 0;
    }

    public String effect() {
        return switch (slot) {
            case WEAPON -> "+" + power + " attack";
            case ARMOUR -> "+" + hp() + " health";
            case BOOTS -> "+" + percent() + "% speed";
            case CHARM -> "+" + percent() + "% experience";
        };
    }

    int sum(Buff buff) {
        return traits.stream().filter(t -> t.buff() == buff).mapToInt(Trait::amount).sum();
    }

    /** One number to compare two things for the same slot. */
    int worth() {
        return (int) Math.round(power * slot.value + traits.stream().mapToDouble(t -> t.amount() * t.buff().value).sum());
    }
}
