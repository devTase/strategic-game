package org.hsh.games.aoe.realm;

/** What a unit does now. */
public enum Task {
    IDLE, MOVE, GATHER, CARRY, BUILD, FIGHT, ENTER, TRADE, ESCORT,
    /** A trade cart looks for deals and brings them home, again and again. */
    ROVE,
    /** A soldier goes into the castle and lives there. */
    RETIRE
}
