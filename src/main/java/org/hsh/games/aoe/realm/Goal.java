package org.hsh.games.aoe.realm;

/** The next step for a new player. They come one after the other. */
public enum Goal {
    BERRIES("Send villagers to the berries", 2),
    TREES("Send villagers to the trees", 2),
    VILLAGERS("Train villagers", 6),
    HOUSE("Build a house", 1),
    LUMBER_CAMP("Build a lumber camp next to a forest", 1),
    MILL("Build a mill next to the berries", 1),
    PEOPLE("Train more villagers", 12),
    BARRACKS("Build a barracks", 1),
    MINING_CAMP("Build a mining camp next to the gold", 1),
    FARMS("Build farms", 3),
    SOLDIERS("Train soldiers", 5),
    FEUDAL("Advance to the Feudal Age", 1),
    RANGE("Build an archery range", 1),
    ARMY("Have an army", 12),
    CAMP("Destroy bandit tents", 3),
    RIVALS("Destroy the town centers of your rivals", 0);

    public final String label;
    private final int amount;

    Goal(String label, int amount) {
        this.label = label;
        this.amount = amount;
    }

    /** 0 if this game does not have this goal. */
    int amount(Realm realm) {
        return this == RIVALS ? realm.lords.size() - 1 : amount;
    }

    int done(Realm realm, Lord lord) {
        return switch (this) {
            case BERRIES -> gatherers(realm, lord, Growth.BERRIES);
            case TREES -> gatherers(realm, lord, Growth.TREE);
            case VILLAGERS, PEOPLE -> (int) realm.units.values().stream().filter(u -> u.owner == lord.id && u.kind == Kind.VILLAGER).count();
            case HOUSE -> ready(realm, lord, Structure.HOUSE);
            case LUMBER_CAMP -> ready(realm, lord, Structure.LUMBER_CAMP);
            case MILL -> ready(realm, lord, Structure.MILL);
            case BARRACKS -> ready(realm, lord, Structure.BARRACKS);
            case MINING_CAMP -> ready(realm, lord, Structure.MINING_CAMP);
            case FARMS -> ready(realm, lord, Structure.FARM);
            case RANGE -> ready(realm, lord, Structure.ARCHERY_RANGE);
            case SOLDIERS, ARMY -> (int) realm.units.values().stream().filter(u -> u.owner == lord.id && u.kind.isSoldier() && u.kind != Kind.SCOUT).count();
            case FEUDAL -> lord.age.ordinal();
            case CAMP -> realm.sites.values().stream().noneMatch(s -> s.structure == Structure.TENT) ? amount : lord.tents;
            case RIVALS -> realm.lords.size() - 1 - realm.rivalsLeft(lord);
        };
    }

    private static int gatherers(Realm realm, Lord lord, Growth growth) {
        return (int) realm.units.values().stream().filter(u -> u.owner == lord.id && u.job != 0 && u.jobGrowth == growth).count();
    }

    private static int ready(Realm realm, Lord lord, Structure structure) {
        return (int) realm.sites.values().stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == structure).count();
    }
}
