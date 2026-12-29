package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** A message for the player, with its place on the map. */
public record Notice(int number, Tone tone, String text, double x, double y) implements Serializable {
    public enum Tone {
        GOOD, NEWS, ALARM
    }
}
