package org.hsh.games.aoe.engine;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import static org.hsh.games.aoe.engine.ResourceType.*;

/** A city district. It gives income to its owner. */
public final class District implements Serializable {
    private static final long serialVersionUID = 2922508629871270840L;

    public static final int NEUTRAL = -1;

    private final int id;
    private final String name;
    private final ResourceType resource;
    private final double perTick;
    private final int garrison;
    int owner = NEUTRAL;
    int fort;

    private District(int id, String name, ResourceType resource, double perTick, int garrison) {
        this.id = id;
        this.name = name;
        this.resource = resource;
        this.perTick = perTick;
        this.garrison = garrison;
    }

    static List<District> city() {
        List<District> city = new ArrayList<>();
        add(city, "Smog Flats", ENERGY, 1.40, 25);
        add(city, "Data Catacombs", DATA, 1.40, 30);
        add(city, "Rust Market", COMPONENTS, 0.82, 45);
        add(city, "Neon Harbor", ENERGY, 2.34, 60);
        add(city, "Ghost Metro", DATA, 2.34, 75);
        add(city, "Foundry Row", COMPONENTS, 1.40, 95);
        add(city, "Chrome Heights", CIRCUITS, 0.82, 120);
        add(city, "Wire Bazaar", CIRCUITS, 1.05, 150);
        add(city, "The Hive", NANOMATERIALS, 0.47, 190);
        add(city, "Orbital Dock", QUANTUM_ENERGY, 0.29, 240);
        add(city, "Glass Spire", CRYPTO, 0.14, 300);
        add(city, "Skyline Zero", CRYPTO, 0.23, 380);
        return city;
    }

    private static void add(List<District> city, String name, ResourceType resource, double perTick, int garrison) {
        city.add(new District(city.size(), name, resource, perTick, garrison));
    }

    public int id() {
        return id;
    }

    public String name() {
        return name;
    }

    public ResourceType resource() {
        return resource;
    }

    public double perTick() {
        return perTick;
    }

    /** Defence while the district is neutral. An owner adds its own strength. */
    public int garrison() {
        return garrison;
    }

    /** Walls that the owner built, from 0 to {@link Rules#MAX_FORT}. */
    public int fort() {
        return fort;
    }

    /** Faction id of the owner, or {@link #NEUTRAL}. */
    public int owner() {
        return owner;
    }
}
