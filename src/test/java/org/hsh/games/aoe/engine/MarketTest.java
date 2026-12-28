package org.hsh.games.aoe.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MarketTest {
    private static TestWorld trader() {
        return new TestWorld(2).phase(0, TechPhase.QUANTUM_DAWN).level(0, BuildingType.TRADE_HUB, 1)
                .level(0, BuildingType.RESOURCE_DEPOT, 5).stock(0, 1000);
    }

    @Test
    void aTradeMovesThePriceForAllPlayers() {
        TestWorld t = trader();
        double energy = t.view(1).market().price(ResourceType.ENERGY);
        double circuits = t.view(1).market().price(ResourceType.CIRCUITS);
        assertTrue(t.send(0, new Command.Trade(ResourceType.ENERGY, 800, ResourceType.CIRCUITS)).ok());
        assertEquals(200, t.player(0).amount(ResourceType.ENERGY));
        assertEquals(1202, t.player(0).amount(ResourceType.CIRCUITS));
        assertTrue(t.view(1).market().price(ResourceType.ENERGY) < energy);
        assertTrue(t.view(1).market().price(ResourceType.CIRCUITS) > circuits);
    }

    @Test
    void thereAndBackAlwaysCostsMoney() {
        TestWorld t = trader();
        t.send(0, new Command.Trade(ResourceType.ENERGY, 1000, ResourceType.DATA));
        int data = t.player(0).amount(ResourceType.DATA) - 1000;
        t.send(0, new Command.Trade(ResourceType.DATA, data, ResourceType.ENERGY));
        assertTrue(t.player(0).amount(ResourceType.ENERGY) < 1000);
    }

    @Test
    void aTradeNeedsAHubTheStockAndTheRoom() {
        TestWorld t = trader();
        assertFalse(t.send(1, new Command.Trade(ResourceType.ENERGY, 10, ResourceType.DATA)).ok());
        assertFalse(t.send(0, new Command.Trade(ResourceType.ENERGY, 1001, ResourceType.DATA)).ok());
        assertFalse(t.send(0, new Command.Trade(ResourceType.ENERGY, 0, ResourceType.DATA)).ok());
        assertFalse(t.send(0, new Command.Trade(ResourceType.ENERGY, 1, ResourceType.QUANTUM_ENERGY)).ok(), "too small");
        assertFalse(t.send(0, new Command.Trade(ResourceType.ENERGY, 100, ResourceType.CRYPTO)).ok(), "locked");
        assertFalse(t.send(0, new Command.Trade(ResourceType.QUANTUM_ENERGY, 1000, ResourceType.ENERGY)).ok(), "no room");
        assertEquals(1000, t.player(0).amount(ResourceType.QUANTUM_ENERGY));
    }
}
