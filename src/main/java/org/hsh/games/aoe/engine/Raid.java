package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** An army on the move. It fights in the middle of its trip and then brings the loot home. */
public final class Raid implements Serializable {
    private static final long serialVersionUID = 2961562538494827819L;

    private final int attacker;
    private final int targetFaction;
    private final int targetDistrict;
    private final Map<UnitType, Integer> sent;
    private final int legTicks;
    /** Number of the squad from 1, or 0 for an army without heroes. */
    private final int squad;
    /** Gold that the heroes bring home. */
    long gold;
    Map<UnitType, Integer> survivors;
    final EnumMap<ResourceType, Integer> loot = new EnumMap<>(ResourceType.class);
    boolean returning;
    int remaining;

    Raid(int attacker, int targetFaction, int targetDistrict, Map<UnitType, Integer> army, int legTicks, int squad) {
        this.attacker = attacker;
        this.targetFaction = targetFaction;
        this.targetDistrict = targetDistrict;
        this.sent = new EnumMap<>(UnitType.class);
        army.forEach((unit, count) -> {
            if (count > 0) this.sent.put(unit, count);
        });
        this.survivors = this.sent;
        this.legTicks = legTicks;
        this.squad = squad;
        this.remaining = legTicks;
    }

    public int attacker() {
        return attacker;
    }

    /** Faction id of the target, or -1 when the target is a district. */
    public int targetFaction() {
        return targetFaction;
    }

    /** District id of the target, or -1 when the target is a faction. */
    public int targetDistrict() {
        return targetDistrict;
    }

    public int squad() {
        return squad;
    }

    public boolean isAgainstBoss() {
        return targetFaction < 0 && targetDistrict < 0;
    }

    /** Heroes always return, so an army with a squad is never lost. */
    boolean isLost() {
        return survivors.isEmpty() && squad == 0;
    }

    public Map<UnitType, Integer> sent() {
        return Collections.unmodifiableMap(sent);
    }

    public Map<UnitType, Integer> survivors() {
        return Collections.unmodifiableMap(survivors);
    }

    public boolean isReturning() {
        return returning;
    }

    public int remaining() {
        return remaining;
    }

    public double progress() {
        return 1 - (double) remaining / legTicks;
    }

    void turnBack() {
        returning = true;
        remaining = legTicks;
    }
}
