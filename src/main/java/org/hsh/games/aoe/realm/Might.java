package org.hsh.games.aoe.realm;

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
        return (lord.age.bonus + (lord.hasMonument ? MONUMENT_BONUS : 0)) / 100.0;
    }

    /** True if a hero with this talent is near the unit. A hero is near itself. */
    private boolean has(Lord lord, Talent talent, Unit unit) {
        for (Hero hero : lord.heroes) {
            if (hero.unit <= 0 || hero.champion.talent != talent) continue;
            Unit place = realm.units.get(hero.unit);
            if (place != null && Math.hypot(place.x - unit.x, place.y - unit.y) <= Talent.RANGE) return true;
        }
        return false;
    }

    private boolean isLed(Lord lord, Unit unit) {
        if (unit.squad == 0 || unit.hero != null) return false;
        for (Hero hero : lord.heroes) {
            Unit place = hero.unit > 0 ? realm.units.get(hero.unit) : null;
            if (place != null && place.squad == unit.squad && Math.hypot(place.x - unit.x, place.y - unit.y) <= Talent.RANGE) return true;
        }
        return false;
    }

    private double attack(Unit unit) {
        Lord lord = lord(unit);
        double base = unit.hero != null ? unit.hero.attack() : unit.kind.attack;
        if (lord == null || !unit.kind.isSoldier()) return base;
        base += lord.craft(unit.reach() > 0 ? Craft.POINTS : Craft.BLADES);
        return base * (1 + bonus(lord) + (has(lord, Talent.BANNER, unit) ? BANNER : 0) + (isLed(lord, unit) ? LED : 0) + (lord.drumsUntil > realm.ticks() ? Goods.DRUMS_BONUS : 0));
    }

    int armour(Unit unit) {
        Lord lord = lord(unit);
        int base = unit.hero != null ? unit.hero.armour() : unit.kind.armour;
        if (lord == null || !unit.kind.isSoldier()) return base;
        return base + lord.craft(Craft.MAIL) + (has(lord, Talent.SHIELD, unit) ? SHIELD : 0);
    }

    int damage(Unit unit, Unit enemy) {
        double strength = attack(unit) + unit.kind.bonusAgainst(enemy.kind);
        if (unit.hero != null && unit.hero.champion.talent == Talent.HUNTER && enemy.owner == Realm.WILD) strength *= 2;
        return Math.max(1, (int) Math.round(strength) - armour(enemy));
    }

    /** Arrows are bad against walls, but a tent is only cloth. */
    int damage(Unit unit, Site site) {
        if (unit.reach() > 0 && !unit.kind.isMachine() && site.structure != Structure.TENT) return unit.kind == Kind.GUNNER || unit.hero != null ? 2 : 1;
        double strength = attack(unit) + unit.kind.bonusAgainstWalls();
        if (unit.hero != null && unit.hero.champion.talent == Talent.BREAKER) strength *= 2;
        return Math.max(1, (int) Math.round(strength) - site.structure.armour() - (site.owner >= 0 ? realm.lords.get(site.owner).craft(Craft.WALLS) : 0));
    }

    int damage(Site site, Unit enemy) {
        Lord lord = realm.lords.get(site.owner);
        double archers = site.guards.isEmpty() ? 0 : ARCHER * site.guards.stream().filter(u -> u.kind.reach > 0).count() / site.guards.size();
        return Math.max(1, (int) Math.round((site.structure.arrows() + archers + 2 * lord.craft(Craft.WALLS)) * (1 + bonus(lord))) - armour(enemy));
    }

    double speed(Unit unit) {
        double base = unit.hero != null ? unit.hero.speed() : unit.kind.speed;
        Lord lord = lord(unit);
        return lord != null && has(lord, Talent.SWIFT, unit) ? base * (1 + SWIFT) : base;
    }

    /** Ticks for one piece of work. */
    int pace(Unit unit, int pace) {
        Lord lord = lord(unit);
        return (int) Math.round(pace / (1 + bonus(lord) + TOOLS * lord.craft(Craft.TOOLS) + (has(lord, Talent.STEWARD, unit) ? STEWARD : 0) + (lord.feastUntil > realm.ticks() ? Goods.FEAST_BONUS : 0)));
    }

    /** What a villager can carry. */
    int load(Unit unit) {
        return Labour.LOAD + CART * lord(unit).craft(Craft.CARTS);
    }
}
