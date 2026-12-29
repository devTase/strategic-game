package org.hsh.games.aoe.bots;

import org.hsh.games.aoe.engine.BuildingType;
import org.hsh.games.aoe.engine.Megaproject;
import org.hsh.games.aoe.engine.Origin;
import org.hsh.games.aoe.engine.SkillType;
import org.hsh.games.aoe.engine.UnitType;

import java.util.List;

import static org.hsh.games.aoe.engine.BuildingType.*;
import static org.hsh.games.aoe.engine.SkillType.*;

/** The style of a bot: what it builds after the phase goals, how much army it wants, and how it talks. */
public enum Personality {
    WARLORD("Warlord", "Large army, raids often", Origin.SOLDIER, Megaproject.ORBITAL_CANNON, 0.85, 0.95, 1.20, 0.25, UnitType.DRONE,
            List.of(VEHICLE_BAY, WEAPONS_RANGE, TRADE_HUB, SUPPLY_STATION),
            List.of(WARFARE, PLUNDER_BONUS, CONSTRUCTION_COST),
            List.of("Nice depot. Mine now.", "Knock knock.", "Your firewall is a joke."),
            List.of("You will pay for that.", "Big mistake, runner.")),
    BROKER("Broker", "Rich, trades all day, likes cells", Origin.FIXER, Megaproject.DATA_HAVEN, 0.55, 0.3, 0.30, 0.95, UnitType.SENTINEL,
            List.of(TRADE_HUB, PROCESSING_PLANT, SUPPLY_STATION, CRYPTO_MINE),
            List.of(HARVESTING, CONSTRUCTION_COST, CONSTRUCTION_SPEED),
            List.of("Nothing personal, just business.", "Consider it a tax."),
            List.of("Bad for business. For yours.", "I will send you the invoice.")),
    GHOST("Ghost", "Spies and sabotage first, then the attack", Origin.NETRUNNER, Megaproject.ARCOLOGY, 0.65, 0.80, 1.60, 0.60, UnitType.DRONE,
            List.of(TRADE_HUB, COMM_RELAY, SUPPLY_STATION, PROCESSING_PLANT),
            List.of(HARVESTING, CONSTRUCTION_COST, STEALTH),
            List.of("You never saw me.", "I read your logs."),
            List.of("I know where you sleep.", "Noted.")),
    ARCHITECT("Architect", "Runs for the last tech phase", Origin.ENGINEER, Megaproject.MIND_VAULT, 0.50, 0.2, 0.20, 0.70, UnitType.SENTINEL,
            List.of(NEURAL_NEXUS, SUPPLY_STATION, PROCESSING_PLANT, TRADE_HUB),
            List.of(CONSTRUCTION_COST, CONSTRUCTION_SPEED, HARVESTING),
            List.of("I needed the parts.", "Progress has a price."),
            List.of("You delay the future.", "Primitive."));

    public final String label;
    public final String style;
    public final Origin origin;
    final Megaproject dream;
    /** Share of the army room that the bot fills. */
    final double army;
    final double aggression;
    final double curiosity;
    final double sociability;
    final UnitType favourite;
    final List<BuildingType> buildings;
    final List<SkillType> skills;
    final List<String> taunts;
    final List<String> threats;

    Personality(String label, String style, Origin origin, Megaproject dream, double army, double aggression, double curiosity, double sociability,
                UnitType favourite, List<BuildingType> buildings, List<SkillType> skills,
                List<String> taunts, List<String> threats) {
        this.label = label;
        this.style = style;
        this.origin = origin;
        this.dream = dream;
        this.army = army;
        this.aggression = aggression;
        this.curiosity = curiosity;
        this.sociability = sociability;
        this.favourite = favourite;
        this.buildings = buildings;
        this.skills = skills;
        this.taunts = taunts;
        this.threats = threats;
    }
}
