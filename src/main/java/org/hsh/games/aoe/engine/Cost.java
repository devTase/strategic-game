package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;

/** An immutable amount of resources. All prices are values, so no player can change the price of another. */
public final class Cost implements Serializable {
    private static final long serialVersionUID = -6698076217107105066L;

    public static final Cost FREE = new Cost(new EnumMap<>(ResourceType.class));

    private final EnumMap<ResourceType, Integer> amounts;

    private Cost(EnumMap<ResourceType, Integer> amounts) {
        this.amounts = amounts;
    }

    public static Cost of(ResourceType type, int amount) {
        return FREE.and(type, amount);
    }

    public Cost and(ResourceType type, int amount) {
        EnumMap<ResourceType, Integer> copy = new EnumMap<>(amounts);
        copy.merge(type, amount, Integer::sum);
        return new Cost(copy);
    }

    public Cost times(double factor) {
        EnumMap<ResourceType, Integer> copy = new EnumMap<>(ResourceType.class);
        amounts.forEach((type, amount) -> copy.put(type, (int) Math.ceil(amount * factor)));
        return new Cost(copy);
    }

    public Map<ResourceType, Integer> amounts() {
        return Collections.unmodifiableMap(amounts);
    }

    public int get(ResourceType type) {
        return amounts.getOrDefault(type, 0);
    }

    /** Market value at base prices. */
    public int value() {
        return amounts.entrySet().stream().mapToInt(e -> e.getKey().baseValue * e.getValue()).sum();
    }

    @Override
    public String toString() {
        return amounts.isEmpty() ? "free" : amounts.entrySet().stream()
                .map(e -> e.getValue() + " " + e.getKey().code)
                .collect(Collectors.joining(" "));
    }
}
