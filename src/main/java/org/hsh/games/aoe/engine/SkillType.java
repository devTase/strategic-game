package org.hsh.games.aoe.engine;

public enum SkillType {
    CONSTRUCTION_SPEED("Construction Speed", 0.06, "-6% build time"),
    CONSTRUCTION_COST("Construction Cost", 0.04, "-4% build cost"),
    HARVESTING("Harvesting", 0.08, "+8% gathering"),
    WARFARE("Warfare", 0.06, "+6% attack"),
    PLUNDER_BONUS("Plunder Bonus", 0.15, "+15% loot"),
    STEALTH("Stealth", 0.05, "+5% spy success");

    public static final int MAX_LEVEL = 5;

    public final String label;
    public final double perLevel;
    public final String effect;

    SkillType(String label, double perLevel, String effect) {
        this.label = label;
        this.perLevel = perLevel;
        this.effect = effect;
    }
}
