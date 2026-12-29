package org.hsh.games.aoe.realm;

/** What walls, gates and towers are made of. It changes with the age of the town, also for those that stand already. */
public enum Material {
    LOGS("Palisade", "Wooden Gate", "Wooden Tower", 300, 350, new Price(0, 4, 0, 0), new Price(0, 30, 0, 0), new Price(0, 75, 0, 25)),
    TIMBER("Timber Wall", "Timber Gate", "Watch Tower", 600, 600, new Price(0, 5, 0, 1), new Price(0, 40, 0, 10), new Price(0, 25, 0, 125)),
    STONE("Stone Wall", "Stone Gate", "Stone Tower", 1400, 800, new Price(0, 0, 0, 5), new Price(0, 20, 0, 30), new Price(0, 25, 0, 125)),
    BRICK("Brick Wall", "Brick Gate", "Brick Tower", 2000, 1000, new Price(0, 0, 0, 5), new Price(0, 20, 0, 30), new Price(0, 25, 0, 125)),
    MARBLE("Marble Wall", "Marble Gate", "Marble Tower", 2800, 1200, new Price(0, 0, 0, 6), new Price(0, 20, 0, 40), new Price(0, 25, 0, 125));

    private static final double GATE = 1.4;

    private final String wall;
    private final String gate;
    private final String tower;
    private final int wallHp;
    private final int towerHp;
    private final Price wallPrice;
    private final Price gatePrice;
    private final Price towerPrice;

    Material(String wall, String gate, String tower, int wallHp, int towerHp, Price wallPrice, Price gatePrice, Price towerPrice) {
        this.wall = wall;
        this.gate = gate;
        this.tower = tower;
        this.wallHp = wallHp;
        this.towerHp = towerHp;
        this.wallPrice = wallPrice;
        this.gatePrice = gatePrice;
        this.towerPrice = towerPrice;
    }

    /** The page draws all buildings with the same five steps. */
    static Material of(Age age) {
        return values()[Math.min(values().length - 1, (age.ordinal() + 1) / 2)];
    }

    String label(Structure structure) {
        return structure == Structure.WALL ? wall : structure == Structure.GATE ? gate : tower;
    }

    int hp(Structure structure) {
        return structure == Structure.WALL ? wallHp : structure == Structure.GATE ? (int) (wallHp * GATE) : towerHp;
    }

    Price price(Structure structure) {
        return structure == Structure.WALL ? wallPrice : structure == Structure.GATE ? gatePrice : towerPrice;
    }
}
