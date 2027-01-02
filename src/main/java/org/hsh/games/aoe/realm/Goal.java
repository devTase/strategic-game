package org.hsh.games.aoe.realm;

import java.util.List;
import java.util.function.Predicate;

/** The next step for the player. They come one after the other, and each one gives some gems. */
public enum Goal {
    BERRIES("Send villagers to the berries", 2),
    TREES("Send villagers to the trees", 2),
    VILLAGERS("Train villagers", 6),
    HOUSE("Build a house", 1),
    LUMBER_CAMP("Build a lumber camp next to a forest", 1),
    MILL("Build a mill next to the berries", 1),
    PEOPLE("Train more villagers", 12),
    /** Old saves that are later than this continue here, because the first version had no heroes. */
    HALL("Build a hall of heroes", 1),
    HERO("Call your hero to the map", 1),
    CHEST("Walk to a treasure chest with your hero", 1),
    BARRACKS("Build a barracks", 1),
    MINING_CAMP("Build a mining camp next to the gold", 1),
    FARMS("Build farms", 3),
    SOLDIERS("Train soldiers", 5),
    /** Saves from before the squads continue here in the same way. */
    SQUAD("Put a hero and 4 soldiers in one squad", 1),
    MISSION("Send a squad on a mission", 1),
    FEUDAL("Advance to the Feudal Age", 1),
    RANGE("Build an archery range", 1),
    ARMY("Have an army", 12),
    CAMP("Destroy bandit tents", 3),
    GUILDS("Advance to the Age of Guilds", 1),
    BLACKSMITH("Build a blacksmith", 1),
    CRAFT("Improve something at the blacksmith", 1),
    CASTLES("Advance to the Age of Castles", 1),
    CASTLE("Build a castle", 1),
    CHESTS("Open chests", 6),
    FAITH("Advance to the Age of Faith", 1),
    CHURCH("Build a church", 1),
    KNIGHTS("Advance to the Age of Knights", 1),
    WORKSHOP("Build a siege workshop", 1),
    CROWN("Advance to the Age of the Crown", 1),
    STEEL("Advance to the Age of Steel", 1),
    POWDER("Advance to the Age of Powder", 1),
    GOLDEN("Advance to the Golden Age", 1),
    MONUMENT("Build the monument", 1),
    RIVALS("Destroy the town centers of your rivals", 0);

    static final int GEMS = 2;
    /** A world has many more towns than this. */
    private static final int MOST_RIVALS = 5;

    public final String label;
    private final int amount;

    Goal(String label, int amount) {
        this.label = label;
        this.amount = amount;
    }

    /** 0 if this game does not have this goal. */
    int amount(Realm realm) {
        return this == RIVALS ? Math.min(realm.lords.size() - 1, MOST_RIVALS) : amount;
    }

    int done(Realm realm, Lord lord) {
        return switch (this) {
            case BERRIES -> units(realm, lord, u -> u.job != 0 && u.jobGrowth == Growth.BERRIES);
            case TREES -> units(realm, lord, u -> u.job != 0 && u.jobGrowth == Growth.TREE);
            case VILLAGERS, PEOPLE -> units(realm, lord, u -> u.kind == Kind.VILLAGER);
            case HOUSE -> ready(realm, lord, Structure.HOUSE);
            case LUMBER_CAMP -> ready(realm, lord, Structure.LUMBER_CAMP);
            case MILL -> ready(realm, lord, Structure.MILL);
            case HALL -> ready(realm, lord, Structure.HERO_HALL);
            case HERO -> units(realm, lord, u -> u.kind == Kind.HERO);
            case CHEST, CHESTS -> lord.chests;
            case BARRACKS -> ready(realm, lord, Structure.BARRACKS);
            case MINING_CAMP -> ready(realm, lord, Structure.MINING_CAMP);
            case FARMS -> ready(realm, lord, Structure.FARM);
            case SQUAD -> lord.squads.stream().anyMatch(s -> isLed(realm.quests.units(lord, s.number)) || s.journey != null) ? 1 : 0;
            case MISSION -> lord.missions;
            case RANGE -> ready(realm, lord, Structure.ARCHERY_RANGE);
            case SOLDIERS, ARMY -> lord.quarters.total() + away(lord) + realm.voyages.aboard(lord.id).size() + realm.guards(lord.id) + units(realm, lord, u -> u.kind.isSoldier() && u.kind != Kind.SCOUT && !u.kind.isTame());
            case FEUDAL, GUILDS, CASTLES, FAITH, KNIGHTS, CROWN, STEEL, POWDER, GOLDEN -> lord.age.compareTo(Age.valueOf(name())) >= 0 ? 1 : 0;
            case CAMP -> realm.sites.values().stream().noneMatch(s -> s.structure == Structure.TENT) ? amount : lord.tents;
            case BLACKSMITH -> ready(realm, lord, Structure.BLACKSMITH);
            case CRAFT -> lord.craftLevels();
            case CASTLE -> ready(realm, lord, Structure.CASTLE);
            case CHURCH -> ready(realm, lord, Structure.CHURCH);
            case WORKSHOP -> ready(realm, lord, Structure.SIEGE_WORKSHOP);
            case MONUMENT -> ready(realm, lord, Structure.MONUMENT);
            case RIVALS -> realm.lords.size() - 1 - realm.rivalsLeft(lord);
        };
    }

    /** One time each second: the player reaches one goal after the other. */
    static void check(Realm realm, Lord lord) {
        Goal[] goals = values();
        if (lord.goal >= goals.length || goals[lord.goal].done(realm, lord) < goals[lord.goal].amount(realm)) return;
        lord.goal++;
        lord.gems += GEMS;
        // Without rivals there is nothing after the monument.
        if (lord.goal < goals.length && goals[lord.goal].amount(realm) == 0) lord.goal++;
        if (lord.goal == goals.length) lord.tell(Notice.Tone.GOOD, "The valley is yours.", -1, -1);
    }

    /** Soldiers on a mission still belong to the army. */
    private static int away(Lord lord) {
        return lord.squads.stream().filter(s -> s.journey != null).mapToInt(s -> s.journey.people().size()).sum();
    }

    private static boolean isLed(List<Unit> units) {
        return units.size() > 4 && Quests.leader(units) != null;
    }

    private static int units(Realm realm, Lord lord, Predicate<Unit> isWanted) {
        return (int) realm.census.units(lord.id).stream().filter(u -> u.owner == lord.id).filter(isWanted).count();
    }

    private static int ready(Realm realm, Lord lord, Structure structure) {
        return (int) realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == structure).count();
    }
}
