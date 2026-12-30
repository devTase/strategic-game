package org.hsh.games.aoe.realm;

/**
 * The four seasons. {@code farm} and {@code fish} are the work of farms and of fishing boats in percent. Each season has a
 * festival: a task for the player, and a prize for it before the season ends.
 */
public enum Season {
    SPRING("Spring", 3000, 100, 100, "Eggs hatch two times as fast", "Blossom Fair", Duty.BUILD, 4, new Price(150, 150, 0, 0), 6),
    SUMMER("Summer", 3000, 110, 125, "Boats catch 25% more fish", "Midsummer Games", Duty.FIGHT, 8, new Price(0, 0, 200, 0), 6),
    AUTUMN("Autumn", 2700, 140, 100, "Farms give 40% more food", "Harvest Feast", Duty.FOOD, 500, new Price(200, 200, 0, 0), 8),
    WINTER("Winter", 2100, 0, 80, "Farms rest, and the rivers freeze", "Feast of Lights", Duty.WOOD, 350, new Price(200, 0, 200, 0), 10);

    public final String label;
    public final int ticks;
    final int farm;
    final int fish;
    public final String effect;
    public final String feast;
    final Duty duty;
    final int amount;
    /** For the first age. */
    final Price loot;
    final int gems;

    Season(String label, int ticks, int farm, int fish, String effect, String feast, Duty duty, int amount, Price loot, int gems) {
        this.label = label;
        this.ticks = ticks;
        this.farm = farm;
        this.fish = fish;
        this.effect = effect;
        this.feast = feast;
        this.duty = duty;
        this.amount = amount;
        this.loot = loot;
        this.gems = gems;
    }

    Season next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** What the town must do for the festival. */
    int amount(Lord lord) {
        return duty.grows ? Merchant.scaled(lord, amount) : amount;
    }
}
