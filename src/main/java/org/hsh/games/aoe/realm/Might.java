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

    private double bonus(Lord lord) {
        return (lord.age.bonus + (lord.hasMonument ? MONUMENT_BONUS : 0)) / 100.0 + lord.glory;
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
        if (unit.horde > 0) base *= Siege.strength(realm.lords.getFirst().age);
        if (lord == null || !unit.kind.isSoldier()) return base;
        base += lord.craft(unit.reach() > 0 ? Craft.POINTS : Craft.BLADES);
        return base * (1 + bonus(lord) + (has(lord, Talent.BANNER, unit) ? BANNER : 0) + (isLed(lord, unit) ? LED : 0) + (realm.powers.has(Power.BANNER, unit) ? Powers.BANNER_HIT : 0) + (lord.drumsUntil > realm.ticks() ? Goods.DRUMS_BONUS : 0) + skill(lord, unit));
    }

    /** What the people of the town and its relics add to a hit. */
    private double skill(Lord lord, Unit unit) {
        double skill = Relic.HIT * lord.relic(Relic.CROWN) + Museum.bonus(lord, Trove.WARRIORS);
        if (unit.hero != null) return skill + Relic.HERO * lord.relic(Relic.HEART);
        if (unit.kind.isSpecial()) skill += Folk.GROWTH * (lord.age.ordinal() - 1);
        if (lord.folk == Folk.NORTH && unit.kind.isFoot()) skill += Folk.FOOT;
        if (lord.folk == Folk.LION && unit.kind.isRider()) skill += Folk.RIDER + (lord.hasSeat ? Folk.SCHOOL : 0);
        if (lord.folk == Folk.WOOD && unit.kind.isFoot() && unit.kind.reach > 0) skill += Folk.ARCHER + (lord.hasSeat ? Folk.SCHOOL : 0);
        return skill;
    }

    int armour(Unit unit) {
        Lord lord = lord(unit);
        int base = unit.hero != null ? unit.hero.armour() : unit.pet != null ? unit.pet.armour() : unit.kind.armour;
        if (lord == null || !unit.kind.isSoldier()) return base;
        return base + lord.craft(Craft.MAIL) + (has(lord, Talent.SHIELD, unit) ? SHIELD : 0) + (lord.folk == Folk.LION && unit.kind.isRider() ? Folk.RIDER_ARMOUR : 0);
    }

    int damage(Unit unit, Unit enemy) {
        double strength = attack(unit) + unit.kind.bonusAgainst(enemy.kind);
        if (isHunter(unit) && enemy.owner == Realm.WILD) strength *= 2;
        if (unit.hero != null) strength *= unit.hero.against(enemy.kind);
        return Math.max(1, (int) Math.round(strength) - armour(enemy));
    }

    private static boolean isHunter(Unit unit) {
        return unit.hero != null && unit.hero.champion.talent == Talent.HUNTER;
    }

    /** A hit on a monster in a dungeon. Without a monster it is the strength of a normal hit. */
    double blow(Unit unit, Kind foe) {
        return foe == null ? attack(unit) : (attack(unit) + unit.kind.bonusAgainst(foe)) * (isHunter(unit) ? 1.5 : 1) * (unit.hero == null ? 1 : unit.hero.against(foe));
    }

    /** Arrows are bad against walls, but a tent is only cloth. */
    int damage(Unit unit, Site site) {
        if (unit.reach() > 0 && !unit.kind.isHeavy() && site.structure != Structure.TENT) return unit.kind == Kind.GUNNER || unit.hero != null ? 2 : 1;
        double strength = attack(unit) + unit.kind.bonusAgainstWalls();
        if (unit.hero != null && unit.hero.champion.talent == Talent.BREAKER) strength *= 2;
        return Math.max(1, (int) Math.round(strength) - site.structure.armour() - (site.owner >= 0 ? realm.lords.get(site.owner).craft(Craft.WALLS) : 0));
    }

    int damage(Site site, Unit enemy) {
        Lord lord = realm.lords.get(site.owner);
        double archers = site.guards.isEmpty() ? 0 : ARCHER * site.guards.stream().filter(u -> u.kind.reach > 0).count() / site.guards.size();
        return Math.max(1, (int) Math.round((site.structure.arrows() + archers + 2 * lord.craft(Craft.WALLS)) * (1 + bonus(lord)) * (site.structure.perk() == Perk.ARROWS ? 1 + Upgrades.bonus(site) : 1)) - armour(enemy));
    }

    double speed(Unit unit) {
        double base = unit.hero != null ? unit.hero.speed() : unit.kind.speed;
        Lord lord = lord(unit);
        if (lord == null) return base;
        double more = Relic.WALK * lord.relic(Relic.SILK) + (lord.folk == Folk.SAND ? Folk.WALK : 0) + Museum.bonus(lord, Trove.TRAVELLERS) + (has(lord, Talent.SWIFT, unit) ? SWIFT : 0) + (unit.kind.isShip() ? lord.estate.sail : 0) + (realm.powers.has(Power.WIND, unit) ? Powers.WIND_WALK : 0);
        return base * (1 + more) * (realm.tales.isSick(unit) ? Tales.SICK_WALK : 1);
    }

    /** Ticks for one piece of work. */
    int pace(Unit unit, Stuff stuff, int pace) {
        Lord lord = lord(unit);
        return (int) Math.round(pace / (1 + bonus(lord) + TOOLS * lord.craft(Craft.TOOLS) + (has(lord, Talent.STEWARD, unit) ? STEWARD : 0) + (realm.powers.has(Power.HARVEST, unit) ? Powers.HARVEST_WORK : 0) + (lord.feastUntil > realm.ticks() ? Goods.FEAST_BONUS : 0) + skill(lord, stuff)) / (realm.tales.isSick(unit) ? Tales.SICK_WORK : 1));
    }

    private static double skill(Lord lord, Stuff stuff) {
        return switch (stuff) {
            case FOOD -> Relic.FIELD * lord.relic(Relic.DISC) + (lord.folk == Folk.HEARTH ? Folk.FARM : 0) + Museum.bonus(lord, Trove.HARVEST);
            case WOOD -> Relic.FIELD * lord.relic(Relic.DISC) + (lord.folk == Folk.WOOD ? Folk.LUMBER : 0) + Museum.bonus(lord, Trove.HARVEST);
            case GOLD, STONE -> Relic.MINE * lord.relic(Relic.LAMP) + (lord.folk == Folk.STONE ? Folk.MINE : 0) + Museum.bonus(lord, Trove.KINGS);
        };
    }

    /** What a villager can carry. */
    int load(Unit unit) {
        return Labour.LOAD + CART * lord(unit).craft(Craft.CARTS);
    }
}
