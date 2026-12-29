package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.List;

/** A goal for one day. It has no other time limit. {@code start} is the value of the counter at the begin of the day. */
public record Quest(Kind kind, ResourceType resource, int amount, int start, List<Prize> prizes, boolean claimed) implements Serializable {
    public enum Kind { GATHER, BUILD, TRAIN, STAGE, HERO_LEVEL, OPEN, EXPEDITION, MARCH }

    public String goal() {
        return switch (kind) {
            case GATHER -> "Gather " + amount + " " + resource.label;
            case BUILD -> "Finish " + amount + (amount == 1 ? " construction" : " constructions");
            case TRAIN -> "Train " + amount + " units";
            case STAGE -> "Win " + amount + (amount == 1 ? " mission" : " missions");
            case HERO_LEVEL -> "Raise heroes by " + amount + " levels";
            case OPEN -> "Open " + amount + " caches";
            case EXPEDITION -> "Send " + amount + (amount == 1 ? " expedition" : " expeditions");
            case MARCH -> "Send a squad to a district, a rival or the boss";
        };
    }

    static int counter(Kind kind, ResourceType resource, Faction f) {
        Stats stats = f.stats();
        return switch (kind) {
            case GATHER -> stats.gathered(resource);
            case BUILD -> stats.built;
            case TRAIN -> stats.trained;
            case STAGE -> stats.stagesWon;
            case HERO_LEVEL -> stats.heroLevels;
            case OPEN -> stats.cachesOpened;
            case EXPEDITION -> stats.expeditions;
            case MARCH -> stats.marches;
        };
    }

    public int progress(Faction f) {
        return Math.min(amount, counter(kind, resource, f) - start);
    }

    Quest asClaimed() {
        return new Quest(kind, resource, amount, start, prizes, true);
    }
}
