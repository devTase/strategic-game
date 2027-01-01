package org.hsh.games.aoe.realm;

import java.util.List;
import java.util.Objects;

/** How strong and how fast a unit is now: its own numbers, and what its age, its blacksmith and its heroes add. */
final class Might {
    private static final int MONUMENT_BONUS = 10;
    private static final double BANNER = .2;
    /** For a soldier near a hero of the same squad. */
    private static final double LED = .1;
    private static final int SHIELD = 2;
    private static final double STEWARD = .3;
    private static final double SWIFT = .2;
    private static final double TOOLS = .1;
    private static final int CART = 4;
    /** An archer on a tower shoots this much harder than a guard with a sword. */
    private static final double ARCHER = 4;

    private final Realm realm;

    Might(Realm realm) {
        this.realm = realm;
    }

    private Lord lord(Unit unit) {
        return unit.owner == Realm.WILD ? null : realm.lords.get(unit.owner);
    }

    private double gain(Unit unit, Research research) {
        Lord lord = lord(unit);
        return lord == null ? 0 : lord.gain(research);
    }

    private double bonus(Lord lord) {
        return (lord.age.bonus + (lord.hasMonument ? MONUMENT_BONUS : 0)) / 100.0 + lord.glory + realm.thrones.bonus(lord);
    }

    /** True if a hero with this talent is near the unit. A hero is near itself. */
    private boolean has(Lord lord, Talent talent, Unit unit) {
        List<Unit> group = beside(lord, unit);
        if (group != null) return group.stream().anyMatch(u -> u.hero != null && u.hero.champion.talent == talent);
        for (Hero hero : lord.heroes) {
            if (hero.unit <= 0 || hero.champion.talent != talent) continue;
            Unit place = realm.units.get(hero.unit);
            if (place != null && Math.hypot(place.x - unit.x, place.y - unit.y) <= Talent.RANGE) return true;
        }
        return false;
    }

    /** The people beside somebody in a dungeon or in the arena, where everybody is near everybody. Null for a unit on the map. */
    private List<Unit> beside(Lord lord, Unit unit) {
        if (unit.id < 0) return realm.lords.stream().filter(l -> l.duel != null).map(l -> l.duel.beside(unit)).filter(Objects::nonNull).findFirst().orElse(null);
        return lord.delve != null && lord.delve.people.contains(unit) ? lord.delve.people : null;
    }

    private boolean isLed(Lord lord, Unit unit) {
        if (unit.hero != null) return false;
        List<Unit> group = beside(lord, unit);
        if (group != null) return group.stream().anyMatch(u -> u.hero != null);
        if (unit.squad == 0) return false;
        for (Hero hero : lord.heroes) {
            Unit place = hero.unit > 0 ? realm.units.get(hero.unit) : null;
            if (place != null && place.squad == unit.squad && Math.hypot(place.x - unit.x, place.y - unit.y) <= Talent.RANGE) return true;
        }
        return false;
    }

    private double attack(Unit unit) {
        Lord lord = lord(unit);
        double base = unit.hero != null ? unit.hero.attack() : unit.pet != null ? unit.pet.attack() : unit.kind.attack;
        if (unit.kind.isStory()) base *= realm.plots.foes.force(unit);
        if (unit.horde > 0) base *= Siege.strength(realm.lords.getFirst().age);
        if (lord == null) return base;
        if (!unit.kind.isSoldier()) return base * (1 + lord.gain(Research.PITCHFORKS));
        base += lord.craft(unit.reach() > 0 ? Craft.POINTS : Craft.BLADES);
        return base * realm.stable.knacks.rage(unit) * (1 + bonus(lord) + (has(lord, Talent.BANNER, unit) ? BANNER : 0) + (isLed(lord, unit) ? LED + lord.gain(Research.CHAIN_OF_COMMAND) : 0) + (realm.powers.has(Power.BANNER, unit) ? Powers.BANNER_HIT : 0) + (lord.drumsUntil > realm.ticks() ? Goods.DRUMS_BONUS : 0) + skill(lord, unit));
    }

    /** What the people of the town and its relics add to a hit. */
    private double skill(Lord lord, Unit unit) {
        double skill = Relic.HIT * lord.relic(Relic.CROWN) + Museum.bonus(lord, Trove.WARRIORS) + learned(lord, unit);
        if (unit.hero != null) return skill + Relic.HERO * lord.relic(Relic.HEART) + realm.thrones.boons.blessing(lord);
        if (unit.kind.isSpecial()) skill += Folk.GROWTH * (lord.age.ordinal() - 1);
        if (lord.folk == Folk.NORTH && unit.kind.isFoot()) skill += Folk.FOOT;
        if (lord.folk == Folk.LION && unit.kind.isRider()) skill += Folk.RIDER + (lord.hasSeat ? Folk.SCHOOL : 0);
        if (lord.folk == Folk.WOOD && unit.kind.isFoot() && unit.kind.reach > 0) skill += Folk.ARCHER + (lord.hasSeat ? Folk.SCHOOL : 0);
        return skill;
    }

    /** What the university adds to a hit. The animals do not go to school. */
    private static double learned(Lord lord, Unit unit) {
        if (unit.hero != null) return lord.gain(Research.SPARRING) + lord.gain(Research.AGE_OF_LEGENDS);
        if (unit.pet != null) return 0;
        Kind kind = unit.kind;
        Research own = kind.isRider() ? Research.SADDLES : kind.isShip() ? Research.NAVAL_GUNS : !kind.isFoot() ? null : kind.reach > 0 ? Research.LONG_RANGES : Research.FOOTWORK;
        return lord.atlas.good(Isle.FIRE) + lord.gain(Research.ART_OF_WAR) + (own == null ? 0 : lord.gain(own));
    }

    int armour(Unit unit) {
        Lord lord = lord(unit);
        int base = unit.hero != null ? unit.hero.armour() : unit.pet != null ? unit.pet.armour() : Foes.armour(unit);
        if (lord == null || !unit.kind.isSoldier()) return base;
        boolean hasPlate = unit.hero == null && unit.pet == null && !unit.kind.isShip();
        return base + lord.craft(Craft.MAIL) + (hasPlate ? lord.learned(Research.PLATE) : 0) + (has(lord, Talent.SHIELD, unit) ? SHIELD : 0) + (lord.folk == Folk.LION && unit.kind.isRider() ? Folk.RIDER_ARMOUR : 0) + realm.stable.knacks.armour(unit);
    }

    int damage(Unit unit, Unit enemy) {
        double strength = (attack(unit) + unit.kind.bonusAgainst(enemy.kind)) * realm.stable.knacks.soften(unit);
        if (isHunter(unit) && enemy.owner == Realm.WILD) strength *= 2;
        if (unit.hero != null) strength *= unit.hero.against(enemy.kind);
        if (enemy.owner == Realm.WILD) strength *= 1 + gain(unit, Research.MONSTER_LORE);
        return Math.max(1, (int) Math.round(strength) - armour(enemy));
    }

    private static boolean isHunter(Unit unit) {
        return unit.hero != null && unit.hero.champion.talent == Talent.HUNTER;
    }

    /** A hit on a monster in a dungeon. Without a monster it is the strength of a normal hit. */
    double blow(Unit unit, Kind foe) {
        return foe == null ? attack(unit) : (attack(unit) + unit.kind.bonusAgainst(foe)) * (isHunter(unit) ? 1.5 : 1) * (unit.hero == null ? 1 : unit.hero.against(foe));
    }

    /** The same for a group in a dungeon of the map. */
    double blow(Lord lord, Unit unit, Kind foe) {
        return blow(unit, foe) * (1 + lord.gain(Research.TORCHES));
    }

    /** Arrows are bad against walls, but a tent is only cloth. */
    int damage(Unit unit, Site site) {
        if (unit.reach() > 0 && !unit.kind.isHeavy() && site.structure != Structure.TENT) return unit.kind == Kind.GUNNER || unit.hero != null ? 2 : 1;
        double strength = (attack(unit) + unit.kind.bonusAgainstWalls()) * (1 + gain(unit, Research.SIEGE_CRAFT)) * realm.stable.knacks.batter(unit);
        if (unit.hero != null && unit.hero.champion.talent == Talent.BREAKER) strength *= 2;
        return Math.max(1, (int) Math.round(strength) - site.structure.armour() - (site.owner >= 0 ? realm.lords.get(site.owner).craft(Craft.WALLS) : 0));
    }

    int damage(Site site, Unit enemy) {
        Lord lord = realm.lords.get(site.owner);
        double archers = site.guards.isEmpty() ? 0 : ARCHER * site.guards.stream().filter(u -> u.kind.reach > 0).count() / site.guards.size();
        return Math.max(1, (int) Math.round((site.structure.arrows() + archers + 2 * lord.craft(Craft.WALLS)) * (1 + bonus(lord) + lord.gain(Research.GUNNERY)) * (site.structure.perk() == Perk.ARROWS ? 1 + Upgrades.bonus(site) : 1)) - armour(enemy));
    }

    double speed(Unit unit) {
        double base = unit.hero != null ? unit.hero.speed() : unit.kind.speed;
        Lord lord = lord(unit);
        if (lord == null) return base * realm.stable.knacks.slow(unit) * Foes.pace(unit);
        double more = Relic.WALK * lord.relic(Relic.SILK) + (lord.folk == Folk.SAND ? Folk.WALK : 0) + Museum.bonus(lord, Trove.TRAVELLERS) + (has(lord, Talent.SWIFT, unit) ? SWIFT : 0) + (unit.kind.isShip() ? lord.estate.sail : 0) + (realm.powers.has(Power.WIND, unit) ? Powers.WIND_WALK : 0) + lord.gain(walk(unit.kind)) + (unit.hero != null || unit.kind.canJoin() ? lord.atlas.good(Isle.BIRD) : 0);
        return base * (1 + more) * (realm.tales.isSick(unit) ? Tales.SICK_WALK : 1) * realm.stable.knacks.slow(unit);
    }

    private static Research walk(Kind kind) {
        return kind == Kind.VILLAGER ? Research.FOOTPATHS : kind.isShip() ? Research.NEW_SAILS : Research.MARCHING_SONGS;
    }

    /** Ticks for one piece of work. */
    int pace(Unit unit, Stuff stuff, int pace) {
        Lord lord = realm.lords.get(unit.owner);
        return (int) Math.round(pace / (1 + bonus(lord) + TOOLS * lord.craft(Craft.TOOLS) + (has(lord, Talent.STEWARD, unit) ? STEWARD : 0) + (realm.powers.has(Power.HARVEST, unit) ? Powers.HARVEST_WORK : 0) + (lord.feastUntil > realm.ticks() ? Goods.FEAST_BONUS : 0) + skill(lord, stuff) + learned(lord, unit, stuff) + Passes.work(lord) + realm.stable.knacks.work(unit)) / (realm.tales.isSick(unit) ? Tales.SICK_WORK : 1));
    }

    private static double skill(Lord lord, Stuff stuff) {
        return switch (stuff) {
            case FOOD -> lord.atlas.good(Isle.PALM) + Relic.FIELD * lord.relic(Relic.DISC) + (lord.folk == Folk.HEARTH ? Folk.FARM : 0) + Museum.bonus(lord, Trove.HARVEST);
            case WOOD -> Relic.FIELD * lord.relic(Relic.DISC) + (lord.folk == Folk.WOOD ? Folk.LUMBER : 0) + Museum.bonus(lord, Trove.HARVEST);
            case GOLD, STONE -> Relic.MINE * lord.relic(Relic.LAMP) + (lord.folk == Folk.STONE ? Folk.MINE : 0) + Museum.bonus(lord, Trove.KINGS);
        };
    }

    /** What the university adds to the work. Only a farmer has a job without something that grows on the map. */
    private static double learned(Lord lord, Unit unit, Stuff stuff) {
        return switch (stuff) {
            case FOOD -> lord.gain(Research.LAND_OF_PLENTY) + lord.gain(unit.jobGrowth == null ? Research.CROP_ROTATION : unit.jobGrowth == Growth.FISH ? Research.WIDE_NETS : Research.HUNTING_LORE);
            case WOOD -> lord.gain(Research.LAND_OF_PLENTY) + lord.gain(Research.FORESTRY);
            case GOLD -> lord.gain(Research.GILDED_AGE) + lord.gain(Research.DEEP_SHAFTS);
            case STONE -> lord.gain(Research.GILDED_AGE) + lord.gain(Research.QUARRY_WEDGES);
        };
    }

    /** The work of the farms of a town now, in percent. */
    int farm(Lord lord) {
        int more = realm.season == Season.WINTER ? lord.learned(Research.GREENHOUSES) : realm.season == Season.SUMMER ? lord.learned(Research.IRRIGATION) : 0;
        return Math.max(realm.skies.farm(), lord.estate.harvest) + more;
    }

    /** What a villager can carry. */
    int load(Unit unit) {
        Lord lord = realm.lords.get(unit.owner);
        return Labour.LOAD + CART * lord.craft(Craft.CARTS) + lord.learned(Research.STRONG_BACKS);
    }
}
