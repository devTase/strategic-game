package org.hsh.games.aoe.realm;

import java.util.List;
import java.util.stream.Stream;

/**
 * The buildings that only the player has: how many of them a town can have, and what the quiet ones do. {@link Tavern},
 * {@link Infirmary} and {@link Beacon} have their own classes.
 */
final class Works {
    /** The tiles around a well, and the health that it gives to each building in a second. */
    static final double WELL_RANGE = 8;
    static final double MEND = 2;
    /** Food of a farm in the winter, in percent. */
    static final int PANTRY = 40;
    /** What a lighthouse adds to the speed of ships, and the largest gap between it and the sea. */
    static final double SAIL = .1;
    static final int COAST = 3;
    static final double YARD_RANGE = 6;
    /** What heroes in the yard and animals at home learn each time, and the ticks between two times. */
    static final int LESSON = 6;
    static final int TRICK = 4;
    static final int LESSON_TICKS = 100;
    /** Eggs get so many ticks more in each second. */
    static final int WARMTH = 5;
    /** The part of the gold that the treasury adds each minute, and the gold that counts. */
    static final double INTEREST = .02;
    static final int VAULT = 6000;

    private Works() {
    }

    /** The complete buildings of this kind in a town. */
    static Stream<Site> all(Realm realm, Lord lord, Structure structure) {
        return realm.census.sites(lord.id).stream().filter(s -> s.structure == structure && s.isReady);
    }

    static boolean has(Realm realm, Lord lord, Structure structure) {
        return all(realm, lord, structure).findAny().isPresent();
    }

    /** One plus the best bonus of this kind of building. */
    static double factor(Realm realm, Lord lord, Structure structure) {
        return 1 + realm.upgrades.best(lord.id, structure);
    }

    static double gap(Site site, double x, double y) {
        return Math.hypot(site.centreX() - x, site.centreY() - y);
    }

    /** Null if this town can put a building here, or the reason why not. The price is not a part of this. */
    static String obstacle(Realm realm, Lord lord, Structure structure, int x, int y) {
        if (structure.age == null || structure.isForPlayer() && lord.id != Realm.PLAYER) return "You cannot build this.";
        if (structure.age.compareTo(lord.age) > 0) return "You need the " + structure.age.label + ".";
        Folk folk = Folk.of(structure);
        if (folk != null && folk != lord.folk) return "Only the " + folk.label + " can build this.";
        if (isFull(realm, lord, structure)) return structure.most() == 1 ? "A town can have only one of these." : "A town can have only " + structure.most() + " of these.";
        String obstacle = realm.obstacle(lord, structure, x, y);
        return obstacle != null || structure != Structure.LIGHTHOUSE || isCoast(realm, x, y) ? obstacle : "A lighthouse stands at the coast of a sea.";
    }

    /** A building that is not complete counts too. The computer players have no limit. */
    static boolean isFull(Realm realm, Lord lord, Structure structure) {
        return lord.id == Realm.PLAYER && structure.most() > 0 && realm.census.sites(lord.id).stream().filter(s -> s.structure == structure).count() >= structure.most();
    }

    private static boolean isCoast(Realm realm, int x, int y) {
        int far = Structure.LIGHTHOUSE.size + COAST;
        for (int ty = y - COAST; ty < y + far; ty++) {
            for (int tx = x - COAST; tx < x + far; tx++) if (realm.isInside(tx, ty) && realm.terrain(tx, ty) == Terrain.SEA) return true;
        }
        return false;
    }

    /** A soldier comes out of a building at once, and goes where its flag is. */
    static Unit arrive(Realm realm, Site site, Kind kind) {
        int tile = realm.doorTo(site, site.centreX(), site.y + site.structure.size + 1.0);
        int column = tile % realm.size;
        int row = tile / realm.size;
        Unit unit = realm.add(site.owner, kind, column + .5, row + .5);
        realm.send(List.of(unit), site.rallyX >= 0 ? site.rallyX : unit.x, site.rallyX >= 0 ? site.rallyY : unit.y);
        return unit;
    }

    /** One time each second, only for the player. */
    static void check(Realm realm, Lord lord) {
        Estate estate = lord.estate;
        estate.harvest = has(realm, lord, Structure.GRANARY) ? harvest(realm.upgrades.best(lord.id, Structure.GRANARY)) : 0;
        estate.sail = has(realm, lord, Structure.LIGHTHOUSE) ? SAIL + realm.upgrades.best(lord.id, Structure.LIGHTHOUSE) : 0;
        mend(realm, lord);
        if (has(realm, lord, Structure.TREASURY)) lord.stock[Stuff.GOLD.ordinal()] += interest(lord, factor(realm, lord, Structure.TREASURY)) / 60;
        if (has(realm, lord, Structure.MENAGERIE)) care(realm, lord, factor(realm, lord, Structure.MENAGERIE));
        if (realm.ticks() % LESSON_TICKS == 0) train(realm, lord);
        Infirmary.check(realm, lord);
        lord.quarters.rest();
        Beacon.check(realm, lord);
    }

    static int harvest(double bonus) {
        return (int) Math.round(PANTRY + 100 * bonus);
    }

    /** Gold for one minute. */
    static double interest(Lord lord, double factor) {
        return Math.min(lord.stock[Stuff.GOLD.ordinal()], VAULT) * INTEREST * factor;
    }

    /** Only the best well near a building helps it. A wall is not a building with people in it. */
    private static void mend(Realm realm, Lord lord) {
        List<Site> wells = all(realm, lord, Structure.WELL).toList();
        if (wells.isEmpty()) return;
        for (Site site : realm.census.sites(lord.id)) {
            if (!site.isReady || !site.isDamaged() || site.structure.isPiece()) continue;
            double help = wells.stream().filter(w -> isNear(w, site)).mapToDouble(w -> MEND * (1 + Upgrades.bonus(w))).max().orElse(0);
            site.hp = Math.min(site.most, site.hp + help);
        }
    }

    private static boolean isNear(Site well, Site site) {
        return gap(well, site.centreX(), site.centreY()) <= WELL_RANGE;
    }

    /** The people have water here, so the fire of a dragon goes out at once. */
    static boolean isWet(Realm realm, Site site) {
        return all(realm, realm.lords.get(site.owner), Structure.WELL).anyMatch(w -> isNear(w, site));
    }

    private static void care(Realm realm, Lord lord, double factor) {
        int tick = realm.ticks();
        int ticks = (int) Math.round(WARMTH * factor);
        lord.eggs.replaceAll(e -> e.readyAt() > tick ? e.sooner(ticks) : e);
        if (tick % LESSON_TICKS == 0) for (Pet pet : lord.pets) if (pet.unit == 0) realm.stable.teach(lord, pet, (int) Math.round(TRICK * factor));
    }

    /** The heroes who learn in a yard now. */
    static List<Hero> pupils(Realm realm, Lord lord, Site yard) {
        int most = realm.upgrades.town(lord);
        return lord.heroes.stream().filter(h -> h.level < Math.min(most, Hero.MAX_LEVEL)).filter(h -> {
            Unit unit = realm.units.get(h.unit);
            return unit != null && unit.task != Task.FIGHT && gap(yard, unit.x, unit.y) <= YARD_RANGE;
        }).toList();
    }

    private static void train(Realm realm, Lord lord) {
        Site yard = all(realm, lord, Structure.TRAINING_YARD).findFirst().orElse(null);
        if (yard == null) return;
        for (Hero hero : pupils(realm, lord, yard)) {
            int before = hero.hp();
            if (!hero.learn((int) Math.round(LESSON * (1 + Upgrades.bonus(yard))))) continue;
            Unit unit = realm.units.get(hero.unit);
            unit.hp += hero.hp() - before;
            lord.tell(Notice.Tone.GOOD, hero.champion.label + " is now level " + hero.level + ".", unit.x, unit.y);
        }
    }
}
