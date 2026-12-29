package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** One thing for a hero. */
public record Gear(int id, Slot slot, Rarity rarity, int power) implements Serializable {
    public String name() {
        return slot.name(rarity);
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
}
