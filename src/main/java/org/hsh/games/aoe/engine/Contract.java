package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** A job with a time limit and a reward. {@code resource} is only for the GATHER kind, otherwise null. */
public record Contract(Kind kind, ResourceType resource, int amount, Cost reward) implements Serializable {
    public enum Kind { GATHER, BUILD, TRAIN, SPY, SELL, SEIZE, RAID }

    public String goal() {
        return switch (kind) {
            case GATHER -> "Gather " + amount + " " + resource.label;
            case BUILD -> "Finish " + amount + " constructions";
            case TRAIN -> "Train " + amount + " units";
            case SPY -> "Do " + amount + (amount == 1 ? " spy mission" : " spy missions");
            case SELL -> "Sell goods worth " + amount;
            case SEIZE -> "Take " + amount + (amount == 1 ? " district" : " districts");
            case RAID -> "Win " + amount + (amount == 1 ? " raid" : " raids");
        };
    }

    /** The counter that this contract looks at. It only grows. */
    int counter(Faction f) {
        Stats stats = f.stats();
        return switch (kind) {
            case GATHER -> stats.gathered(resource);
            case BUILD -> stats.built;
            case TRAIN -> stats.trained;
            case SPY -> stats.spySuccesses;
            case SELL -> stats.tradedValue;
            case SEIZE -> stats.districtsTaken;
            case RAID -> stats.raidsWon;
        };
    }
}
