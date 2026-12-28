package org.hsh.games.aoe.engine;

/** The seven resources. {@code unlockPhase} is the tech phase from which a player can gather and trade it. */
public enum ResourceType {
    ENERGY("Energy Cells", "ENE", Risk.EASY, 12, 28, 48, 5, 1, 250),
    DATA("Data Streams", "DAT", Risk.EASY, 12, 22, 38, 6, 1, 180),
    COMPONENTS("Tech Components", "CMP", Risk.MEDIUM, 16, 18, 32, 8, 2, 0),
    CIRCUITS("Neural Circuits", "CIR", Risk.MEDIUM, 20, 12, 22, 15, 3, 0),
    NANOMATERIALS("Nanomaterials", "NAN", Risk.HARD, 24, 8, 15, 25, 4, 0),
    QUANTUM_ENERGY("Quantum Energy", "QUA", Risk.EXTREME, 28, 5, 10, 50, 5, 0),
    CRYPTO("Crypto Tokens", "CRY", Risk.EXTREME, 32, 3, 7, 100, 6, 0);

    public final String label;
    public final String code;
    public final Risk risk;
    public final int gatherTicks;
    public final int minYield;
    public final int maxYield;
    public final int baseValue;
    public final int unlockPhase;
    public final int startAmount;

    ResourceType(String label, String code, Risk risk, int gatherTicks, int minYield, int maxYield,
                 int baseValue, int unlockPhase, int startAmount) {
        this.label = label;
        this.code = code;
        this.risk = risk;
        this.gatherTicks = gatherTicks;
        this.minYield = minYield;
        this.maxYield = maxYield;
        this.baseValue = baseValue;
        this.unlockPhase = unlockPhase;
        this.startAmount = startAmount;
    }
}
