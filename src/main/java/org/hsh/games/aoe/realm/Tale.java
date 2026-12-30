package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** One {@link Omen} from its first message to its end. {@link Tales} moves it. */
final class Tale implements Serializable {
    private static final long serialVersionUID = 1;

    final int number;
    final Omen omen;
    /** The last tick for an answer, or 0 while the town waits for nothing. */
    int askedUntil;
    /** The last answer, or null. */
    Choice choice;
    /** The end of this part of the tale. */
    int endsAt;

    /** The dragon flies over the map, so it is not one of the units. Null before it comes. */
    Unit dragon;
    /** The buildings that it still wants to burn, and how many it burned. */
    final List<Integer> prey = new ArrayList<>();
    int burnt;
    /** It breathes fire before this tick. */
    int fireUntil;
    /** The place where it flies to on its way out. */
    double awayX;
    double awayY;
    boolean isLeaving;

    /** The middle of the lists, and the hero who rides there. {@code rider} is null if the hero came from the hall. */
    double listsX;
    double listsY;
    Champion hero;
    Unit rider;
    /** Knights that lie on the ground already. */
    int wins;
    /** The start of the ride that goes on now, or 0. The result is there from the start, but the player sees it at the clash. */
    int rideAt;
    boolean isHit;

    /** The villagers who have the plague. */
    final Set<Integer> sick = new LinkedHashSet<>();

    Tale(int number, Omen omen, int askedUntil) {
        this.number = number;
        this.omen = omen;
        this.askedUntil = askedUntil;
    }

    void shift(int dx, int dy, int before, int now) {
        if (dragon != null) dragon.shift(dx, dy, before, now);
        if (rider != null) rider.shift(dx, dy, before, now);
        awayX += dx;
        awayY += dy;
        listsX += dx;
        listsY += dy;
    }
}
