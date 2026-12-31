package org.hsh.games.aoe.realm;

import java.util.List;

/**
 * The tree of the university. Each step adds {@code part} to the number in the text, where # is its place. A later
 * research needs {@link #NEEDED} steps of the ones before it, and the large one at the end of a branch needs all of their steps.
 * Saves keep the steps by their place in this list, so a new research goes to the end.
 */
public enum Research {
    // --- War
    DRILL_BOOKS(Branch.WAR, "Drill Books", "Soldiers are trained #% faster", 4, 5, Age.FEUDAL, new Price(100, 0, 60, 0), 60),
    FOOTWORK(Branch.WAR, "Shield Wall Drills", "Foot soldiers hit #% harder hand to hand", 3, 5, Age.FEUDAL, new Price(150, 0, 80, 0), 120, DRILL_BOOKS),
    LONG_RANGES(Branch.WAR, "Shooting Ranges", "Archers and gunners hit #% harder", 3, 5, Age.FEUDAL, new Price(0, 150, 80, 0), 120, DRILL_BOOKS),
    GUNNERY(Branch.WAR, "Tower Watch", "Towers, castles and town centers shoot #% harder", 4, 5, Age.FEUDAL, new Price(0, 100, 60, 80), 120, DRILL_BOOKS),
    MEDICINE(Branch.WAR, "Field Medicine", "Healers give # more health each second", 1, 2, Age.GUILDS, new Price(200, 0, 120, 0), 180, DRILL_BOOKS),
    SADDLES(Branch.WAR, "War Saddles", "Riders hit #% harder", 3, 5, Age.GUILDS, new Price(220, 0, 130, 0), 180, FOOTWORK),
    WAR_CHEST(Branch.WAR, "War Chest", "Enemies on the map leave #% more gold", 10, 4, Age.GUILDS, new Price(120, 120, 100, 0), 180, LONG_RANGES),
    SIEGE_CRAFT(Branch.WAR, "Siege Craft", "Blows and siege shots do #% more damage to buildings", 4, 5, Age.CASTLES, new Price(0, 260, 120, 80), 240, GUNNERY),
    REPAIR_CREWS(Branch.WAR, "Repair Crews", "Villagers repair #% faster", 10, 4, Age.CASTLES, new Price(100, 180, 0, 100), 180, MEDICINE),
    CHAIN_OF_COMMAND(Branch.WAR, "Chain of Command", "A hero makes the soldiers of the squad hit #% harder", 2, 5, Age.FAITH, new Price(350, 0, 250, 0), 300, SADDLES),
    MONSTER_LORE(Branch.WAR, "Monster Lore", "Your people hit bandits, monsters and bosses #% harder", 3, 5, Age.FAITH, new Price(250, 150, 200, 0), 300, WAR_CHEST),
    NAVAL_GUNS(Branch.WAR, "Ship Guns", "Warships hit #% harder", 4, 5, Age.KNIGHTS, new Price(0, 400, 250, 0), 300, SIEGE_CRAFT, REPAIR_CREWS),
    PLATE(Branch.WAR, "Fitted Plate", "Soldiers have # more armour", 1, 2, Age.CROWN, new Price(600, 0, 700, 0), 600, CHAIN_OF_COMMAND, MONSTER_LORE),
    ART_OF_WAR(Branch.WAR, "The Art of War", "All soldiers hit #% harder", 10, 1, Age.POWDER, new Price(4000, 1500, 4000, 1000), 2700, PLATE, NAVAL_GUNS),
    // --- Farming
    CROP_ROTATION(Branch.FARMING, "Crop Rotation", "Farmers work #% faster", 3, 5, Age.FEUDAL, new Price(60, 100, 0, 0), 60),
    FORESTRY(Branch.FARMING, "Forestry", "Villagers cut wood #% faster", 3, 5, Age.FEUDAL, new Price(150, 60, 0, 0), 120, CROP_ROTATION),
    HUNTING_LORE(Branch.FARMING, "Hunting Lore", "Villagers gather berries and meat #% faster", 5, 4, Age.FEUDAL, new Price(120, 80, 0, 0), 90, CROP_ROTATION),
    NURSERIES(Branch.FARMING, "Nurseries", "Villagers are trained #% faster", 4, 5, Age.FEUDAL, new Price(200, 60, 0, 0), 120, CROP_ROTATION),
    WIDE_NETS(Branch.FARMING, "Wide Nets", "Fishing boats catch #% more fish", 5, 4, Age.FEUDAL, new Price(60, 180, 0, 0), 120, CROP_ROTATION),
    STRONG_BACKS(Branch.FARMING, "Strong Backs", "Villagers and fishing boats carry # more", 1, 4, Age.GUILDS, new Price(220, 120, 60, 0), 240, FORESTRY),
    PITCHFORKS(Branch.FARMING, "Pitchforks", "Villagers hit #% harder", 25, 4, Age.GUILDS, new Price(120, 150, 40, 0), 150, HUNTING_LORE),
    VILLAGE_PLANS(Branch.FARMING, "Village Plans", "Your town has room for # more people", 3, 4, Age.CASTLES, new Price(300, 250, 80, 0), 300, NURSERIES),
    IRRIGATION(Branch.FARMING, "Irrigation", "Farms give #% more in the summer", 5, 4, Age.CASTLES, new Price(100, 260, 0, 100), 240, WIDE_NETS),
    FOOTPATHS(Branch.FARMING, "Footpaths", "Villagers walk #% faster", 3, 4, Age.FAITH, new Price(300, 200, 0, 150), 300, STRONG_BACKS, PITCHFORKS),
    GREENHOUSES(Branch.FARMING, "Greenhouses", "Farms give #% of their food in the winter", 6, 5, Age.KNIGHTS, new Price(200, 400, 150, 100), 360, VILLAGE_PLANS, IRRIGATION),
    ORCHARDS(Branch.FARMING, "Orchards", "# food comes to your town each minute", 20, 5, Age.CROWN, new Price(300, 600, 250, 0), 420, FOOTPATHS, GREENHOUSES),
    LAND_OF_PLENTY(Branch.FARMING, "Land of Plenty", "Your people gather food and wood #% faster", 10, 1, Age.POWDER, new Price(5000, 4000, 1500, 0), 2700, ORCHARDS),
    // --- Economy
    DEEP_SHAFTS(Branch.ECONOMY, "Deep Shafts", "Villagers mine gold #% faster", 3, 5, Age.FEUDAL, new Price(120, 80, 0, 0), 60),
    QUARRY_WEDGES(Branch.ECONOMY, "Quarry Wedges", "Villagers mine stone #% faster", 3, 5, Age.FEUDAL, new Price(140, 100, 0, 0), 120, DEEP_SHAFTS),
    CRANES(Branch.ECONOMY, "Cranes", "Villagers build #% faster", 4, 5, Age.FEUDAL, new Price(100, 180, 0, 0), 120, DEEP_SHAFTS),
    LEDGERS(Branch.ECONOMY, "Ledgers", "The prices on the market are #% better for you", 3, 5, Age.FEUDAL, new Price(150, 0, 80, 0), 120, DEEP_SHAFTS),
    LIBRARIES(Branch.ECONOMY, "Libraries", "Each research is ready #% faster", 5, 4, Age.GUILDS, new Price(150, 150, 120, 0), 180, DEEP_SHAFTS),
    HOT_FORGES(Branch.ECONOMY, "Hot Forges", "The crafts of the blacksmith are ready #% faster", 5, 4, Age.GUILDS, new Price(200, 120, 80, 0), 180, QUARRY_WEDGES),
    MASTER_MASONS(Branch.ECONOMY, "Master Masons", "New levels of buildings are ready #% faster", 4, 5, Age.GUILDS, new Price(150, 200, 0, 80), 180, CRANES),
    TRADE_ROUTES(Branch.ECONOMY, "Trade Routes", "Your traders bring #% more gold", 5, 5, Age.GUILDS, new Price(100, 220, 120, 0), 240, LEDGERS),
    COURT_SCHOLARS(Branch.ECONOMY, "Court Scholars", "The next age is ready #% faster", 5, 4, Age.CASTLES, new Price(350, 0, 200, 0), 240, LIBRARIES),
    SHIPYARDS(Branch.ECONOMY, "Shipyards", "Ships, carts and siege machines are ready #% faster", 4, 5, Age.CASTLES, new Price(120, 350, 100, 0), 240, HOT_FORGES, MASTER_MASONS),
    HAGGLING(Branch.ECONOMY, "Haggling", "The merchant asks for #% less gold", 4, 5, Age.FAITH, new Price(200, 0, 300, 0), 300, TRADE_ROUTES),
    PATRONS(Branch.ECONOMY, "Patrons of Art", "Visitors of the museum pay #% more", 10, 4, Age.FAITH, new Price(200, 200, 200, 50), 300, COURT_SCHOLARS),
    TREASURY(Branch.ECONOMY, "Royal Treasury", "# gold comes to your town each minute", 15, 5, Age.KNIGHTS, new Price(500, 300, 300, 100), 420, SHIPYARDS),
    NIGHT_CLERKS(Branch.ECONOMY, "Night Clerks", "Your town makes #% more while you are away", 10, 5, Age.CROWN, new Price(500, 200, 400, 0), 420, HAGGLING, PATRONS),
    GILDED_AGE(Branch.ECONOMY, "The Gilded Age", "Villagers mine gold and stone #% faster", 10, 1, Age.POWDER, new Price(5000, 2000, 3000, 1000), 2700, TREASURY, NIGHT_CLERKS),
    // --- Discovery
    HERO_TALES(Branch.DISCOVERY, "Tales by the Fire", "Heroes learn #% more", 5, 5, Age.FEUDAL, new Price(120, 0, 60, 0), 60),
    SPARRING(Branch.DISCOVERY, "Sparring Yard", "Heroes hit #% harder", 2, 5, Age.FEUDAL, new Price(180, 60, 60, 0), 120, HERO_TALES),
    ROAD_MAPS(Branch.DISCOVERY, "Road Maps", "Missions are over #% faster", 5, 4, Age.FEUDAL, new Price(120, 80, 80, 0), 120, HERO_TALES),
    SPYGLASS(Branch.DISCOVERY, "Spyglass", "Your people see # tiles farther", 1, 3, Age.FEUDAL, new Price(100, 60, 120, 0), 180, HERO_TALES),
    TORCHES(Branch.DISCOVERY, "Torches and Ropes", "Your group hits #% harder in a dungeon", 3, 5, Age.FEUDAL, new Price(150, 150, 40, 0), 120, HERO_TALES),
    HOT_BATHS(Branch.DISCOVERY, "Hot Baths", "Heroes who fell are ready #% faster", 5, 5, Age.GUILDS, new Price(200, 150, 60, 80), 180, SPARRING),
    SQUAD_TACTICS(Branch.DISCOVERY, "Scouting Reports", "Your squads are #% stronger on missions", 3, 5, Age.GUILDS, new Price(250, 0, 150, 0), 180, ROAD_MAPS),
    NEW_SAILS(Branch.DISCOVERY, "New Sails", "Ships are #% faster", 4, 4, Age.GUILDS, new Price(60, 300, 80, 0), 180, SPYGLASS),
    LOCKPICKS(Branch.DISCOVERY, "Lockpicks", "The rooms of a dungeon have #% more treasure", 5, 5, Age.GUILDS, new Price(150, 80, 200, 0), 180, TORCHES),
    PACK_MULES(Branch.DISCOVERY, "Pack Mules", "New missions pay #% more", 5, 5, Age.FAITH, new Price(350, 150, 150, 0), 300, SQUAD_TACTICS),
    MARCHING_SONGS(Branch.DISCOVERY, "Marching Songs", "Soldiers and heroes walk #% faster", 2, 5, Age.CASTLES, new Price(400, 0, 200, 0), 300, NEW_SAILS),
    TREASURE_LORE(Branch.DISCOVERY, "Treasure Lore", "Chests have #% more gold", 10, 4, Age.CASTLES, new Price(150, 100, 250, 0), 240, LOCKPICKS),
    FOCUS(Branch.DISCOVERY, "Meditation", "Heroes can use their powers again #% faster", 4, 5, Age.KNIGHTS, new Price(500, 0, 400, 0), 420, HOT_BATHS, PACK_MULES),
    WARM_NESTS(Branch.DISCOVERY, "Warm Nests", "New eggs hatch #% faster", 5, 5, Age.KNIGHTS, new Price(450, 300, 150, 0), 360, MARCHING_SONGS, TREASURE_LORE),
    AGE_OF_LEGENDS(Branch.DISCOVERY, "Age of Legends", "Heroes hit #% harder", 15, 1, Age.POWDER, new Price(5000, 0, 5000, 0), 2700, FOCUS, WARM_NESTS);

    /** Steps of a research that open the next one. */
    public static final int NEEDED = 2;
    /** Each step costs and takes this part of the first one more. */
    private static final double GROWTH = .6;

    public final Branch branch;
    public final String label;
    final String text;
    public final int part;
    public final int steps;
    public final Age age;
    private final Price price;
    private final int seconds;
    public final List<Research> needs;

    Research(Branch branch, String label, String text, int part, int steps, Age age, Price price, int seconds, Research... needs) {
        this.branch = branch;
        this.label = label;
        this.text = text;
        this.part = part;
        this.steps = steps;
        this.age = age;
        this.price = price;
        this.seconds = seconds;
        this.needs = List.of(needs);
    }

    /** The first step is 1. */
    Price price(int step) {
        return price.scaled(1 + GROWTH * (step - 1));
    }

    /** The time of a step without any help. */
    int ticks(int step) {
        return (int) Math.round(seconds * Realm.TICKS_PER_SECOND * (1 + GROWTH * (step - 1)));
    }

    /** The large research at the end of a branch. */
    boolean isLast() {
        return steps == 1;
    }

    /** The steps of the one before that this research needs. */
    int needed(Research before) {
        return isLast() ? before.steps : Math.min(NEEDED, before.steps);
    }

    /** What the town has after so many steps. */
    String effect(int step) {
        return text.replace("#", String.valueOf(part * step));
    }
}
