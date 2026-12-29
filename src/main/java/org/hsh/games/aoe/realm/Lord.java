package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;

/** What one player has and knows. */
final class Lord implements Serializable {
    private static final long serialVersionUID = 1;
    private static final int MAX_NOTICES = 12;
    private static final String[] NAMES = {"You", "Ashford", "Goldfen", "Thornwick"};

    final int id;
    final double[] stock = {200, 200, 100, 200};
    Age age = Age.DARK;
    final boolean[] explored;
    boolean[] visible;
    long exploredRevision = 1;
    /** Each goal that the player reached stays reached, also if the building falls later. */
    int goal;
    final Deque<Notice> notices = new ArrayDeque<>();
    int notice;
    int lastAlarm = -1000;
    /** Tents of bandits that this player destroyed. */
    int tents;
    boolean isFallen;
    /** The buildings of others that somebody of this town saw. */
    Set<Integer> seen = new LinkedHashSet<>();

    Lord(int id, int tiles) {
        this.id = id;
        explored = new boolean[tiles];
        visible = new boolean[tiles];
    }

    String name() {
        return NAMES[id];
    }

    boolean canPay(Price price) {
        for (Stuff stuff : Stuff.values()) if (stock[stuff.ordinal()] < price.of(stuff)) return false;
        return true;
    }

    void pay(Price price) {
        for (Stuff stuff : Stuff.values()) stock[stuff.ordinal()] -= price.of(stuff);
    }

    void refund(Price price) {
        for (Stuff stuff : Stuff.values()) stock[stuff.ordinal()] += price.of(stuff);
    }

    /** For a refused order: what is missing, in words. */
    String missing(Price price) {
        StringBuilder text = new StringBuilder();
        for (Stuff stuff : Stuff.values()) {
            int gap = (int) Math.ceil(price.of(stuff) - stock[stuff.ordinal()]);
            if (gap > 0) text.append(text.isEmpty() ? "You need " : " and ").append(gap).append(" more ").append(stuff.label.toLowerCase());
        }
        return text.append('.').toString();
    }

    void tell(Notice.Tone tone, String text, double x, double y) {
        notices.addLast(new Notice(++notice, tone, text, x, y));
        while (notices.size() > MAX_NOTICES) notices.removeFirst();
    }
}
