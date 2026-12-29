package org.hsh.games.aoe.engine;

/** Shortcuts for tests. It is in this package, so it can change the state directly. */
public final class TestWorld {
    public final World world;

    public TestWorld(int players) {
        this(players, Mode.CLASSIC);
    }

    public TestWorld(int players, Mode mode) {
        world = new World(42, 0, mode);
        for (int i = 0; i < players; i++) world.addPlayer("Player" + i, i == 0, Origin.FIXER);
    }

    public Faction player(int id) {
        return world.faction(id);
    }

    public PlayerView view(int id) {
        return world.viewOf(id);
    }

    public TestWorld level(int id, BuildingType type, int level) {
        while (player(id).level(type) < level) player(id).raiseLevel(type);
        return this;
    }

    public TestWorld phase(int id, TechPhase phase) {
        player(id).phase = phase;
        return this;
    }

    public TestWorld units(int id, UnitType unit, int count) {
        player(id).addUnits(unit, count);
        return this;
    }

    /** Sets the stock of all resources, also over the storage cap. */
    public TestWorld stock(int id, int amount) {
        for (ResourceType type : ResourceType.values()) {
            player(id).take(type, Double.MAX_VALUE);
            for (int left = amount; left > 0; ) {
                int before = player(id).amount(type);
                player(id).add(type, left);
                left -= player(id).amount(type) - before;
                if (player(id).amount(type) == before) break;
            }
        }
        return this;
    }

    public TestWorld noShields() {
        world.factions.forEach(f -> f.shieldUntil = 0);
        return this;
    }

    public TestWorld run(int ticks) {
        for (int i = 0; i < ticks; i++) world.advance();
        return this;
    }

    public Result send(int id, Command command) {
        return world.execute(id, command);
    }

    public TestWorld event(WorldEvent event) {
        world.events.start(world, event);
        return this;
    }
}
