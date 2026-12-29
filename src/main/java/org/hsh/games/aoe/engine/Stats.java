package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.EnumMap;

/** Counters of one faction. The achievements read them. */
public final class Stats implements Serializable {
    private static final long serialVersionUID = -5253597430860216018L;

    private final EnumMap<ResourceType, Integer> gathered = new EnumMap<>(ResourceType.class);
    int built;
    int raidsWon;
    int raidsLost;
    int raidsRepelled;
    int raidsSuffered;
    int spySuccesses;
    int operativesLost;
    int tradedValue;
    int districtsHeld;
    int districtsTaken;
    int trained;
    int contracts;
    int programs;
    int strikesRepelled;
    int stagesWon;
    int heroLevels;
    int cachesOpened;
    int expeditions;
    int marches;
    int bossDamage;

    void addGathered(ResourceType type, int amount) {
        gathered.merge(type, amount, Integer::sum);
    }

    public int gathered(ResourceType type) {
        return gathered.getOrDefault(type, 0);
    }

    public int built() {
        return built;
    }

    public int raidsWon() {
        return raidsWon;
    }

    public int raidsLost() {
        return raidsLost;
    }

    public int raidsRepelled() {
        return raidsRepelled;
    }

    public int raidsSuffered() {
        return raidsSuffered;
    }

    public int spySuccesses() {
        return spySuccesses;
    }

    public int operativesLost() {
        return operativesLost;
    }

    public int contracts() {
        return contracts;
    }

    public int tradedValue() {
        return tradedValue;
    }
}
