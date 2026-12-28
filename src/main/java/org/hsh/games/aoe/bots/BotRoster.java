package org.hsh.games.aoe.bots;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Picks names and styles for the bots of a match. */
public final class BotRoster {
    public static final int MAX_BOTS = 5;

    /** A bot before the match gives it a faction. */
    public record Seat(String name, Personality personality) {
    }

    private static final List<String> HANDLES = List.of("Glitchwitch", "Kaneda77", "MamaByte", "Oni-9", "RazorKai",
            "NullPriest", "ZeroCool_", "Molly.M", "Hexadrine", "Johnny_5", "SynthWolf", "AcidRain");

    private BotRoster() {
    }

    /** With four bots or more, each personality is in the match. */
    public static List<Seat> pick(int count, String playerName, Random random) {
        List<String> names = new ArrayList<>(HANDLES);
        names.removeIf(name -> name.equalsIgnoreCase(playerName));
        Collections.shuffle(names, random);
        List<Personality> styles = new ArrayList<>(List.of(Personality.values()));
        Collections.shuffle(styles, random);
        List<Seat> seats = new ArrayList<>();
        for (int i = 0; i < count; i++) seats.add(new Seat(names.get(i), styles.get(i % styles.size())));
        return seats;
    }
}
