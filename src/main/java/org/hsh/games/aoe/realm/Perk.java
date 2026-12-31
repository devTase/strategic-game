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
    GLORY("Your people work and fight better", .5),
    MENDING("It mends faster", 3),
    /** This one, the ships and the soldiers who come back are added to the number of the building. */
    PANTRY("More food in the winter", 1.5),
    HIRE("New mercenaries come sooner", 3),
    SAIL("Your ships are faster", .5),
    CURE("More soldiers come back", 1),
    LESSONS("Heroes learn more", 3),
    LOOKOUT("It sees farther", 1.5),
    CARE("Eggs hatch sooner, and animals learn more", 3),
    INTEREST("More interest", 2);

    public final String label;
    public final double percent;

    Perk(String label, double percent) {
        this.label = label;
        this.percent = percent;
    }
}
