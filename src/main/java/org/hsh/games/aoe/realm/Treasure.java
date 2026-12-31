package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Pieces of maps, and the hunt for the treasure that a complete map shows. Only the player has them. */
final class Treasure {
    /** Pieces of a complete map. */
    static final int PIECES = 3;
    /** The circle on the map has this radius. */
    static final double CIRCLE = 9;
    /** A hero sees the place from this distance. */
    private static final double EYES = 5.5;
    private static final double TOUCH = 1.6;
    /** Seconds of work with the spade. */
    static final int DIG = 5;
    /** The place of each step is so far from the town center. */
    private static final double NEAR = 18;
    private static final double FAR = 42;
    private static final int TRIES = 160;
    private static final String[] WINDS = {"east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east"};
    /** The prize of a treasure in the first age. */
    private static final Price LOOT = new Price(0, 0, 250, 0);
    private static final int GEMS = 8;
    /** The guards of a treasure are one more than in a normal group. */
    private static final int GUARDS = 1;

    private final Realm realm;

    Treasure(Realm realm) {
        this.realm = realm;
    }

    void perhaps(Lord lord, int percent, double x, double y) {
        if (lord.id == Realm.PLAYER && lord.luck(realm.ticks()).nextInt(100) < percent) piece(lord, x, y);
    }

    void piece(Lord lord, double x, double y) {
        lord.pieces++;
        lord.tell(Notice.Tone.GOOD, lord.pieces % PIECES == 0 ? "You have a complete treasure map." : "You find a piece of a treasure map.", x, y);
    }

    /** Null if a hunt can start, or the reason why not. */
    String obstacle(Lord lord) {
        if (lord.hunt != null) return "Your heroes look for a treasure already.";
        if (lord.pieces < PIECES) return "You need " + (PIECES - lord.pieces) + " more pieces of a map.";
        return null;
    }

    /** False if there is no place for a treasure. */
    boolean start(Lord lord) {
        Hunt hunt = new Hunt();
        if (!next(lord, hunt)) return false;
        lord.pieces -= PIECES;
        lord.hunt = hunt;
        return true;
    }

    /** Hides the next place of the way. */
    private boolean next(Lord lord, Hunt hunt) {
        Site home = realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == Structure.TOWN_CENTER).findFirst().orElse(null);
        if (home == null) return false;
        Random luck = lord.luck(realm.ticks());
        for (int i = 0; i < TRIES; i++) {
            double turn = luck.nextDouble() * 2 * Math.PI;
            double far = NEAR + luck.nextDouble() * (FAR - NEAR);
            int x = (int) (home.centreX() + Math.cos(turn) * far);
            int y = (int) (home.centreY() + Math.sin(turn) * far);
            if (!isFree(x, y) || hunt.step > 0 && Math.hypot(x - hunt.x, y - hunt.y) < NEAR || !realm.hasWay(home, y * realm.size + x)) continue;
            hunt.step++;
            hunt.x = x;
            hunt.y = y;
            double side = luck.nextDouble() * 2 * Math.PI;
            double off = luck.nextDouble() * (CIRCLE - 2);
            hunt.circleX = x + .5 + Math.cos(side) * off;
            hunt.circleY = y + .5 + Math.sin(side) * off;
            hunt.isSeen = false;
            hunt.dug = 0;
            hunt.clue = clue(home, x, y);
            return true;
        }
        return false;
    }

    private boolean isFree(int x, int y) {
        for (int ty = y - 1; ty <= y + 1; ty++) for (int tx = x - 1; tx <= x + 1; tx++) if (!realm.isOpen(tx, ty) || realm.siteAt(tx, ty) != null) return false;
        return realm.terrain(x, y).canBuild && realm.nodeAt(x, y) == null && !realm.thrones.isTaken(x, y);
    }

    /** Words for the way from the town, and for what is near the place. */
    private String clue(Site home, int x, int y) {
        double turn = Math.atan2(y + .5 - home.centreY(), x + .5 - home.centreX());
        String wind = WINDS[Math.floorMod((int) Math.round(turn / (Math.PI / 4)), WINDS.length)];
        int trees = 0;
        boolean isWet = false;
        boolean isMine = false;
        for (int ty = y - 5; ty <= y + 5; ty++) {
            for (int tx = x - 5; tx <= x + 5; tx++) {
                if (!realm.isInside(tx, ty)) continue;
                Node node = realm.nodeAt(tx, ty);
                if (node != null && node.growth == Growth.TREE) trees++;
                isMine |= node != null && (node.growth == Growth.GOLD || node.growth == Growth.STONE);
                isWet |= realm.terrain(tx, ty).isWet();
            }
        }
        String place = isMine ? "in the shadow of the rocks" : isWet ? "where you hear the water" : trees > 14 ? "among the old trees" : trees > 0 ? "beside a lonely tree" : "on the open field";
        return "Go " + wind + " from the town, and dig " + place + ".";
    }

    /** One time each second. */
    void check(Lord lord) {
        Hunt hunt = lord.hunt;
        if (hunt == null) return;
        // Somebody built on the place, or a tree grew there.
        if (realm.siteAt(hunt.x, hunt.y) != null) {
            hunt.step--;
            if (!next(lord, hunt)) hunt.step++;
            return;
        }
        List<Unit> heroes = lord.heroes.stream().filter(h -> h.unit > 0).map(h -> realm.units.get(h.unit)).filter(u -> u != null).toList();
        double gap = heroes.stream().mapToDouble(u -> Math.hypot(u.x - hunt.x - .5, u.y - hunt.y - .5)).min().orElse(1e9);
        if (!hunt.isSeen && gap <= EYES) {
            hunt.isSeen = true;
            if (hunt.step == Hunt.STEPS) wake(lord, hunt);
        }
        if (heroes.stream().noneMatch(u -> Math.hypot(u.x - hunt.x - .5, u.y - hunt.y - .5) <= TOUCH && u.task != Task.FIGHT)) return;
        if (++hunt.dug < DIG) return;
        if (hunt.step < Hunt.STEPS) {
            if (next(lord, hunt)) lord.tell(Notice.Tone.GOOD, "You dig up the next clue.", hunt.circleX, hunt.circleY);
            return;
        }
        lord.hunt = null;
        lord.hunts++;
        open(lord, hunt);
    }

    /** The guards of the treasure come out of the ground. */
    private void wake(Lord lord, Hunt hunt) {
        List<Pack> packs = Pack.in(lord.age);
        Pack pack = packs.get(lord.luck(realm.ticks()).nextInt(packs.size()));
        realm.wilds.put(pack.kind, pack.least + GUARDS + pack.more(lord.age), hunt.y * realm.size + hunt.x);
        lord.tell(Notice.Tone.ALARM, "Somebody guards this treasure.", hunt.x + .5, hunt.y + .5);
    }

    private void open(Lord lord, Hunt hunt) {
        Price loot = Merchant.scaled(lord, LOOT);
        lord.refund(loot);
        lord.gems += GEMS;
        List<Find> left = Arrays.stream(Find.values()).filter(f -> !lord.finds.contains(f)).toList();
        lord.tell(Notice.Tone.GOOD, "You dig up a treasure.", hunt.x + .5, hunt.y + .5);
        if (left.isEmpty()) {
            realm.fortune.show(lord, "Buried treasure", loot, GEMS);
            realm.fortune.open(lord, true, hunt.x + .5, hunt.y + .5);
            return;
        }
        // A thing for a collection that is started comes more often.
        List<Find> started = left.stream().filter(f -> f.trove.finds().stream().anyMatch(lord.finds::contains)).toList();
        Random luck = lord.luck(realm.ticks());
        List<Find> choice = started.isEmpty() || luck.nextInt(3) == 0 ? left : started;
        Find find = choice.get(luck.nextInt(choice.size()));
        lord.finds.add(find);
        realm.fortune.show(lord, Prize.find(++lord.prize, find, loot, GEMS));
        if (lord.finds.containsAll(find.trove.finds())) lord.tell(Notice.Tone.GOOD, "Collection complete: " + find.trove.label + ".", -1, -1);
    }
}
