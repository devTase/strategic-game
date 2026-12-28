package org.hsh.games.aoe.engine;

/** Random events that change the rules for all players for a short time. */
public enum WorldEvent {
    BLACKOUT("Rolling Blackout", "Energy income and gathering at half speed", 80),
    DATA_SURGE("Data Surge", "Data income and gathering doubled", 80),
    SALVAGE_RUSH("Salvage Rush", "Components and circuits gathering doubled", 80),
    CRYPTO_FEVER("Crypto Fever", "Crypto price jumps on the black market", 60),
    SIGNAL_STORM("Signal Storm", "Spies fail more often", 90),
    SUPPLY_DROP("Supply Drop", "Every player receives free resources", 1),
    CORP_CRACKDOWN("Corporate Crackdown", "The corporations seize 15% of the leader's stock", 1);

    public final String label;
    public final String effect;
    public final int ticks;

    WorldEvent(String label, String effect, int ticks) {
        this.label = label;
        this.effect = effect;
        this.ticks = ticks;
    }

    double gatherFactor(ResourceType type) {
        return switch (this) {
            case BLACKOUT -> type == ResourceType.ENERGY ? 0.5 : 1;
            case DATA_SURGE -> type == ResourceType.DATA ? 2 : 1;
            case SALVAGE_RUSH -> type == ResourceType.COMPONENTS || type == ResourceType.CIRCUITS ? 2 : 1;
            default -> 1;
        };
    }

    double incomeFactor(ResourceType type) {
        return this == SALVAGE_RUSH ? 1 : gatherFactor(type);
    }
}
