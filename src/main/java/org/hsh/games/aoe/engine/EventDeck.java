package org.hsh.games.aoe.engine;

import java.io.Serializable;

/** Draws a random event from time to time. */
final class EventDeck implements Serializable {
    private static final long serialVersionUID = -6547606420368584019L;

    private static final int FIRST = 150;
    private static final int MIN_GAP = 160;
    private static final int MAX_GAP = 320;

    private WorldEvent active;
    private int endsAt;
    private int nextAt = FIRST;

    WorldEvent active() {
        return active;
    }

    int endsAt() {
        return endsAt;
    }

    void advance(World world) {
        if (active != null && world.tick() >= endsAt) {
            if (active.ticks > 1) world.say(LogEntry.Kind.EVENT, active.label + " is over.");
            active = null;
        }
        if (world.tick() < nextAt) return;
        WorldEvent[] all = WorldEvent.values();
        start(world, all[world.random.nextInt(all.length)]);
        nextAt = endsAt + (int) (world.mode.eventGap * world.random.nextInt(MIN_GAP, MAX_GAP));
    }

    void start(World world, WorldEvent event) {
        active = event;
        endsAt = world.tick() + (event.ticks > 1 ? event.ticks * world.mode.pace().event : 1);
        world.say(LogEntry.Kind.EVENT, event.label + ": " + event.effect + ".");
        switch (event) {
            case CRYPTO_FEVER -> world.market.shift(ResourceType.CRYPTO, 0.6);
            case SUPPLY_DROP -> world.factions.forEach(f -> {
                double phase = f.phase.level() * Rules.wealth(f);
                f.add(ResourceType.ENERGY, 60 * phase);
                f.add(ResourceType.DATA, 45 * phase);
                if (f.phase.level() >= 2) f.add(ResourceType.COMPONENTS, 25 * phase);
            });
            case CORP_CRACKDOWN -> {
                Faction leader = world.ranking().getFirst();
                for (ResourceType type : ResourceType.values()) leader.take(type, leader.amount(type) * (leader.isLiving() ? 0.05 : 0.15));
                world.say(LogEntry.Kind.WAR, "The corporations hit " + leader.name() + ".");
            }
            default -> { }
        }
    }
}
