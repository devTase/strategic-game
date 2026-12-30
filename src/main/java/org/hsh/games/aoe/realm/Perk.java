package org.hsh.games.aoe.realm;

/** What a building does better with each level above the first one, in percent. */
public enum Perk {
    TOWN("Villagers and ages are ready sooner", 3),
    /** One person for each level, and not a percent. */
    HOME("More people live here", 0),
    FIELD("More food from this farm", 2),
    STORE("More from each load that comes here", 2),
    DRILL("Everything here is ready sooner", 3),
    ARROWS("Its shots hit harder", 3),
    TRADE("Your traders bring more gold", 2),
    REST("Your heroes rest less", 3),
    VISITORS("Visitors pay more gold", 5),
    GLORY("Your people work and fight better", .5);

    public final String label;
    public final double percent;

    Perk(String label, double percent) {
        this.label = label;
        this.percent = percent;
    }
}
