package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The peoples. Each one is better in one thing, and has a building and a soldier that no other people has. */
public enum Folk {
    HEARTH("Hearthlanders", "Villagers get food 12% faster", Structure.VILLAGE_GREEN, Kind.YEOMAN),
    NORTH("Northmen", "Soldiers on foot hit 8% harder", Structure.MEAD_HALL, Kind.BERSERKER),
    LION("Lion Knights", "Riders have 1 more armour and hit 6% harder", Structure.TOURNEY_GROUND, Kind.LANCER),
    WOOD("Forest Folk", "Villagers get wood 15% faster, and archers hit 6% harder", Structure.GREAT_OAK, Kind.LONGBOWMAN),
    STONE("Mountain Folk", "Villagers get gold and stone 18% faster", Structure.DEEP_FORGE, Kind.HAMMERER),
    SAND("Sand Riders", "Everybody walks 8% faster", Structure.CARAVANSERAI, Kind.CAMEL_ARCHER);

    static final double FARM = .12;
    static final double LUMBER = .15;
    static final double MINE = .18;
    static final double FOOT = .08;
    static final double RIDER = .06;
    static final double ARCHER = .06;
    static final double WALK = .08;
    static final int RIDER_ARMOUR = 1;
    /** What the special building of the Lion Knights and of the Forest Folk adds. */
    static final double SCHOOL = .1;
    /** Gold and stone that the forge and the caravanserai give in each second. */
    static final double FORGE = .35;
    static final double INN = .6;
    /** The mead hall saves one of so many ticks of training. */
    static final int MEAD = 5;
    /** The special soldier hits so much harder with each new age, so it is never too old. */
    static final double GROWTH = .05;

    public final String label;
    public final String effect;
    /** Its own building. */
    public final Structure seat;
    /** Its own soldier. */
    public final Kind soldier;

    Folk(String label, String effect, Structure seat, Kind soldier) {
        this.label = label;
        this.effect = effect;
        this.seat = seat;
        this.soldier = soldier;
    }

    /** Null for a building that every people has. */
    static Folk of(Structure structure) {
        for (Folk folk : values()) if (folk.seat == structure) return folk;
        return null;
    }

    static Folk of(Kind kind) {
        for (Folk folk : values()) if (folk.soldier == kind) return folk;
        return null;
    }

    /** Each rival gets a people that the player does not have. */
    static void settle(List<Lord> lords, Folk folk, Random random) {
        List<Folk> others = new ArrayList<>(List.of(values()));
        others.remove(folk);
        Collections.shuffle(others, random);
        for (Lord lord : lords) lord.folk = lord.id == Realm.PLAYER ? folk : others.get((lord.id - 1) % others.size());
    }
}
