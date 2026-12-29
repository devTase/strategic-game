package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.Comparator;
import java.util.List;

/** A machine of NovaCorp that all players fight together. Each one who hits it gets a prize. */
public final class Boss implements Serializable {
    private static final long serialVersionUID = 1;

    private static final List<String> NAMES = List.of("Iron Mother", "The Auditor", "Hound Twelve", "Cold Choir", "Mister Smile");
    private static final int STAYS = Pace.DAY;
    private static final int GAP = Pace.DAY;
    /** Marches of all players together that the boss survives. */
    private static final double MARCHES = 5;

    private int number = -1;
    private int health;
    private int maxHealth;
    private int changesAt = 6 * Pace.HOUR;

    public String name() {
        return NAMES.get(Math.floorMod(number, NAMES.size()));
    }

    public boolean isHere() {
        return health > 0;
    }

    public int health() {
        return health;
    }

    public int maxHealth() {
        return maxHealth;
    }

    /** Tick when it leaves, or when the next one comes. */
    public int changesAt() {
        return changesAt;
    }

    void advance(World world) {
        if (world.tick() < changesAt) return;
        if (isHere()) {
            world.say(LogEntry.Kind.EVENT, name() + " leaves the city with damage.");
            pay(world, false);
            return;
        }
        number++;
        double strength = 0;
        for (Faction f : world.factions) {
            strength += Barracks.attack(f, f.account.squads.getFirst().heroes, Barracks.escort(f));
            f.stats().bossDamage = 0;
        }
        maxHealth = health = (int) Math.max(300, MARCHES * strength);
        changesAt = world.tick() + STAYS;
        world.say(LogEntry.Kind.EVENT, name() + " walks into the city. All players against NovaCorp!");
    }

    void hit(World world, Faction f, double attack) {
        int damage = (int) Math.min(health, attack);
        health -= damage;
        f.stats().bossDamage += damage;
        world.tell(f.id(), LogEntry.Kind.GOOD, "Your squad hits " + name() + " for " + damage + ".");
        if (health > 0) return;
        world.say(LogEntry.Kind.EVENT, f.name() + " gives " + name() + " the last hit!");
        pay(world, true);
    }

    private void pay(World world, boolean beaten) {
        List<Faction> fighters = world.factions.stream().filter(f -> f.stats().bossDamage > 0)
                .sorted(Comparator.comparingInt((Faction f) -> f.stats().bossDamage).reversed()).toList();
        for (Faction f : fighters) {
            Cache cache = !beaten ? Cache.STREET : f == fighters.getFirst() ? Cache.GOLD : Cache.CHROME;
            Living.grant(world, f, Prize.cache(cache));
            Living.grant(world, f, Prize.points(30));
            world.tell(f.id(), LogEntry.Kind.GOOD, "Prize for the fight against " + name() + ": " + cache.label + ".");
        }
        health = 0;
        changesAt = world.tick() + GAP;
    }
}
