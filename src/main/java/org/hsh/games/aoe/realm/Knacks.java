package org.hsh.games.aoe.realm;

/**
 * What only one companion can do. {@link Beast} has the numbers of each stage. Only the player has companions, and one
 * helps only while it is on the map.
 */
final class Knacks {
    /** Near means this distance in tiles. */
    static final double NEAR = 6;
    static final int POISON_TICKS = 5 * Realm.TICKS_PER_SECOND;
    static final double BURP_RANGE = 4;
    static final int BURP_REST = 12 * Realm.TICKS_PER_SECOND;

    private final Realm realm;

    Knacks(Realm realm) {
        this.realm = realm;
    }

    /** The animal on the map, or null. */
    private Unit companion(Beast beast) {
        for (Pet pet : realm.lords.getFirst().pets) if (pet.beast == beast) return pet.unit == 0 ? null : realm.units.get(pet.unit);
        return null;
    }

    private static int amount(Unit companion) {
        return companion.pet.beast.amount(companion.pet.stage());
    }

    private static boolean isNear(Unit one, Unit two) {
        return Math.hypot(one.x - two.x, one.y - two.y) <= NEAR;
    }

    /** The number of this animal, if it is near a unit of the player on the map. 0 if not. */
    private int beside(Beast beast, Unit unit) {
        Unit companion = unit.owner == Realm.PLAYER ? companion(beast) : null;
        return companion != null && realm.units.get(unit.id) == unit && isNear(companion, unit) ? amount(companion) : 0;
    }

    /** The number of this animal, if it follows this hero. 0 if not. */
    private int with(Beast beast, Lord lord, Hero hero) {
        Unit companion = lord.id == Realm.PLAYER ? companion(beast) : null;
        return companion != null && companion.pet.master == hero.champion ? amount(companion) : 0;
    }

    /** The number of this animal, for itself, its hero and the squad of its hero. 0 for all others. */
    private int inSquad(Beast beast, Unit unit) {
        Unit companion = unit.owner == Realm.PLAYER ? companion(beast) : null;
        if (companion == null) return 0;
        Hero hero = realm.lords.getFirst().hero(companion.pet.master);
        Unit leader = hero == null ? null : realm.units.get(hero.unit);
        boolean isOne = unit == companion || unit == leader || leader != null && leader.squad != 0 && unit.squad == leader.squad;
        return isOne ? amount(companion) : 0;
    }

    int armour(Unit unit) {
        return beside(Beast.UNICORN, unit);
    }

    double work(Unit unit) {
        return unit.kind == Kind.VILLAGER ? beside(Beast.BADGER, unit) / 100.0 : 0;
    }

    int sight(Unit unit) {
        return inSquad(Beast.LYNX, unit);
    }

    double batter(Unit unit) {
        return 1 + inSquad(Beast.RAM, unit) / 100.0;
    }

    double slow(Unit unit) {
        Unit serpent = unit.owner == Realm.PLAYER ? null : companion(Beast.SERPENT);
        boolean isSlow = serpent != null && isNear(serpent, unit) && realm.isEnemy(Realm.PLAYER, unit.owner);
        return isSlow ? 1 - amount(serpent) / 100.0 : 1;
    }

    /** An enemy of the player near the hearth cat hits softer. */
    double soften(Unit unit) {
        Unit soot = unit.owner == Realm.PLAYER ? null : companion(Beast.SOOT);
        return soot != null && isNear(soot, unit) && realm.isEnemy(Realm.PLAYER, unit.owner) ? 1 - amount(soot) / 100.0 : 1;
    }

    /** A boar that is hurt hits harder. */
    double rage(Unit unit) {
        if (unit.pet == null || unit.pet.beast != Beast.BOAR) return 1;
        return 1 + amount(unit) / 100.0 * (1 - (double) unit.hp / unit.maxHp());
    }

    /** The time until a hero can use the power again. */
    int rest(Lord lord, Hero hero, int ticks) {
        return ticks * (100 - with(Beast.FOX, lord, hero)) / 100;
    }

    int lesson(Lord lord, Hero hero, int lesson) {
        return lesson * (100 + with(Beast.OWL, lord, hero)) / 100;
    }

    /** An animal was near a victory of its town. */
    void won(Lord lord, Pet pet, int lesson) {
        if (pet.beast == Beast.RAVEN) lord.stock[Stuff.GOLD.ordinal()] += pet.beast.amount(pet.stage());
        realm.stable.teach(lord, pet, lesson);
    }

    /** The part of a hit that is left for the unit. A tortoise takes the rest for its hero. */
    int guard(Unit unit, int damage) {
        if (unit.hero == null || unit.owner != Realm.PLAYER) return damage;
        Unit tortoise = companion(Beast.TORTOISE);
        if (tortoise == null || tortoise.pet.master != unit.hero.champion || !isNear(tortoise, unit)) return damage;
        int part = damage * amount(tortoise) / 100;
        tortoise.hp -= part;
        if (tortoise.hp <= 0) realm.remove(tortoise);
        return damage - part;
    }

    /** True if a phoenix lifts its hero up again. Then it goes to the stable to rest. */
    boolean rises(Unit unit) {
        if (unit.hero == null || unit.owner != Realm.PLAYER) return false;
        Unit phoenix = companion(Beast.PHOENIX);
        if (phoenix == null || phoenix.pet.master != unit.hero.champion || !isNear(phoenix, unit)) return false;
        unit.hp = unit.maxHp() * amount(phoenix) / 100;
        realm.lords.getFirst().tell(Notice.Tone.GOOD, unit.hero.champion.label + " stands up again in the fire of the phoenix.", unit.x, unit.y);
        realm.remove(phoenix);
        return true;
    }

    void bite(Unit by, Unit enemy) {
        if (by.pet == null || by.pet.beast != Beast.TOAD) return;
        by.pet.victim = enemy.id;
        by.pet.victimUntil = realm.ticks() + POISON_TICKS;
    }

    /** One time each second. */
    void check(Lord lord) {
        for (Pet pet : lord.pets) if (pet.beast == Beast.TOAD && pet.victimUntil >= realm.ticks()) poison(pet);
        Unit golem = companion(Beast.GOLEM);
        if (golem != null) repair(golem);
        Unit grumbler = companion(Beast.GRUMBLER);
        if (grumbler != null && realm.ticks() >= grumbler.pet.burpAt) burp(grumbler);
    }

    private void poison(Pet toad) {
        Unit victim = realm.units.get(toad.victim);
        if (victim == null || !realm.isEnemy(Realm.PLAYER, victim.owner)) return;
        realm.battle().hit(victim, toad.beast.amount(toad.stage()), null, Realm.PLAYER, toad.unit);
    }

    private void repair(Unit golem) {
        for (Site site : realm.census.sites(Realm.PLAYER)) {
            if (site.owner != Realm.PLAYER || !site.isReady || site.hp >= site.most || Realm.gap(golem, site.x, site.y, site.structure.size) > NEAR) continue;
            site.hp = Math.min(site.most, site.hp + amount(golem));
        }
    }

    private void burp(Unit grumbler) {
        for (Unit enemy : realm.census.near(grumbler.x, grumbler.y, BURP_RANGE)) {
            if (enemy.kind == Kind.DEER || !realm.isEnemy(Realm.PLAYER, enemy.owner) || realm.isWarded(Realm.PLAYER, enemy.x, enemy.y)) continue;
            int ticks = amount(grumbler) * Realm.TICKS_PER_SECOND;
            enemy.frozenUntil = Math.max(enemy.frozenUntil, realm.ticks() + (Boss.of(enemy.kind) != null ? ticks / 4 : ticks));
            realm.shots.add(new Realm.Shot(realm.ticks(), grumbler.x, grumbler.y, enemy.x, enemy.y, Kind.GRUMBLER));
            grumbler.pet.burpAt = realm.ticks() + BURP_REST;
        }
    }
}
