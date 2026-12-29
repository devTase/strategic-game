package org.hsh.games.aoe.engine;

/** Where a hero wears a piece of equipment. The names go from common to legendary. */
public enum Slot {
    WEAPON("Weapon", "Scrap Pistol", "Shock Baton", "Mono Katana", "Rail Lance"),
    ARMOUR("Armour", "Patched Jacket", "Kevlar Coat", "Chrome Plate", "Titan Shell"),
    IMPLANT("Implant", "Cheap Optics", "Reflex Wire", "Neural Spike", "Ghost Cortex"),
    GADGET("Gadget", "Burner Phone", "Smoke Drone", "EMP Coil", "Void Beacon");

    public final String label;
    private final String[] names;

    Slot(String label, String... names) {
        this.label = label;
        this.names = names;
    }

    public String nameOf(Rarity rarity) {
        return names[rarity.ordinal()];
    }
}
