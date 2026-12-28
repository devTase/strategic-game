package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.Map;

/** What a successful spy saw. It is a copy: it gets old. */
public record Intel(int tick, double defence, Map<UnitType, Integer> unitsHome,
                    Map<ResourceType, Integer> stock) implements Serializable {

    public int lootValue(int safeStock) {
        return stock.entrySet().stream()
                .mapToInt(e -> Math.max(0, e.getValue() - safeStock) * e.getKey().baseValue / 3).sum();
    }
}
