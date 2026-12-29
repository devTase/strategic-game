package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** One thing that a player gets. {@code id} is the name of the enum value, and for equipment {@code SLOT:RARITY}. */
public record Prize(Kind kind, String id, long amount) implements Serializable {
    public enum Kind { GOODS, GOLD, DIAMONDS, TICKETS, POINTS, CACHE, BOOSTER, GEAR, HERO }

    static Prize goods(ResourceType type, long amount) {
        return new Prize(Kind.GOODS, type.name(), amount);
    }

    static Prize gold(long amount) {
        return new Prize(Kind.GOLD, "", amount);
    }

    static Prize diamonds(int amount) {
        return new Prize(Kind.DIAMONDS, "", amount);
    }

    static Prize tickets(int amount) {
        return new Prize(Kind.TICKETS, "", amount);
    }

    static Prize points(int amount) {
        return new Prize(Kind.POINTS, "", amount);
    }

    static Prize cache(Cache cache) {
        return cache(cache, 1);
    }

    static Prize cache(Cache cache, int amount) {
        return new Prize(Kind.CACHE, cache.name(), amount);
    }

    static Prize booster(Booster booster, int amount) {
        return new Prize(Kind.BOOSTER, booster.name(), amount);
    }

    static Prize gear(Slot slot, Rarity rarity) {
        return new Prize(Kind.GEAR, slot + ":" + rarity, 1);
    }

    /** @param shards 0 for a hero that is new for the player */
    static Prize hero(HeroType type, int shards) {
        return new Prize(Kind.HERO, type.name(), shards);
    }

    Slot slot() {
        return Slot.valueOf(id.substring(0, id.indexOf(':')));
    }

    public Rarity rarity() {
        return switch (kind) {
            case CACHE -> Cache.valueOf(id).rarity;
            case BOOSTER -> Booster.valueOf(id).rarity;
            case GEAR -> Rarity.valueOf(id.substring(id.indexOf(':') + 1));
            case HERO -> HeroType.valueOf(id).rarity;
            case DIAMONDS, TICKETS -> Rarity.RARE;
            default -> Rarity.COMMON;
        };
    }

    public String label() {
        return switch (kind) {
            case GOODS -> ResourceType.valueOf(id).label;
            case GOLD -> "Gold";
            case DIAMONDS -> "Diamonds";
            case TICKETS -> "Hero tickets";
            case POINTS -> "Season points";
            case CACHE -> Cache.valueOf(id).label;
            case BOOSTER -> Booster.valueOf(id).label;
            case GEAR -> slot().nameOf(rarity());
            case HERO -> HeroType.valueOf(id).label;
        };
    }
}
