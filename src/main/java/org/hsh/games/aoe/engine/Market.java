package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Random;

/** The black market. One price for all players: each trade moves it, and it slowly returns to normal. */
public final class Market implements Serializable {
    private static final long serialVersionUID = -4583911819783699495L;

    private static final int HISTORY = 60;
    private static final int SAMPLE_TICKS = 10;
    private static final double DEPTH = 40_000;

    private final EnumMap<ResourceType, Double> demand = new EnumMap<>(ResourceType.class);
    private final EnumMap<ResourceType, Deque<Double>> history = new EnumMap<>(ResourceType.class);

    Market() {
        for (ResourceType type : ResourceType.values()) {
            demand.put(type, 1.0);
            history.put(type, new ArrayDeque<>(List.of((double) type.baseValue)));
        }
    }

    public double price(ResourceType type) {
        return type.baseValue * demand.get(type);
    }

    /** Price change against the normal price: 0.10 is +10%. */
    public double trend(ResourceType type) {
        return demand.get(type) - 1;
    }

    public List<Double> history(ResourceType type) {
        return new ArrayList<>(history.get(type));
    }

    /** How much of {@code buy} a player gets now. */
    public int quote(ResourceType sell, int amount, ResourceType buy, double fee) {
        return (int) Math.floor(amount * price(sell) * (1 - fee) / price(buy));
    }

    /** @param wealth how rich the player is. A trade that is normal for that player moves the price a normal amount. */
    void record(ResourceType sell, int amount, ResourceType buy, int received, double wealth) {
        shift(sell, -amount * sell.baseValue / DEPTH / wealth);
        shift(buy, received * buy.baseValue / DEPTH / wealth);
    }

    void shift(ResourceType type, double change) {
        demand.compute(type, (t, now) -> Math.clamp(now * (1 + change), 0.4, 2.5));
    }

    void advance(int tick, Random random) {
        for (ResourceType type : ResourceType.values()) {
            double now = demand.get(type);
            double noise = (random.nextDouble() - 0.5) * 0.008;
            demand.put(type, Math.clamp(now + (1 - now) * 0.004 + noise, 0.4, 2.5));
            if (tick % SAMPLE_TICKS == 0) {
                Deque<Double> prices = history.get(type);
                prices.addLast(price(type));
                if (prices.size() > HISTORY) prices.removeFirst();
            }
        }
    }
}
