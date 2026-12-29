package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.Map;

/** The common enemy. From time to time it sends a strike force against one player, mostly the leader. */
final class Corporation implements Serializable {
    private static final long serialVersionUID = -1221376422569875610L;

    static final String NAME = "NovaCorp";
    private static final int WARNING = 60;
    private static final int FIRST = 650;
    private static final int MIN_GAP = 380;
    private static final int MAX_GAP = 640;
    private static final double LOOT_SHARE = 0.25;

    private int target = -1;
    private int arrivesAt;
    private int nextAt;
    private double power;

    Corporation(Mode mode) {
        nextAt = (int) (FIRST * mode.strikeGap);
    }

    boolean attacks(int factionId) {
        return target == factionId;
    }

    int power() {
        return (int) power;
    }

    int ticksLeft(World world) {
        return Math.max(0, arrivesAt - world.tick());
    }

    void weaken(double factor) {
        power *= factor;
    }

    void advance(World world) {
        if (target >= 0 && world.tick() >= arrivesAt) fight(world);
        if (target < 0 && world.tick() >= nextAt) launch(world);
    }

    private void launch(World world) {
        Faction chosen = world.random.nextBoolean() ? world.ranking().getFirst()
                : world.factions.get(world.random.nextInt(world.factions.size()));
        nextAt = world.tick() + (int) (world.mode.strikeGap * world.random.nextInt(MIN_GAP, MAX_GAP));
        if (War.isShielded(world, chosen)) return;
        start(world, chosen.id(), Rules.strikePower(chosen) * (0.75 + 0.6 * world.random.nextDouble()));
    }

    void start(World world, int factionId, double strength) {
        target = factionId;
        power = strength;
        arrivesAt = world.tick() + WARNING;
        world.say(LogEntry.Kind.WAR, NAME + " sends a strike force against " + world.faction(factionId).name() + ".");
    }

    private void fight(World world) {
        Faction f = world.faction(target);
        target = -1;
        if (War.isShielded(world, f)) {
            world.say(LogEntry.Kind.INFO, NAME + " does not find the base of " + f.name() + ".");
            return;
        }
        boolean held = world.defenceOf(f) * War.roll(world.random) >= power;
        Map<UnitType, Integer> home = f.armyHome();
        Map<UnitType, Integer> left = War.afterLosses(home, held ? 0.06 : 0.20, world.random);
        home.forEach((unit, count) -> f.addUnits(unit, left.getOrDefault(unit, 0) - count));
        if (held) {
            Cost scrap = Rules.scrap(f);
            scrap.amounts().forEach(f::add);
            f.stats().strikesRepelled++;
            world.say(LogEntry.Kind.WAR, f.name() + " beats the strike force of " + NAME + ".");
            world.tell(f.id(), LogEntry.Kind.GOOD, "You salvage " + scrap + " from the wrecks.");
            return;
        }
        for (ResourceType type : ResourceType.values()) {
            f.take(type, Math.max(0, f.amount(type) - Rules.safeStock(f)) * LOOT_SHARE);
        }
        f.shieldUntil = Math.max(f.shieldUntil, world.tick() + Rules.SHIELD_TICKS / 2);
        world.say(LogEntry.Kind.WAR, NAME + " breaks into the base of " + f.name() + " and takes a quarter of the stock.");
    }
}
