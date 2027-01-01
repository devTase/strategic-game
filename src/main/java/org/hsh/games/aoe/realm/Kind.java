package org.hsh.games.aoe.realm;

/**
 * All units. {@code speed} is in tiles for each tick, {@code reach} is the range in tiles (0 for a fight hand to hand),
 * and {@code pause} the ticks between two hits.
 */
public enum Kind {
    VILLAGER("Villager", Structure.TOWN_CENTER, Age.DARK, new Price(50, 0, 0, 0), 200, 30, 3, 0, 0, 20, .10, 5),
    MILITIA("Militia", Structure.BARRACKS, Age.DARK, new Price(60, 0, 20, 0), 210, 50, 6, 1, 0, 18, .10, 6),
    SPEARMAN("Spearman", Structure.BARRACKS, Age.FEUDAL, new Price(35, 25, 0, 0), 220, 50, 4, 0, 0, 24, .105, 6),
    ARCHER("Archer", Structure.ARCHERY_RANGE, Age.FEUDAL, new Price(0, 25, 45, 0), 280, 32, 5, 0, 5, 20, .10, 7),
    SCOUT("Scout", Structure.STABLE, Age.FEUDAL, new Price(80, 0, 0, 0), 260, 50, 4, 0, 0, 20, .19, 8),
    SWORDSMAN("Swordsman", Structure.BARRACKS, Age.GUILDS, new Price(60, 0, 30, 0), 220, 70, 9, 1, 0, 18, .10, 6),
    HALBERDIER("Halberdier", Structure.BARRACKS, Age.STEEL, new Price(65, 40, 0, 0), 240, 90, 10, 2, 0, 20, .105, 6),
    CROSSBOWMAN("Crossbowman", Structure.ARCHERY_RANGE, Age.CASTLES, new Price(0, 35, 50, 0), 290, 42, 8, 0, 5.5, 23, .10, 7),
    GUNNER("Hand Gunner", Structure.ARCHERY_RANGE, Age.POWDER, new Price(50, 0, 65, 0), 310, 52, 17, 0, 6, 34, .10, 7),
    KNIGHT("Knight", Structure.STABLE, Age.KNIGHTS, new Price(70, 0, 65, 0), 310, 110, 11, 3, 0, 18, .16, 6),
    ROYAL_KNIGHT("Royal Knight", Structure.STABLE, Age.GOLDEN, new Price(90, 0, 90, 0), 330, 150, 15, 4, 0, 17, .17, 7),
    ROYAL_GUARD("Royal Guard", Structure.CASTLE, Age.CROWN, new Price(80, 0, 60, 0), 290, 105, 13, 4, 0, 18, .105, 6),
    MONK("Monk", Structure.CHURCH, Age.FAITH, new Price(0, 0, 80, 0), 320, 40, 0, 0, 0, 20, .095, 7),
    RAM("Ram", Structure.SIEGE_WORKSHOP, Age.KNIGHTS, new Price(0, 160, 50, 0), 400, 190, 4, 4, 0, 32, .07, 5),
    CATAPULT("Catapult", Structure.SIEGE_WORKSHOP, Age.CROWN, new Price(0, 180, 120, 0), 450, 70, 20, 0, 7.5, 52, .065, 8),
    CANNON("Cannon", Structure.SIEGE_WORKSHOP, Age.POWDER, new Price(0, 180, 200, 0), 500, 100, 38, 1, 8.5, 60, .06, 9),
    /** Only {@link Champion} has the real numbers. */
    HERO("Hero", null, null, Price.FREE, 0, 150, 10, 1, 0, 18, .115, 8),
    DEER("Deer", null, null, Price.FREE, 0, 6, 0, 0, 0, 20, .06, 0),
    WOLF("Wolf", null, null, Price.FREE, 0, 22, 3, 0, 0, 18, .115, 4),
    BANDIT("Bandit", null, null, Price.FREE, 0, 40, 5, 0, 0, 20, .10, 6),
    BANDIT_ARCHER("Bandit Archer", null, null, Price.FREE, 0, 28, 4, 0, 4, 24, .10, 6),
    BOAR("Boar", null, null, Price.FREE, 0, 38, 4, 0, 0, 21, .09, 4),
    BEAR("Bear", null, null, Price.FREE, 0, 110, 9, 1, 0, 24, .095, 5),
    SKELETON("Skeleton", null, null, Price.FREE, 0, 45, 6, 0, 0, 18, .09, 6),
    SKELETON_ARCHER("Skeleton Archer", null, null, Price.FREE, 0, 32, 5, 0, 4.5, 24, .09, 6),
    SPIDER("Giant Spider", null, null, Price.FREE, 0, 55, 8, 0, 0, 16, .14, 6),
    TROLL("Troll", null, null, Price.FREE, 0, 240, 18, 2, 0, 30, .075, 6),
    /** The bosses. {@link Boss} has the rest of their numbers. */
    GREAT_BEAR("Grimpaw, the Great Bear", null, null, Price.FREE, 0, 450, 14, 2, 0, 22, .10, 7),
    BANDIT_QUEEN("Red Marta, the Bandit Queen", null, null, Price.FREE, 0, 520, 13, 1, 0, 17, .105, 7),
    BONE_KING("The Bone King", null, null, Price.FREE, 0, 1000, 18, 2, 0, 20, .09, 8),
    STONE_GIANT("Mossback, the Stone Giant", null, null, Price.FREE, 0, 1700, 22, 3, 0, 36, .07, 8),
    DRAGON("Cinderwing, the Dragon", null, null, Price.FREE, 0, 2600, 18, 3, 4, 30, .13, 9),
    CART("Trade Cart", Structure.MARKET, Age.GUILDS, new Price(0, 100, 40, 0), 260, 70, 0, 0, 0, 0, .095, 4),
    FISHING_BOAT("Fishing Boat", Structure.DOCK, Age.DARK, new Price(0, 70, 0, 0), 240, 60, 0, 0, 0, 0, .12, 5),
    MERCHANT_SHIP("Merchant Ship", Structure.DOCK, Age.GUILDS, new Price(0, 130, 50, 0), 320, 130, 0, 1, 0, 0, .125, 6),
    GALLEY("War Galley", Structure.DOCK, Age.FEUDAL, new Price(0, 110, 40, 0), 320, 130, 8, 1, 6, 24, .135, 8),
    GALLEON("Galleon", Structure.DOCK, Age.POWDER, new Price(0, 220, 140, 0), 480, 300, 28, 3, 8, 40, .115, 9),
    PIRATE("Pirate Ship", null, null, Price.FREE, 0, 150, 8, 1, 5, 26, .125, 7),
    /** Only in a dungeon. */
    SPIDER_QUEEN("Silkfang, the Spider Queen", null, null, Price.FREE, 0, 700, 15, 1, 0, 18, .12, 7),
    /** The soldiers of the {@link Folk}s. Each people has only one of them. */
    YEOMAN("Yeoman", Structure.VILLAGE_GREEN, Age.FEUDAL, new Price(55, 20, 0, 0), 210, 68, 7, 1, 0, 19, .105, 6),
    BERSERKER("Berserker", Structure.MEAD_HALL, Age.FEUDAL, new Price(65, 0, 25, 0), 220, 72, 10, 0, 0, 16, .12, 6),
    LANCER("Lancer", Structure.TOURNEY_GROUND, Age.FEUDAL, new Price(75, 0, 45, 0), 280, 85, 8, 1, 0, 19, .165, 7),
    LONGBOWMAN("Longbowman", Structure.GREAT_OAK, Age.FEUDAL, new Price(0, 35, 45, 0), 280, 36, 6, 0, 6.5, 21, .10, 9),
    HAMMERER("Hammerer", Structure.DEEP_FORGE, Age.FEUDAL, new Price(60, 0, 35, 0), 260, 95, 9, 2, 0, 23, .085, 6),
    CAMEL_ARCHER("Camel Archer", Structure.CARAVANSERAI, Age.FEUDAL, new Price(55, 0, 50, 0), 290, 62, 6, 0, 4, 21, .15, 8),
    /** The titans. They are too strong for one town. */
    TREANT("Elderroot, the Walking Oak", null, null, Price.FREE, 0, 2300, 15, 1, 0, 32, .06, 8),
    HYDRA("Mirefang, the Hydra", null, null, Price.FREE, 0, 5500, 19, 2, 3, 20, .08, 9),
    COLOSSUS("Emberhulk, the Burning Colossus", null, null, Price.FREE, 0, 11_000, 30, 3, 0, 34, .065, 9),
    /** The animals from eggs. {@link Pet} makes them stronger with each level. */
    TAME_WOLF("Wolf", null, null, Price.FREE, 0, 70, 7, 0, 0, 16, .16, 7),
    FALCON("Falcon", null, null, Price.FREE, 0, 45, 6, 0, 0, 11, .22, 12),
    TAME_BEAR("Bear", null, null, Price.FREE, 0, 140, 11, 1, 0, 24, .145, 6),
    WHITE_STAG("White Stag", null, null, Price.FREE, 0, 100, 6, 0, 0, 20, .17, 8),
    GRIFFIN("Griffin", null, null, Price.FREE, 0, 140, 13, 1, 0, 18, .19, 10),
    DRAKE("Dragon", null, null, Price.FREE, 0, 125, 13, 1, 3.5, 26, .155, 9),
    /** They come only with the red moon. */
    GHOUL("Ghoul", null, null, Price.FREE, 0, 38, 5, 0, 0, 17, .115, 6),
    REAVER("The Red Reaver", null, null, Price.FREE, 0, 320, 15, 2, 0, 22, .095, 8),
    /** Large and ugly. The first three walk around, and the others are bosses. */
    TOAD("Giant Toad", null, null, Price.FREE, 0, 60, 5, 0, 0, 24, .085, 5),
    OGRE("Ogre", null, null, Price.FREE, 0, 170, 13, 1, 0, 28, .08, 6),
    CYCLOPS("Cyclops", null, null, Price.FREE, 0, 420, 27, 2, 0, 36, .07, 7),
    GULPMAW("Gulpmaw, the Swamp Toad", null, null, Price.FREE, 0, 520, 15, 1, 0, 24, .085, 7),
    OGRE_KING("Grubgut, the Ogre King", null, null, Price.FREE, 0, 2000, 22, 3, 0, 32, .075, 8),
    GAZER("Blinkrot, the Hundred-Eyed", null, null, Price.FREE, 0, 4800, 24, 3, 4, 26, .08, 9),
    SLUDGE("Slopgob, the Mud Titan", null, null, Price.FREE, 0, 16_800, 30, 3, 0, 34, .06, 9),
    /** More animals from eggs. {@link Knacks} has what only each of them can do. */
    TAME_RAVEN("Raven", null, null, Price.FREE, 0, 45, 5, 0, 0, 12, .22, 10),
    TAME_BADGER("Badger", null, null, Price.FREE, 0, 80, 6, 1, 0, 18, .14, 6),
    TAME_OWL("Owl", null, null, Price.FREE, 0, 50, 6, 0, 0, 14, .2, 10),
    TAME_BOAR("Boar", null, null, Price.FREE, 0, 95, 8, 0, 0, 20, .15, 6),
    TAME_LYNX("Lynx", null, null, Price.FREE, 0, 90, 10, 0, 0, 15, .18, 11),
    TORTOISE("Tortoise", null, null, Price.FREE, 0, 220, 5, 3, 0, 30, .12, 5),
    WART_TOAD("Warty Toad", null, null, Price.FREE, 0, 110, 7, 0, 0, 22, .13, 6),
    TAME_RAM("Ram", null, null, Price.FREE, 0, 120, 9, 1, 0, 22, .16, 7),
    MOSS_GOLEM("Moss Golem", null, null, Price.FREE, 0, 170, 10, 2, 0, 28, .12, 6),
    THREE_TAILS("Three-Tailed Fox", null, null, Price.FREE, 0, 100, 11, 0, 0, 15, .19, 9),
    LAND_SERPENT("Sea Serpent", null, null, Price.FREE, 0, 150, 12, 1, 0, 20, .14, 7),
    TAME_UNICORN("Unicorn", null, null, Price.FREE, 0, 130, 10, 1, 0, 18, .19, 9),
    PHOENIX("Phoenix", null, null, Price.FREE, 0, 100, 12, 0, 0, 20, .2, 11),
    GRUMBLER("Grumbler", null, null, Price.FREE, 0, 200, 11, 1, 0, 30, .13, 6),
    /** The man who explores the land, see {@link Lurker}. He has no weapon. */
    LURKER("Lurker", null, null, Price.FREE, 0, 30, 0, 0, 0, 20, .16, 14),
    /** The demons of the black tower. The emberwing throws fire, and the priest heals the others. */
    IMP("Cinder Imp", null, null, Price.FREE, 0, 48, 7, 0, 0, 14, .13, 7),
    GOREHORN("Gorehorn", null, null, Price.FREE, 0, 240, 18, 2, 0, 30, .075, 7),
    EMBERWING("Emberwing", null, null, Price.FREE, 0, 85, 12, 0, 5, 26, .13, 9),
    ASH_PRIEST("Ash Priest", null, null, Price.FREE, 0, 130, 10, 0, 4.5, 30, .08, 8),
    GNASH("Old Gnash, Lord of the Black Tower", null, null, Price.FREE, 0, 3800, 25, 3, 0, 30, .07, 9),
    /** The enemies of the story, see {@link Foes}. The house is only wax, so it stands still and does nothing. */
    WAX_THIEF("Wax Thief", null, null, Price.FREE, 0, 34, 4, 0, 0, 20, .10, 7),
    WAX_GUARD("Wax Guard", null, null, Price.FREE, 0, 70, 6, 1, 0, 22, .09, 7),
    WAX_HOUSE("Wax House", null, null, Price.FREE, 0, 150, 0, 0, 0, 20, 0, 0),
    RUSK("Captain Rusk", null, null, Price.FREE, 0, 380, 13, 1, 0, 18, .10, 7),
    DRIPSNOUT("Dripsnout, the Wax Boar", null, null, Price.FREE, 0, 820, 17, 5, 0, 19, .105, 7),
    GRABB("Grabb, the Toll Ogre", null, null, Price.FREE, 0, 1300, 21, 2, 0, 30, .075, 7),
    TALLOW("Wendric Tallow, the Candle Lord", null, null, Price.FREE, 0, 2700, 38, 2, 4, 19, .09, 8),
    LAMPBLACK("Mother Lampblack, the Great Moth", null, null, Price.FREE, 0, 2500, 23, 2, 0, 20, .13, 9),
    REGENT("The Wax Regent", null, null, Price.FREE, 0, 2350, 23, 3, 0, 20, .095, 8),
    LONG_THREAD("The Long Thread", null, null, Price.FREE, 0, 3700, 27, 3, 0, 19, .08, 8),
    TALLOW_LAST("Wendric Tallow, the Candle Lord", null, null, Price.FREE, 0, 3300, 40, 3, 4, 19, .09, 9),
    /** The friend from the story. {@link Beast} has what she does. */
    HEARTH_CAT("Hearth Cat", null, null, Price.FREE, 0, 85, 7, 0, 0, 16, .18, 9);

    public final String label;
    /** The building that trains it. Null if nobody can train it. */
    public final Structure home;
    public final Age age;
    public final Price price;
    public final int ticks;
    public final int hp;
    public final int attack;
    public final int armour;
    public final double reach;
    public final int pause;
    public final double speed;
    public final int sight;

    Kind(String label, Structure home, Age age, Price price, int ticks, int hp, int attack, int armour, double reach,
         int pause, double speed, int sight) {
        this.label = label;
        this.home = home;
        this.age = age;
        this.price = price;
        this.ticks = ticks;
        this.hp = hp;
        this.attack = attack;
        this.armour = armour;
        this.reach = reach;
        this.pause = pause;
        this.speed = speed;
        this.sight = sight;
    }

    /** It lives on the water, and it cannot go on land. */
    public boolean isShip() {
        return this == FISHING_BOAT || this == MERCHANT_SHIP || this == GALLEY || this == GALLEON || this == PIRATE;
    }

    /** Goes between the own town and a friend, and brings gold. */
    public boolean isTrader() {
        return this == CART || this == MERCHANT_SHIP;
    }

    /** Gathers things. */
    public boolean isWorker() {
        return this == VILLAGER || this == FISHING_BOAT;
    }

    /** Can be in a squad: soldiers on land, heroes and monks. */
    boolean canJoin() {
        return !isWorker() && !isTrader() && !isShip() && !isTame() && this != LURKER && !isDemon() && !isStory();
    }

    /** Only the story brings it to the map, and only the player fights it. */
    public boolean isStory() {
        return compareTo(WAX_THIEF) >= 0 && compareTo(TALLOW_LAST) <= 0;
    }

    /** He gives up and does not fall. */
    boolean givesUp() {
        return this == RUSK || this == TALLOW || this == TALLOW_LAST;
    }

    /** It lives in the village of the black tower. */
    public boolean isDemon() {
        return compareTo(IMP) >= 0 && compareTo(GNASH) <= 0;
    }

    /** An animal from an egg. It follows a hero and takes no orders. */
    public boolean isTame() {
        return compareTo(TAME_WOLF) >= 0 && compareTo(DRAKE) <= 0 || compareTo(TAME_RAVEN) >= 0 && compareTo(GRUMBLER) <= 0 || this == HEARTH_CAT;
    }

    /** A church cannot heal wood. */
    boolean isAlive() {
        return !isMachine() && !isShip() && this != CART;
    }

    public boolean isSoldier() {
        return attack > 0 && this != VILLAGER;
    }

    public boolean isRider() {
        return this == SCOUT || this == KNIGHT || this == ROYAL_KNIGHT || this == LANCER || this == CAMEL_ARCHER;
    }

    /** The soldier of only one {@link Folk}. */
    boolean isSpecial() {
        return compareTo(YEOMAN) >= 0 && compareTo(CAMEL_ARCHER) <= 0;
    }

    /** A soldier with a shield, a sword or a bow, without a horse. */
    boolean isFoot() {
        return isSoldier() && home != null && !isRider() && !isMachine() && !isShip();
    }

    boolean isMachine() {
        return this == RAM || this == CATAPULT || this == CANNON;
    }

    /** Fights on foot with its own hands, so it can stand on a tower. */
    public boolean canGuard() {
        return isFoot();
    }

    /** So many people can go on board. 0 for all except the galleon. */
    public int places() {
        return this == GALLEON ? 100 : 0;
    }

    boolean isBeast() {
        return this == WOLF || this == BOAR || this == BEAR || this == SPIDER || this == SPIDER_QUEEN || this == GREAT_BEAR || this == GHOUL || this == DRAGON || this == HYDRA || this == TOAD || this == GULPMAW || this == DRIPSNOUT || this == LAMPBLACK;
    }

    /** Looks for enemies without an order. A ram is only for buildings. */
    boolean isAlert() {
        return isSoldier() && this != RAM;
    }

    /** Spears are for animals and riders. */
    int bonusAgainst(Kind enemy) {
        if (enemy == WAX_HOUSE) return bonusAgainstWalls();
        boolean isTarget = enemy.isRider() || enemy.isBeast();
        return !isTarget ? 0 : this == SPEARMAN ? 10 : this == YEOMAN ? 6 : this == HALBERDIER ? 20 : 0;
    }

    /** Arrows are bad against walls, but not the weapons of a machine or a ship. */
    boolean isHeavy() {
        return isMachine() || isShip();
    }

    /** More damage to a building. */
    int bonusAgainstWalls() {
        return this == HAMMERER ? 8 : this == REAVER ? 20 : this == RAM ? 45 : this == CATAPULT ? 25 : this == CANNON || this == GALLEON ? 45 : 0;
    }

    /** What a hero learns when this unit falls. */
    int lesson() {
        return switch (this) {
            case DEER -> 0;
            case WOLF, BOAR -> 8;
            case BANDIT, BANDIT_ARCHER, SKELETON, SKELETON_ARCHER, GHOUL, IMP, WAX_THIEF, WAX_GUARD -> 14;
            case BEAR, SPIDER, PIRATE, TOAD, EMBERWING, ASH_PRIEST -> 20;
            case TROLL, OGRE, GOREHORN -> 45;
            case REAVER, CYCLOPS -> 90;
            case TAME_WOLF, TAME_BEAR, FALCON, WHITE_STAG, GRIFFIN, DRAKE -> 30;
            case TAME_RAVEN, TAME_BADGER, TAME_OWL, TAME_BOAR, TAME_LYNX, TORTOISE, WART_TOAD, TAME_RAM, MOSS_GOLEM, THREE_TAILS, LAND_SERPENT, TAME_UNICORN, PHOENIX, GRUMBLER, HEARTH_CAT -> 30;
            case GREAT_BEAR, SPIDER_QUEEN, BANDIT_QUEEN, BONE_KING, STONE_GIANT, DRAGON, GULPMAW, OGRE_KING, GAZER, RUSK, DRIPSNOUT, GRABB, TALLOW, LAMPBLACK, REGENT, LONG_THREAD, TALLOW_LAST -> 150;
            case TREANT, HYDRA, COLOSSUS, SLUDGE, GNASH -> 500;
            case HERO -> 80;
            default -> price.sum() / 6;
        };
    }

    /** The gold that a town gets for this enemy. A boss has its own loot. */
    int bounty() {
        return switch (this) {
            case WOLF, BOAR, GHOUL -> 5;
            case BANDIT, BANDIT_ARCHER, SKELETON, SKELETON_ARCHER, IMP, WAX_THIEF, WAX_GUARD -> 8;
            case BEAR, SPIDER, TOAD, EMBERWING, ASH_PRIEST -> 12;
            case TROLL, OGRE, GOREHORN -> 30;
            case PIRATE -> 40;
            case REAVER, CYCLOPS -> 60;
            default -> 0;
        };
    }
}
