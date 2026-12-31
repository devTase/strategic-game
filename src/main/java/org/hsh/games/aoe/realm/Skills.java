package org.hsh.games.aoe.realm;

import java.util.function.ToDoubleFunction;

/** How good the battalions of a war are. What the town can do comes from {@link Might}, and the hero adds the rest. */
record Skills(Realm realm, Lord lord) {
    /** Armour makes a hit weaker by this part. */
    private static final double ARMOUR = .05;
    /** A hero with so much attack or health adds {@link #LED}. Two times the bonus needs four times as much. */
    private static final double ATTACK = 20;
    private static final double HEALTH = 300;
    private static final double LED = .1;
    private static final double BANNER = .12;
    private static final double SHIELD = .12;
    private static final double SWIFT = .2;
    private static final double STEWARD = 1.3;
    private static final double HUNTER = .15;
    private static final double BREAKER = .06;
    /** The feat of a hero of each rarity, compared with a common one. */
    private static final double[] ZEAL = {1, 1.1, 1.25, 1.4, 1.7};
    /** A normal enemy has the crafts and the leaders of a normal town of this age. */
    private static final double ENEMY_CRAFT = .15;
    private static final double ENEMY_LEADER = .11;
    private static final int ENEMY_ARMOUR = 2;
    private static final double FIT = .8;
    /** Nobody knows before how good each battalion of the enemy is. */
    private static final double SPREAD = .1;

    Corps.Skill own(Battalion battalion, Kind kind, War war) {
        Unit plain = new Unit(-1, lord.id, kind, -1000, -1000);
        double hit = realm.might.blow(plain, null) / kind.attack;
        double guard = 1 + ARMOUR * (realm.might.armour(plain) - kind.armour);
        Hero hero = battalion.hero == null ? null : lord.hero(battalion.hero);
        if (hero == null) return new Corps.Skill(hit, guard, 1, 1, 0);
        Talent talent = hero.champion.talent;
        double more = 1 + LED * Math.sqrt(hero.attack() / ATTACK) + anger(talent, war);
        double harder = 1 + LED * Math.sqrt(hero.hp() / HEALTH) + (talent == Talent.SHIELD ? SHIELD : 0);
        double pace = hero.speed() / Kind.HERO.speed + (talent == Talent.SWIFT ? SWIFT : 0);
        return new Corps.Skill(hit * more, guard * harder, pace, talent == Talent.STEWARD ? STEWARD : 1, ZEAL[hero.champion.rarity.ordinal()]);
    }

    private static double anger(Talent talent, War war) {
        return switch (talent) {
            case BANNER -> BANNER;
            case BREAKER -> BREAKER;
            case HUNTER -> war.menace != null ? HUNTER : 0;
            default -> 0;
        };
    }

    Corps.Skill enemy(War war) {
        double skill = war.odds.skill * (war.menace == null ? 1 : war.menace.skill / war.menace.crowd) * (1 + SPREAD * (2 * war.luck.nextDouble() - 1));
        double hit = fit(war, (1 + lord.age.bonus / 100.0 + ENEMY_CRAFT) * (1 + ENEMY_LEADER), Corps.Skill::hit) * skill;
        double guard = fit(war, (1 + ARMOUR * ENEMY_ARMOUR) * (1 + ENEMY_LEADER), Corps.Skill::guard) * skill;
        return new Corps.Skill(hit, guard, 1, war.menace == null ? 1 : war.menace.heart, leads(war) ? 1 : 0);
    }

    /** A fair enemy has as many leaders as the army of the player. An easy one has none, and in a hard one everybody has one. */
    private static boolean leads(War war) {
        long own = war.corps.stream().filter(c -> c.side == 0 && c.hero != null).count();
        long others = war.corps.stream().filter(c -> c.side == 1).count();
        return war.odds == Odds.HARD || war.odds == Odds.FAIR && others < own;
    }

    /** Most of the skill of the enemy fits the army that it meets, and the rest is the one of a normal town. So a better army wins more, but not always. */
    private static double fit(War war, double normal, ToDoubleFunction<Corps.Skill> part) {
        double own = war.corps.stream().filter(c -> c.side == 0).mapToDouble(c -> part.applyAsDouble(c.skill)).average().orElse(normal);
        return Math.pow(own, FIT) * Math.pow(normal, 1 - FIT);
    }

    /** What the talent of a hero does for a battalion. */
    static String effect(Talent talent) {
        return switch (talent) {
            case STEWARD -> "The battalion is not easily afraid";
            case BREAKER -> "The battalion hits 6% harder";
            case HEALER -> "A quarter of the fallen come home";
            case SWIFT -> "The battalion walks 20% faster";
            case HUNTER -> "The battalion hits 15% harder against enemies from the wild";
            case SHIELD -> "The battalion takes 12% less damage";
            case GOLDHAND -> "20% more loot";
            case BANNER -> "The battalion hits 12% harder";
        };
    }
}
