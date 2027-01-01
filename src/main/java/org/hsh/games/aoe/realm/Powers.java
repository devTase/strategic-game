package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** The powers of the heroes: who gets hurt, who gets help, and for how long. */
final class Powers {
    static final double HARVEST_WORK = 1;
    static final double WIND_WALK = .6;
    static final double WALL_PART = .5;
    static final double BANNER_HIT = .4;
    private static final double MEND_PART = .35;
    private static final double PRAYER_PART = .45;

    /** The damage of a power for each point of the attack of the hero. */
    private static final double VOLLEY = .8;
    private static final double GOLD = 5;
    private static final double FROST = 1;
    private static final double QUAKE = 1.2;
    private static final double QUAKE_SITE = 7;
    private static final double STORM = 2.4;
    private static final double DAWN = 1.8;
    private static final double DAWN_PART = .4;
    private static final double REAP = 2.2;
    private static final double REAP_PART = .5;
    private static final double METEOR = 5;
    private static final double METEOR_SITE = 12;
    private static final double ROOTS = .5;
    private static final double EMBERS = .55;
    private static final double EMBERS_SITE = 1.6;

    private static final int VOLLEY_TICKS = 6;
    /** Roots and fire hurt each second, and the star needs one to fall. */
    private static final int BURN_TICKS = 10;
    static final double VOLLEY_RANGE = 3;
    private static final int STORM_TARGETS = 7;
    /** The gold for each point of damage of the golden strike. */
    private static final double GOLD_PART = .3;
    /** A boss is free again after this part of the time. */
    private static final double BOSS_HOLD = .25;

    /** It is worth a power if so many people get something from it. A boss counts as this many enemies, and a hero as two. */
    static final int WORTH = 3;
    private static final int WORTH_WORK = 6;
    private static final double HURT = .6;
    private static final double DAMAGED = .75;

    private final Realm realm;

    Powers(Realm realm) {
        this.realm = realm;
    }

    // --- What goes on now

    /** True if a power of its own town helps this unit now. */
    boolean has(Power power, Unit unit) {
        for (Spell spell : realm.spells) {
            if (spell.power != power || spell.owner != unit.owner || realm.ticks() - spell.at >= power.ticks) continue;
            if (Math.hypot(spell.x - unit.x, spell.y - unit.y) <= power.range && realm.units.get(unit.id) == unit) return true;
        }
        return false;
    }

    boolean isHeld(Unit unit) {
        return unit.heldUntil > realm.ticks();
    }

    boolean isFrozen(Unit unit) {
        return unit.frozenUntil > realm.ticks();
    }

    void advance() {
        if (realm.spells.isEmpty()) return;
        for (Spell spell : List.copyOf(realm.spells)) {
            int age = realm.ticks() - spell.at;
            Unit hero = realm.units.get(spell.hero);
            if (age >= spell.power.shown() || hero == null && isWithHero(spell.power)) {
                realm.spells.remove(spell);
                continue;
            }
            if (isWithHero(spell.power)) {
                spell.x = hero.x;
                spell.y = hero.y;
            }
            goOn(spell, hero, age);
        }
    }

    /** What a power does after its first moment. The hero can be null, because arrows fall without it too. */
    private void goOn(Spell spell, Unit hero, int age) {
        boolean isBurning = age % BURN_TICKS == 0 && age < spell.power.ticks;
        if (spell.power == Power.VOLLEY && age % VOLLEY_TICKS == 0) strikeAll(spell, hero, VOLLEY_RANGE, VOLLEY);
        if (spell.power == Power.ROOTS && isBurning) strikeAll(spell, hero, spell.power.range, ROOTS);
        if (spell.power == Power.EMBERS && isBurning) {
            strikeAll(spell, hero, spell.power.range, EMBERS);
            shake(spell, hero, spell.power.range, EMBERS_SITE);
        }
        if (spell.power == Power.METEOR && age == BURN_TICKS) {
            strikeAll(spell, hero, VOLLEY_RANGE, METEOR);
            if (hero != null) shake(spell, hero, VOLLEY_RANGE, METEOR_SITE);
        }
    }

    private void strikeAll(Spell spell, Unit hero, double range, double part) {
        for (Unit enemy : enemies(spell.owner, spell.x, spell.y, range)) strike(spell, hero, enemy, part);
    }

    private static boolean isWithHero(Power power) {
        return power == Power.HARVEST || power == Power.WIND || power == Power.WALL || power == Power.BANNER || power == Power.EMBERS;
    }

    // --- The order

    Reply use(Lord lord, Champion champion) {
        Hero hero = lord.hero(champion);
        if (hero == null) return Reply.no("This hero is not in your town.");
        Unit unit = realm.units.get(hero.unit);
        if (unit == null) return Reply.no(champion.label + " is not on the map.");
        int left = hero.powerAt - realm.ticks();
        if (left > 0) return Reply.no(champion.label + " needs " + (left + Realm.TICKS_PER_SECOND - 1) / Realm.TICKS_PER_SECOND + " more seconds.");
        if (isFrozen(unit)) return Reply.no(champion.label + " cannot move now.");
        if (!canHelp(unit)) return Reply.no(champion.power.nobody + ".");
        hero.powerAt = realm.ticks() + realm.stable.knacks.rest(lord, hero, (int) Math.round(champion.power.rest / (1 + hero.sum(Buff.HASTE) / 100.0 + lord.gain(Research.FOCUS))));
        Spell spell = new Spell(champion.power, unit, realm.ticks(), realm.might.blow(unit, null));
        realm.spells.add(spell);
        start(spell, unit, lord);
        return Reply.OK;
    }

    private void start(Spell spell, Unit hero, Lord lord) {
        switch (spell.power) {
            case HARVEST, WIND, WALL, BANNER -> {
                // These have no first moment: has() tells who gets the help.
            }
            case MEND -> repair(spell, hero);
            case PRAYER -> heal(spell, hero, PRAYER_PART);
            case SNARE -> enemies(hero, spell.power.range).forEach(u -> hold(spell, u, false));
            case FROST -> freeze(spell, hero, FROST);
            case QUAKE -> {
                freeze(spell, hero, QUAKE);
                shake(spell, hero, spell.power.range, QUAKE_SITE);
            }
            case VOLLEY, METEOR -> aim(spell, hero);
            case GOLD -> rob(spell, hero, lord);
            case STORM -> strongest(hero).stream().limit(STORM_TARGETS).forEach(u -> strike(spell, hero, u, STORM));
            default -> wonder(spell, hero, lord);
        }
    }

    /** The first moment of the powers of the mythic heroes. */
    private void wonder(Spell spell, Unit hero, Lord lord) {
        switch (spell.power) {
            case DAWN -> {
                heal(spell, hero, DAWN_PART);
                strikeAll(spell, hero, spell.power.range, DAWN);
            }
            case REAP -> reap(spell, hero);
            case ROOTS -> enemies(hero, spell.power.range).forEach(u -> hold(spell, u, false));
            case HOURGLASS -> {
                enemies(hero, spell.power.range).forEach(u -> hold(spell, u, true));
                wake(hero, lord);
            }
            default -> {
                // The fire has no first moment: goOn() burns.
            }
        }
    }

    private void reap(Spell spell, Unit hero) {
        int taken = 0;
        for (Unit enemy : enemies(hero, spell.power.range)) {
            int before = enemy.hp;
            strike(spell, hero, enemy, REAP);
            taken += before - Math.max(0, enemy.hp);
        }
        hero.hp = Math.min(hero.maxHp(), hero.hp + (int) (taken * REAP_PART));
    }

    /** The other heroes near can use their powers again. */
    private void wake(Unit hero, Lord lord) {
        for (Hero other : lord.heroes) {
            Unit unit = realm.units.get(other.unit);
            if (unit != null && unit != hero && Math.hypot(unit.x - hero.x, unit.y - hero.y) <= Power.HOURGLASS.range) other.powerAt = realm.ticks();
        }
    }

    private void repair(Spell spell, Unit hero) {
        for (Site site : damaged(hero, 1)) {
            site.hp = Math.min(site.most, site.hp + (int) Math.round(site.most * MEND_PART));
            spell.mark(site.centreX(), site.centreY());
        }
    }

    private void heal(Spell spell, Unit hero, double part) {
        for (Unit unit : hurt(hero, 1)) {
            unit.hp = Math.min(unit.maxHp(), unit.hp + (int) Math.round(unit.maxHp() * part));
            spell.mark(unit.x, unit.y);
        }
    }

    private void freeze(Spell spell, Unit hero, double part) {
        for (Unit enemy : enemies(hero, spell.power.range)) {
            hold(spell, enemy, true);
            strike(spell, hero, enemy, part);
        }
    }

    private void shake(Spell spell, Unit hero, double range, double part) {
        int damage = (int) Math.round(spell.strength * part);
        for (Site site : enemySites(spell.owner, spell.x, spell.y, range)) realm.battle().hit(site, hero, Math.max(1, damage - site.structure.armour()));
    }

    /** The arrows and the star come down where the most enemies are. */
    private void aim(Spell spell, Unit hero) {
        Unit middle = crowded(hero);
        spell.x = middle.x;
        spell.y = middle.y;
    }

    private void rob(Spell spell, Unit hero, Lord lord) {
        Unit enemy = strongest(hero).getFirst();
        int before = enemy.hp;
        strike(spell, hero, enemy, GOLD);
        lord.stock[Stuff.GOLD.ordinal()] += Math.ceil((before - Math.max(0, enemy.hp)) * GOLD_PART);
    }

    private void strike(Spell spell, Unit hero, Unit enemy, double part) {
        if (enemy.hp <= 0) return;
        if (spell.power != Power.VOLLEY && spell.power != Power.EMBERS && spell.power != Power.ROOTS) spell.mark(enemy.x, enemy.y);
        realm.battle().hit(enemy, Math.max(1, (int) Math.round(spell.strength * part) - realm.might.armour(enemy)), hero, spell.owner, spell.hero);
    }

    private void hold(Spell spell, Unit enemy, boolean isFrozen) {
        int until = realm.ticks() + (int) (spell.power.ticks * (Boss.of(enemy.kind) != null ? BOSS_HOLD : 1));
        enemy.heldUntil = Math.max(enemy.heldUntil, until);
        if (isFrozen) enemy.frozenUntil = Math.max(enemy.frozenUntil, until);
        spell.held.add(enemy.id);
    }

    // --- Who is near

    private List<Unit> enemies(Unit hero, double range) {
        return enemies(hero.owner, hero.x, hero.y, range);
    }

    private List<Unit> enemies(int owner, double x, double y, double range) {
        List<Unit> all = new ArrayList<>();
        for (Unit unit : realm.units.values()) {
            if (Math.abs(unit.x - x) > range || Math.hypot(unit.x - x, unit.y - y) > range || unit.kind == Kind.DEER || unit.kind == Kind.LURKER || Foes.areApart(owner, null, unit)) continue;
            if (realm.isEnemy(owner, unit.owner) && realm.isVisible(owner, unit.x, unit.y) && !realm.isWarded(owner, unit.x, unit.y)) all.add(unit);
        }
        return all;
    }

    /** The one with the most health comes first, so a boss is never forgotten. */
    private List<Unit> strongest(Unit hero) {
        return enemies(hero, hero.hero.champion.power.range).stream().sorted(Comparator.comparingInt((Unit u) -> -u.hp).thenComparingInt(u -> u.id)).toList();
    }

    private Unit crowded(Unit hero) {
        List<Unit> all = enemies(hero, hero.hero.champion.power.range);
        return all.stream().max(Comparator.comparingInt(u -> all.stream().filter(o -> Math.hypot(o.x - u.x, o.y - u.y) <= VOLLEY_RANGE).mapToInt(Powers::weight).sum())).orElseThrow();
    }

    private List<Site> enemySites(Unit hero) {
        return enemySites(hero.owner, hero.x, hero.y, hero.hero.champion.power.range);
    }

    private List<Site> enemySites(int owner, double x, double y, double range) {
        return realm.sites.values().stream().filter(s -> !s.structure.isEternal() && realm.isEnemy(owner, s.owner) && gap(x, y, s) <= range)
                .filter(s -> realm.isVisible(owner, s.centreX(), s.centreY()) && !realm.isWarded(owner, s.centreX(), s.centreY())).toList();
    }

    private static double gap(double x, double y, Site site) {
        double dx = Math.max(Math.max(site.x - x, x - site.x - site.structure.size), 0);
        double dy = Math.max(Math.max(site.y - y, y - site.y - site.structure.size), 0);
        return Math.hypot(dx, dy);
    }

    private Stream<Unit> own(Unit hero) {
        return realm.census.units(hero.owner).stream().filter(u -> u.owner == hero.owner && Math.hypot(u.x - hero.x, u.y - hero.y) <= hero.hero.champion.power.range);
    }

    private List<Unit> hurt(Unit hero, double part) {
        return own(hero).filter(u -> u.kind.isAlive() && u.hp < u.maxHp() * part).toList();
    }

    private List<Site> damaged(Unit hero, double part) {
        return realm.census.sites(hero.owner).stream().filter(s -> s.owner == hero.owner && s.isReady && s.hp < s.most * part && Realm.gap(hero, s.x, s.y, s.structure.size) <= Power.MEND.range).toList();
    }

    private static int weight(Unit unit) {
        if (Boss.of(unit.kind) != null) return WORTH;
        return unit.hero != null ? 2 : 1;
    }

    private boolean canHelp(Unit hero) {
        return switch (hero.hero.champion.power) {
            case HARVEST -> own(hero).anyMatch(u -> u.kind == Kind.VILLAGER);
            case MEND -> !damaged(hero, 1).isEmpty();
            case PRAYER -> !hurt(hero, 1).isEmpty();
            case WIND, WALL, BANNER -> true;
            case QUAKE, EMBERS -> !enemies(hero, hero.hero.champion.power.range).isEmpty() || !enemySites(hero).isEmpty();
            case DAWN -> !hurt(hero, 1).isEmpty() || !enemies(hero, Power.DAWN.range).isEmpty();
            case SNARE, VOLLEY, GOLD, FROST, STORM, REAP, METEOR, ROOTS, HOURGLASS -> !enemies(hero, hero.hero.champion.power.range).isEmpty();
        };
    }

    /** True if now is a good moment for the power of this hero. The page shows it, and a rival waits for it. */
    boolean isWorth(Hero hero) {
        Unit unit = realm.units.get(hero.unit);
        if (unit == null || hero.powerAt > realm.ticks() || isFrozen(unit)) return false;
        double range = hero.champion.power.range;
        return switch (hero.champion.power) {
            case HARVEST -> own(unit).filter(u -> u.kind == Kind.VILLAGER && u.task == Task.GATHER).count() >= WORTH_WORK;
            case MEND -> !damaged(unit, DAMAGED).isEmpty();
            case PRAYER -> hurt(unit, HURT).size() >= WORTH;
            case WIND, WALL, BANNER -> own(unit).filter(u -> u.kind.isSoldier()).count() >= WORTH && isCrowd(unit, range);
            case QUAKE, EMBERS -> isCrowd(unit, range) || !enemySites(unit).isEmpty();
            case DAWN -> isCrowd(unit, range) || hurt(unit, HURT).size() >= WORTH;
            case GOLD -> strongest(unit).stream().anyMatch(u -> u.hp >= spareless(unit));
            case SNARE, VOLLEY, FROST, STORM, REAP, METEOR, ROOTS, HOURGLASS -> isCrowd(unit, range);
        };
    }

    /** The golden strike is too good for a wolf. */
    private double spareless(Unit hero) {
        return realm.might.blow(hero, null) * GOLD / 2;
    }

    private boolean isCrowd(Unit hero, double range) {
        return enemies(hero, range).stream().mapToInt(Powers::weight).sum() >= WORTH;
    }
}
