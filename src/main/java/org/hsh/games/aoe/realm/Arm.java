package org.hsh.games.aoe.realm;

/** The kinds of battalions. The numbers are for one soldier, compared with a soldier on foot. The price is for a full battalion at {@link Recruits#FIRST}. */
public enum Arm {
    FOOT("Foot", "Beats spears. Archers hurt it", Kind.ROYAL_GUARD, new Price(600, 0, 250, 0), .8, 0, 1, 0, 1.1),
    SPEARS("Spears", "Stops riders. Foot hurts it", Kind.HALBERDIER, new Price(500, 300, 100, 0), .8, 0, .9, 0, 1.1),
    ARCHERS("Archers", "Beats foot from far away. Riders hurt it", Kind.ARCHER, new Price(300, 500, 200, 0), .8, 200, .45, .34, .8),
    RIDERS("Riders", "Fast. Beats archers and machines. Spears stop it", Kind.KNIGHT, new Price(800, 0, 400, 0), 1.7, 0, 1.1, 0, 1),
    MACHINES("Machines", "Breaks close ranks from very far away. Weak if somebody comes near", Kind.CATAPULT, new Price(200, 700, 300, 250), .5, 330, .25, .16, .8);

    public final String label;
    public final String text;
    /** The normal soldier of a town. Some peoples send their own one. */
    final Kind kind;
    final Price price;
    /** Steps on the field for each tick. */
    final double speed;
    /** 0 for a fight hand to hand. */
    final double reach;
    final double melee;
    final double shot;
    final double tough;

    Arm(String label, String text, Kind kind, Price price, double speed, double reach, double melee, double shot, double tough) {
        this.label = label;
        this.text = text;
        this.kind = kind;
        this.price = price;
        this.speed = speed;
        this.reach = reach;
        this.melee = melee;
        this.shot = shot;
        this.tough = tough;
    }

    /** How much harder it hits this kind of battalion. */
    double against(Arm other) {
        return switch (this) {
            case FOOT -> other.pick(1, 1.7, .9, 1, 1.6);
            case SPEARS -> other.pick(.8, 1, 1, 2.3, 1);
            case ARCHERS -> other.pick(1.8, 1, 1, .7, .7);
            case RIDERS -> other.pick(1, .6, 2.4, 1, 2.4);
            case MACHINES -> other.pick(1.2, 1.2, .8, .5, 1.2);
        };
    }

    private double pick(double foot, double spears, double archers, double riders, double machines) {
        return switch (this) {
            case FOOT -> foot;
            case SPEARS -> spears;
            case ARCHERS -> archers;
            case RIDERS -> riders;
            case MACHINES -> machines;
        };
    }

    boolean isRanged() {
        return reach > 0;
    }

    /** Who fights for this people. */
    Kind kind(Folk folk) {
        return switch (folk) {
            case HEARTH -> this == SPEARS ? folk.soldier : kind;
            case NORTH, STONE -> this == FOOT ? folk.soldier : kind;
            case LION -> this == RIDERS ? folk.soldier : kind;
            case WOOD -> this == ARCHERS ? folk.soldier : kind;
            case SAND -> kind;
        };
    }
}
