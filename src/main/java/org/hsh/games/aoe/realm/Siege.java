package org.hsh.games.aoe.realm;

import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** The nights of the red moon: wave after wave attacks the town of the player until the morning. */
final class Siege {
    /** Nobody comes before this tick, and not at once after the first new age. */
    private static final int FIRST = 15_000;
    private static final int AFTER_AGE = 3000;
    static final int PAUSE = 9000;
    static final int WARNING = 900;
    private static final int FEWEST = 3;
    private static final int MOST = 8;
    /** The next wave comes after this time, or some seconds after the last one fell. */
    private static final int WAVE_TICKS = 500;
    private static final int BREAK = 80;
    /** After the last wave the town has so much time before the morning. */
    private static final int LAST_TICKS = 1200;
    private static final int LARGEST = 16;
    private static final double LEAST_FAR = 24;
    private static final double MOST_FAR = 46;
    /** Nobody appears nearer to a building than this. */
    private static final double GAP = 9;
    /** Health and damage of the horde grow by this part with each age after the second one. */
    private static final double GROWTH = .11;
    /** The prize for one wave in the first age. */
    private static final Price LOOT = new Price(40, 40, 50, 15);
    private static final int GEMS = 2;
    private static final int WAVES_FOR_PIECE = 2;
    private static final int WAVES_FOR_CHEST = 3;
    private static final int WAVES_FOR_EGG = 4;
    private static final int WAVES_FOR_ROYAL = 5;

    private final Realm realm;

    Siege(Realm realm) {
        this.realm = realm;
    }

    boolean isNight() {
        return realm.night.waves > 0;
    }

    /** One time each second. */
    void advance() {
        Lord lord = realm.lords.getFirst();
        Night night = realm.night;
        int tick = realm.ticks();
        if (lord.isFallen) return;
        if (isNight()) {
            if (night.wave < night.waves && (tick - night.waveAt >= WAVE_TICKS || night.wave == 0 || left() == 0 && tick - night.waveAt >= BREAK)) come(lord, night);
            else if (tick >= night.endsAt && night.wave == night.waves || night.wave == night.waves && left() == 0) dawn(lord, night);
            else for (Unit unit : List.copyOf(realm.units.values())) if (unit.horde > 0 && unit.task == Task.IDLE && unit.lostUntil <= tick) drive(lord, unit);
            return;
        }
        if (lord.age == Age.DARK) return;
        if (night.nextAt == 0) night.nextAt = Math.max(FIRST, tick + AFTER_AGE);
        if (realm.ward != null) {
            // The horde waits until the ring of light is gone.
            night.nextAt = Math.max(night.nextAt, realm.ward.until + WARNING);
            night.isWarned = false;
            return;
        }
        if (tick >= night.nextAt) start(lord, night);
        else if (!night.isWarned && tick >= night.nextAt - WARNING) {
            night.isWarned = true;
            lord.tell(Notice.Tone.ALARM, "A red moon rises soon. Bring your people behind the walls.", -1, -1);
        }
    }

    void start(Lord lord, Night night) {
        night.count++;
        night.waves = Math.min(MOST, FEWEST + (night.count - 1) / 2 + lord.age.ordinal() / 3);
        night.wave = 0;
        night.waveAt = realm.ticks();
        night.side = lord.luck(realm.ticks()).nextDouble() * 2 * Math.PI;
        night.endsAt = Integer.MAX_VALUE;
        night.isWarned = false;
        lord.tell(Notice.Tone.ALARM, "The red moon is here. Hold " + night.waves + " waves.", -1, -1);
    }

    /** Units of the horde that are still there. */
    int left() {
        return (int) realm.units.values().stream().filter(u -> u.horde > 0).count();
    }

    /** Waves of this night that have nobody left. */
    int held() {
        int held = 0;
        for (int wave = 1; wave <= realm.night.wave; wave++) {
            int number = wave;
            if (realm.units.values().stream().noneMatch(u -> u.horde == number)) held++;
        }
        return held;
    }

    private void come(Lord lord, Night night) {
        night.wave++;
        night.waveAt = realm.ticks();
        boolean isLast = night.wave == night.waves;
        if (isLast) night.endsAt = realm.ticks() + LAST_TICKS;
        Random luck = lord.luck(realm.ticks());
        // The second half of the night also comes from a different side.
        double side = night.wave > night.waves / 2 && night.wave % 2 == 0 ? night.side + Math.PI * (.6 + .8 * luck.nextDouble()) : night.side;
        int tile = place(lord, side, luck);
        if (tile < 0) return;
        List<Kind> kinds = kinds(lord.age);
        int count = Math.min(LARGEST, 2 + night.wave + (night.count - 1) / 2 + lord.age.ordinal() / 2);
        for (int i = 0; i < count; i++) add(kinds.get(i % kinds.size()), lord.age, tile, night.wave, luck);
        if (isLast) for (int i = 0; i < 1 + lord.age.ordinal() / 4; i++) add(Kind.REAVER, lord.age, tile, night.wave, luck);
        lord.tell(Notice.Tone.ALARM, isLast ? "The last wave comes, and the Red Reaver leads it." : "Wave " + night.wave + " of " + night.waves + " comes.", tile % realm.size + .5, tile / realm.size + .5);
    }

    private static List<Kind> kinds(Age age) {
        if (age.compareTo(Age.GUILDS) < 0) return List.of(Kind.GHOUL, Kind.GHOUL, Kind.BANDIT);
        if (age.compareTo(Age.FAITH) < 0) return List.of(Kind.GHOUL, Kind.SKELETON, Kind.GHOUL, Kind.SKELETON_ARCHER);
        if (age.compareTo(Age.STEEL) < 0) return List.of(Kind.GHOUL, Kind.SKELETON, Kind.SPIDER, Kind.SKELETON_ARCHER, Kind.GHOUL, Kind.TROLL);
        return List.of(Kind.SPIDER, Kind.SKELETON, Kind.TROLL, Kind.SKELETON_ARCHER, Kind.GHOUL);
    }

    private void add(Kind kind, Age age, int tile, int wave, Random luck) {
        int free = realm.freeTile(tile % realm.size + luck.nextInt(5) - 2, tile / realm.size + luck.nextInt(5) - 2);
        Unit unit = realm.add(Realm.WILD, kind, free % realm.size + .5, free / realm.size + .5);
        unit.horde = wave;
        unit.most = unit.hp = (int) Math.round(kind.hp * strength(age));
    }

    /** How much stronger the horde is in this age. */
    static double strength(Age age) {
        return 1 + GROWTH * Math.max(0, age.ordinal() - 1);
    }

    /** Open land outside the town with a way to it, as near as possible to this side. */
    private int place(Lord lord, double side, Random luck) {
        Site home = realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == Structure.TOWN_CENTER).findFirst().orElse(null);
        if (home == null) return -1;
        for (int i = 0; i < 80; i++) {
            double turn = side + (luck.nextDouble() - .5) * i * .08;
            double far = LEAST_FAR + (MOST_FAR - LEAST_FAR) * luck.nextDouble();
            int x = (int) (home.centreX() + Math.cos(turn) * far);
            int y = (int) (home.centreY() + Math.sin(turn) * far);
            if (!realm.isInside(x, y) || !realm.isOpen(x, y) || !realm.terrain(x, y).canBuild) continue;
            if (realm.sites.values().stream().anyMatch(s -> s.owner >= 0 && Math.hypot(s.centreX() - x, s.centreY() - y) < GAP)) continue;
            if (realm.hasWay(home, y * realm.size + x)) return y * realm.size + x;
        }
        return -1;
    }

    /** Sends one of the horde to the nearest building. The town center is safe, so one bad night never ends the game. */
    private void drive(Lord lord, Unit unit) {
        Site site = realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.structure != Structure.TOWN_CENTER && s.structure != Structure.SPIKES && s.structure != Structure.DOCK && !s.structure.isBarrier())
                .min(Comparator.comparingDouble(s -> Realm.gap(unit, s.x, s.y, s.structure.size))).orElse(null);
        if (site != null) {
            realm.assault(unit, site.id);
            return;
        }
        realm.census.units(lord.id).stream().filter(u -> u.owner == lord.id && !u.kind.isShip() && u.kind != Kind.LURKER).min(Comparator.comparingDouble(u -> Math.hypot(u.x - unit.x, u.y - unit.y))).ifPresent(u -> realm.assault(unit, u.id));
    }

    /** The light ends the night at once. The town gets the prize for the waves that it held before. */
    void flee() {
        if (isNight()) dawn(realm.lords.getFirst(), realm.night);
    }

    /** The morning comes: who is left of the horde turns to dust, and the town gets its prize. */
    private void dawn(Lord lord, Night night) {
        int held = held();
        int waves = night.waves;
        for (Unit unit : List.copyOf(realm.units.values())) if (unit.horde > 0) realm.remove(unit);
        night.waves = 0;
        night.wave = 0;
        night.nextAt = realm.ticks() + PAUSE;
        lord.bestNight = Math.max(lord.bestNight, held);
        if (held == 0) {
            lord.tell(Notice.Tone.NEWS, "The sun rises. The horde goes away.", -1, -1);
            return;
        }
        Price loot = Merchant.scaled(lord, LOOT.times(held));
        int gems = GEMS * held;
        lord.refund(loot);
        lord.gems += gems;
        realm.fortune.show(lord, held == waves ? "You hold all " + waves + " waves" : "You hold " + held + " of " + waves + " waves", loot, gems);
        lord.tell(Notice.Tone.GOOD, "The sun rises over your town.", -1, -1);
        if (held >= WAVES_FOR_PIECE) realm.treasure.piece(lord, -1, -1);
        if (held >= WAVES_FOR_CHEST) realm.fortune.open(lord, held >= WAVES_FOR_ROYAL, -1, -1);
        if (held >= WAVES_FOR_EGG) realm.stable.find(lord, held >= WAVES_FOR_ROYAL, -1, -1);
    }
}
