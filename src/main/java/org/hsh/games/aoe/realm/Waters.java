package org.hsh.games.aoe.realm;

/** The looks of the seas behind each other. After the last one they come again. */
public enum Waters {
    NEAR_BLUE("The Near Blue", "Clear water and a friendly wind. The gulls know your name."),
    FOG_SHELF("The Fog Shelf", "Green fog and small lamps. Nobody is sure who holds them."),
    ICE_TEETH("The Ice Teeth", "The ice sings at night. It is not good at it."),
    WARM_DARK("The Warm Dark", "Black water, and a red light below. The cook is pleased."),
    EDGE("The Edge", "There are stars in the water. Do not step on them.");

    public final String label;
    public final String text;

    Waters(String label, String text) {
        this.label = label;
        this.text = text;
    }

    static Waters of(int sea) {
        return values()[(sea - 1) % values().length];
    }
}
