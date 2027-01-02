package org.hsh.games.aoe.realm;

import java.util.EnumSet;
import java.util.Set;

/** All buildings. {@code size} is the length of one side in tiles, and {@code work} the ticks that one builder needs. */
public enum Structure {
    TOWN_CENTER("Town Center", Age.FEUDAL, 4, 4000, 1500, new Price(0, 275, 0, 100), 5, 11, "Trains villagers, takes all resources"),
    HOUSE("House", Age.DARK, 2, 300, 200, new Price(0, 25, 0, 0), 5, 4, "Room for 5 people"),
    MILL("Mill", Age.DARK, 2, 400, 300, new Price(0, 100, 0, 0), 0, 5, "Takes food"),
    LUMBER_CAMP("Lumber Camp", Age.DARK, 2, 400, 300, new Price(0, 100, 0, 0), 0, 5, "Takes wood"),
    MINING_CAMP("Mining Camp", Age.DARK, 2, 400, 300, new Price(0, 100, 0, 0), 0, 5, "Takes gold and stone"),
    FARM("Farm", Age.DARK, 3, 200, 150, new Price(0, 60, 0, 0), 0, 2, "Food without end for one villager"),
    BARRACKS("Barracks", Age.DARK, 3, 800, 450, new Price(0, 175, 0, 0), 0, 6, "Trains foot soldiers"),
    ARCHERY_RANGE("Archery Range", Age.FEUDAL, 3, 800, 450, new Price(0, 175, 0, 0), 0, 6, "Trains archers"),
    STABLE("Stable", Age.FEUDAL, 3, 800, 450, new Price(0, 175, 0, 0), 0, 6, "Trains riders"),
    WATCH_TOWER("Watch Tower", Age.DARK, 1, 600, 500, new Price(0, 25, 0, 125), 0, 10, "Its guards shoot at every enemy near it"),
    HERO_HALL("Hall of Heroes", Age.DARK, 3, 900, 400, new Price(0, 150, 50, 0), 0, 6, "Home of your heroes, with chests for sale"),
    MARKET("Market", Age.GUILDS, 3, 700, 450, new Price(0, 200, 0, 0), 0, 6, "Buys and sells resources"),
    BLACKSMITH("Blacksmith", Age.GUILDS, 3, 800, 450, new Price(0, 175, 0, 0), 0, 6, "Better weapons, armour and tools"),
    CASTLE("Castle", Age.CASTLES, 4, 2800, 1800, new Price(0, 0, 0, 400), 15, 11, "Strong walls, hard arrows, room for 15 people"),
    CHURCH("Church", Age.FAITH, 3, 900, 600, new Price(0, 250, 50, 0), 0, 7, "Heals your people near it"),
    SIEGE_WORKSHOP("Siege Workshop", Age.KNIGHTS, 3, 900, 600, new Price(0, 300, 0, 0), 0, 6, "Makes machines against buildings"),
    MONUMENT("Monument", Age.GOLDEN, 4, 3200, 5000, new Price(1000, 1000, 1000, 1000), 0, 12, "Your people work and fight 10% better"),
    /** Only the bandits have it. */
    TENT("Bandit Tent", null, 2, 180, 1, Price.FREE, 0, 5, ""),
    WALL("Wall", Age.DARK, 1, 300, 30, new Price(0, 4, 0, 0), 0, 3, "Stops every enemy until it falls. It gets stronger with each new material"),
    GATE("Gate", Age.DARK, 1, 420, 120, new Price(0, 30, 0, 0), 0, 4, "Opens only for your people and your friends"),
    DOCK("Dock", Age.DARK, 3, 900, 450, new Price(0, 150, 0, 0), 0, 8, "Builds ships, takes fish. It stands at the coast of a sea"),
    /** The buildings of the {@link Folk}s. Each people has only one of them. */
    VILLAGE_GREEN("Village Green", Age.FEUDAL, 3, 800, 450, new Price(0, 150, 0, 0), 15, 6, "Room for 15 people, heals your people near it, trains Yeomen"),
    MEAD_HALL("Mead Hall", Age.FEUDAL, 3, 900, 450, new Price(0, 200, 0, 0), 0, 6, "All your soldiers are ready 20% sooner, trains Berserkers"),
    TOURNEY_GROUND("Tournament Ground", Age.FEUDAL, 3, 800, 450, new Price(0, 200, 0, 0), 0, 6, "All your riders hit 10% harder, trains Lancers"),
    GREAT_OAK("Great Oak", Age.FEUDAL, 3, 800, 450, new Price(0, 200, 0, 0), 0, 11, "All your archers hit 10% harder, trains Longbowmen"),
    DEEP_FORGE("Deep Forge", Age.FEUDAL, 3, 900, 450, new Price(0, 200, 0, 0), 0, 6, "Gives gold and stone without work, trains Hammerers"),
    CARAVANSERAI("Caravanserai", Age.FEUDAL, 3, 800, 450, new Price(0, 200, 0, 0), 0, 6, "Gives gold without work, trains Camel Archers"),
    MUSEUM("Museum", Age.FEUDAL, 3, 800, 500, new Price(0, 200, 100, 0), 0, 6, "Shows what your heroes dig up. Complete collections help your town for ever"),
    /** The defences against the red moon. */
    SPIKES("Spikes", Age.FEUDAL, 1, 60, 40, new Price(0, 12, 0, 0), 0, 2, "Hurts and slows every enemy who walks over it, until it breaks"),
    OIL_CAULDRON("Oil Cauldron", Age.FEUDAL, 1, 520, 260, new Price(0, 60, 0, 60), 0, 5, "Pours hot oil on all enemies beside it. It can stand in a wall"),
    BALLISTA("Ballista Tower", Age.CASTLES, 2, 1100, 700, new Price(0, 200, 80, 120), 0, 12, "Shoots heavy bolts very far, and needs no guards"),
    /** Only the player builds these. {@link Works} has what they do. */
    WELL("Well", Age.DARK, 1, 250, 150, new Price(0, 40, 0, 40), 0, 3, "Mends all buildings up to 8 tiles away, and a dragon cannot burn them"),
    GRANARY("Granary", Age.FEUDAL, 2, 500, 350, new Price(0, 180, 0, 0), 0, 5, "Your farms still give 40% of their food in the winter"),
    TAVERN("Tavern", Age.GUILDS, 3, 800, 450, new Price(0, 200, 50, 0), 0, 6, "Soldiers for gold, ready at once. Up to 4 of them wait at its tables"),
    LIGHTHOUSE("Lighthouse", Age.CASTLES, 2, 900, 700, new Price(0, 100, 0, 200), 0, 20, "Sees 20 tiles far, and your ships are 10% faster. It stands at the coast of a sea"),
    INFIRMARY("Infirmary", Age.FAITH, 3, 800, 500, new Price(0, 250, 100, 0), 0, 6, "35% of the soldiers who fall up to 20 tiles away come back after a minute"),
    TRAINING_YARD("Training Yard", Age.KNIGHTS, 3, 800, 500, new Price(0, 300, 150, 0), 0, 6, "Heroes who stand up to 6 tiles away learn, until they have the level of your town"),
    BEACON("Beacon", Age.CROWN, 2, 1000, 600, new Price(0, 200, 0, 250), 0, 10, "Shows every enemy up to 40 tiles away, warns you of an attack, and calls your soldiers"),
    MENAGERIE("Animal Garden", Age.STEEL, 3, 800, 600, new Price(200, 400, 250, 0), 0, 6, "Eggs hatch 50% sooner, and animals learn while their heroes are away"),
    TREASURY("Treasury", Age.POWDER, 3, 1800, 1000, new Price(0, 0, 500, 500), 0, 6, "Your gold grows by 2% each minute. It counts up to 6000 gold"),
    UNIVERSITY("University", Age.FEUDAL, 3, 1000, 600, new Price(0, 250, 150, 0), 0, 6, "Finds new knowledge that helps your town for ever"),
    /** The village of the demons. Nobody builds these, and nobody can break them. */
    BLACK_TOWER("Black Tower", null, 6, 9999, 1, Price.FREE, 0, 0, ""),
    RUIN("Ruin", null, 2, 999, 1, Price.FREE, 0, 0, "");

    public final String label;
    /** Null if a player cannot build it. */
    public final Age age;
    public final int size;
    public final int hp;
    public final int work;
    public final Price price;
    public final int room;
    public final int sight;
    public final String effect;

    Structure(String label, Age age, int size, int hp, int work, Price price, int room, int sight, String effect) {
        this.label = label;
        this.age = age;
        this.size = size;
        this.hp = hp;
        this.work = work;
        this.price = price;
        this.room = room;
        this.sight = sight;
        this.effect = effect;
    }

    /** Its material, and with it the name, the price and the strength, changes with the age of the town. */
    public boolean hasMaterial() {
        return isBarrier() || this == WATCH_TOWER;
    }

    /** Villagers build it in a line, and only the last piece is news. */
    boolean isPiece() {
        return isBarrier() || this == SPIKES;
    }

    /** A piece of a wall. Without a gap between two pieces nobody walks through. */
    public boolean isBarrier() {
        return this == WALL || this == GATE;
    }

    /** No weapon can break it. */
    boolean isEternal() {
        return this == BLACK_TOWER || this == RUIN;
    }

    public String label(Age age) {
        return hasMaterial() ? Material.of(age).label(this) : label;
    }

    public int hp(Age age) {
        return hasMaterial() ? Material.of(age).hp(this) : hp;
    }

    public Price price(Age age) {
        return hasMaterial() ? Material.of(age).price(this) : price;
    }

    /** What villagers can bring here. */
    public Set<Stuff> takes() {
        return switch (this) {
            case TOWN_CENTER -> EnumSet.allOf(Stuff.class);
            case MILL, DOCK -> EnumSet.of(Stuff.FOOD);
            case LUMBER_CAMP -> EnumSet.of(Stuff.WOOD);
            case MINING_CAMP -> EnumSet.of(Stuff.GOLD, Stuff.STONE);
            default -> EnumSet.noneOf(Stuff.class);
        };
    }

    /** Takes this much from each hit of a weapon. Cloth has none. */
    int armour() {
        return this == TENT ? 0 : this == CASTLE ? 5 : this == TOWN_CENTER ? 4 : 2;
    }

    /** Damage of the arrows of this building. 0 if it does not shoot. */
    public int arrows() {
        return this == BALLISTA ? 38 : this == OIL_CAULDRON ? 16 : this == CASTLE ? 13 : this == WATCH_TOWER ? 8 : this == TOWN_CENTER ? 7 : 0;
    }

    /** Distance in tiles from the middle of the building. */
    public double range() {
        return this == WATCH_TOWER ? 9 : this == BALLISTA ? 12 : this == OIL_CAULDRON ? 2.4 : 8;
    }

    /** Ticks between two shots. */
    int pause() {
        return this == BALLISTA ? 42 : this == OIL_CAULDRON ? 30 : 20;
    }

    /** What it does better with each level. Null for a building without levels, as a wall, which gets a new material with each age. */
    public Perk perk() {
        return switch (this) {
            case TENT, WALL, GATE, SPIKES, BLACK_TOWER, RUIN -> null;
            case TOWN_CENTER -> Perk.TOWN;
            case HOUSE -> Perk.HOME;
            case FARM -> Perk.FIELD;
            case MILL, LUMBER_CAMP, MINING_CAMP -> Perk.STORE;
            case WATCH_TOWER, CASTLE, OIL_CAULDRON, BALLISTA -> Perk.ARROWS;
            case MARKET -> Perk.TRADE;
            case HERO_HALL -> Perk.REST;
            case MUSEUM -> Perk.VISITORS;
            case MONUMENT -> Perk.GLORY;
            default -> isForPlayer() ? service() : Perk.DRILL;
        };
    }

    /** The perk of a building that only the player has. */
    private Perk service() {
        return switch (this) {
            case WELL -> Perk.MENDING;
            case GRANARY -> Perk.PANTRY;
            case TAVERN -> Perk.HIRE;
            case LIGHTHOUSE -> Perk.SAIL;
            case INFIRMARY -> Perk.CURE;
            case TRAINING_YARD -> Perk.LESSONS;
            case BEACON -> Perk.LOOKOUT;
            case MENAGERIE -> Perk.CARE;
            case UNIVERSITY -> Perk.DRILL;
            default -> Perk.INTEREST;
        };
    }

    /** Only the player can build it. */
    boolean isForPlayer() {
        return compareTo(WELL) >= 0 && compareTo(UNIVERSITY) <= 0;
    }

    /** The town of the player can have so many of them, or 0 if there is no limit. */
    int most() {
        return switch (this) {
            case TOWN_CENTER, CASTLE, MONUMENT -> 1;
            case WELL -> 4;
            case LIGHTHOUSE, BEACON -> 2;
            default -> isForPlayer() ? 1 : 0;
        };
    }

    /** Its shot hurts everybody in this distance from the target. */
    double blast() {
        return this == OIL_CAULDRON ? 1.6 : this == BALLISTA ? .8 : 0;
    }

    /** Can take the place of a piece of an own wall. */
    public boolean fitsInWall() {
        return this == GATE || this == WATCH_TOWER || this == OIL_CAULDRON;
    }

    /** Soldiers that can stand on it. Without a guard such a building does not shoot, and each guard makes it faster. */
    public int guards() {
        return this == WATCH_TOWER ? 3 : 0;
    }

    /** Soldiers that can stand on it and fight with their own weapons ({@link Garrison}). */
    public int posts() {
        return this == WALL ? 2 : this == GATE ? 4 : this == CASTLE ? 12 : 0;
    }

    /** A town needs some of the buildings of an age before the next one. Null for a building that does not count. */
    Age landmark() {
        // A tower of wood is there from the start, but only a good one counts.
        if (this == WATCH_TOWER) return Age.FEUDAL;
        return this == HOUSE || this == FARM || this == TOWN_CENTER || this == HERO_HALL || this == DOCK || isBarrier() || compareTo(VILLAGE_GREEN) >= 0 ? null : age;
    }
}
