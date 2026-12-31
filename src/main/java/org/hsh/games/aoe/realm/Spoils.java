package org.hsh.games.aoe.realm;

import java.util.Random;

/** Which {@link Part}s the player finds. The chance comes from the luck of the town, so it does not change the rivals. */
final class Spoils {
    /** Parts of 100 for one piece of a small enemy. */
    private static final int CHANCE = 55;
    private static final int LARGE = 3;
    private static final int BOSS = 8;
    private static final int TITAN = 20;
    private static final int DUNGEON_HEART = 20;
    private static final int MISSION = 3;
    private static final int MISSION_DUST = 30;

    private Spoils() {
    }

    /** Null if this enemy leaves nothing. */
    private static Part of(Kind kind) {
        if (Buff.OUTLAWS.isAgainst(kind)) return Part.IRON;
        if (Buff.UNDEAD.isAgainst(kind) || Buff.GIANTS.isAgainst(kind)) return Part.BONE;
        return Buff.BEASTS.isAgainst(kind) || Boss.of(kind) != null ? Part.HIDE : null;
    }

    /** {@code owner} hits last. A boss leaves something for the player also when a friend hits last. */
    static void fall(Realm realm, int owner, Unit enemy) {
        Lord lord = realm.lords.get(Realm.PLAYER);
        Part part = of(enemy.kind);
        if (part == null || enemy.owner != Realm.WILD) return;
        Boss boss = Boss.of(enemy.kind);
        if (boss != null) {
            if (enemy.part(lord.id) >= Battle.LEAST_PART) defeat(lord, boss, part);
            return;
        }
        if (owner != lord.id) return;
        int chance = CHANCE * (100 + luck(lord)) / 100;
        int count = enemy.kind.bounty() >= 30 ? LARGE : 1;
        for (int i = 0; i < count; i++) if (random(realm, lord).nextInt(100) < chance) find(lord, part, 1);
    }

    private static void defeat(Lord lord, Boss boss, Part part) {
        find(lord, part, (boss.isTitan() ? TITAN : BOSS) * (100 + luck(lord)) / 100);
        find(lord, Part.DUST, boss.isTitan() ? 4 : 1 + boss.age.ordinal() / 3);
        if (boss.isTitan()) find(lord, Part.HEART, 1);
    }

    static void dungeon(Realm realm, Lord lord) {
        find(lord, Part.DUST, 2);
        if (random(realm, lord).nextInt(100) < DUNGEON_HEART) find(lord, Part.HEART, 1);
    }

    static void mission(Realm realm, Lord lord) {
        Random luck = random(realm, lord);
        for (int i = 0; i < MISSION; i++) find(lord, Part.values()[luck.nextInt(Part.DUST.ordinal())], 1 + luck.nextInt(2));
        if (luck.nextInt(100) < MISSION_DUST) find(lord, Part.DUST, 1);
    }

    private static Random random(Realm realm, Lord lord) {
        return lord.luck(realm.ticks());
    }

    private static void find(Lord lord, Part part, int count) {
        if (lord.id == Realm.PLAYER) lord.parts[part.ordinal()] += count;
    }

    /** The luckiest hero on the map helps the town. */
    private static int luck(Lord lord) {
        return lord.heroes.stream().filter(h -> h.unit > 0).mapToInt(h -> h.sum(Buff.LUCK)).max().orElse(0);
    }
}
