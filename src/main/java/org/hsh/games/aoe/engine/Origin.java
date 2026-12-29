package org.hsh.games.aoe.engine;

/** What a player was before the rebellion. Each origin has one advantage for the full match. */
public enum Origin {
    NOMAD("Nomad", "+12% gathering", 0.12, 0, 0, 0, 0),
    ENGINEER("Engineer", "-5% build cost", 0, 0.05, 0, 0, 0),
    SOLDIER("Soldier", "+12% attack", 0, 0, 0.12, 0, 0),
    NETRUNNER("Netrunner", "+15% spy success", 0, 0, 0, 0.15, 0),
    FIXER("Fixer", "+50% contract rewards", 0, 0, 0, 0, 0.50);

    public final String label;
    public final String effect;
    final double gathering;
    final double buildCost;
    final double attack;
    final double spying;
    final double contracts;

    Origin(String label, String effect, double gathering, double buildCost, double attack, double spying, double contracts) {
        this.label = label;
        this.effect = effect;
        this.gathering = gathering;
        this.buildCost = buildCost;
        this.attack = attack;
        this.spying = spying;
        this.contracts = contracts;
    }
}
