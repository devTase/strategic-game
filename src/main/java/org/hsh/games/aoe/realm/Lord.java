package org.hsh.games.aoe.realm;

import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** What one player has and knows. */
final class Lord implements Serializable {
    private static final long serialVersionUID = 1;
    private static final int MAX_NOTICES = 12;
    private static final String[] NAMES = {"You", "Ashford", "Goldfen", "Thornwick"};

    final int id;
    final double[] stock = {200, 200, 100, 200};
    Age age = Age.DARK;
    boolean[] explored;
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

    /** Tick of the last new age. */
    int ageAt;
    List<Hero> heroes = new ArrayList<>();
    List<Gear> bag = new ArrayList<>();
    int lastGear;
    int gems;
    /** Chests that this town opened. */
    int chests;
    Deque<Prize> prizes = new ArrayDeque<>();
    int prize;
    /** The level of each {@link Craft}. */
    int[] crafts = new int[Craft.values().length];
    /** Gold for 100 pieces of each resource on the market. */
    double[] rates = Rates.start();
    boolean hasMonument;

    Lord(int id, int tiles) {
        this.id = id;
        explored = new boolean[tiles];
        visible = new boolean[tiles];
    }

    /** An old save has none of the fields for heroes and crafts. */
    void update() {
        if (heroes != null) return;
        heroes = new ArrayList<>();
        bag = new ArrayList<>();
        prizes = new ArrayDeque<>();
        crafts = new int[Craft.values().length];
        rates = Rates.start();
        goal = Math.min(goal, Goal.HALL.ordinal());
    }

    int craft(Craft craft) {
        return crafts[craft.ordinal()];
    }

    int craftLevels() {
        return Arrays.stream(crafts).sum();
    }

    /** Null if the town does not have this hero. */
    Hero hero(Champion champion) {
        return heroes.stream().filter(h -> h.champion == champion).findFirst().orElse(null);
    }

    long heroesOut() {
        return heroes.stream().filter(h -> h.unit != 0).count();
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
