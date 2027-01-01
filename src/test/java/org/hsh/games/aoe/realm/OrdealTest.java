package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fight of the player with the boss of his clan. */
class OrdealTest {
    private static final int P = Realm.PLAYER;
    private static final int LONG = 500;
    private final Realm realm = new Realm(5, Realm.SIZE, 3, Level.NORMAL);
    private final Lord me = realm.lords.getFirst();
    private final Fellowship fellowship = me.fellowship;
    private final List<Champion> four = new ArrayList<>();

    @BeforeEach
    void aClanWithABoss() {
        realm.rivals.clear();
        for (Lord lord : realm.lords) lord.age = Age.FEUDAL;
        realm.centre(P).level = 5;
        realm.dawn(20_000);
        does(new ClanOrder.Found("Iron Oak", new Banner(Weave.CROSS, Emblem.SHIP, 3, 4)));
        for (Champion champion : Arrays.copyOf(Champion.values(), 4)) {
            Hero hero = new Hero(champion);
            hero.level = 6;
            me.heroes.add(hero);
            four.add(champion);
        }
        boss(Behemoth.BARROWBACK);
    }

    private void boss(Behemoth boss) {
        fellowship.chase = new Chase(1, boss, 100_000, 7, 2000, 100);
        fellowship.left.put(P, 3);
    }

    private Reply order(ClanOrder order) {
        return realm.execute(P, order);
    }

    private void does(ClanOrder order) {
        assertEquals("", order(order).text());
    }

    private Ordeal start(Champion... heroes) {
        does(new ClanOrder.Assail(0, List.of(heroes)));
        return fellowship.ordeal;
    }

    private void until(int tick) {
        while (realm.ticks() < tick) realm.advance();
    }

    /** Fights to the end. A good player lifts the shields each time. */
    private Ordeal fight(boolean isGood) {
        Ordeal o = start(four.toArray(Champion[]::new));
        for (int i = 0; i < LONG && !o.isOver; i++) {
            if (isGood && o.landAt - realm.ticks() == 3) does(new ClanOrder.Brace());
            if (isGood && o.fury >= Ordeals.FULL && o.openUntil > realm.ticks()) does(new ClanOrder.Smite());
            realm.advance();
        }
        assertTrue(o.isOver);
        return o;
    }

    @ParameterizedTest
    @EnumSource(Behemoth.class)
    void whoLiftsTheShieldsInTimeDoesMuchMoreDamage(Behemoth boss) {
        boss(boss);
        Ordeal watched = fight(false);
        assertEquals(100_000 - watched.dealt, fellowship.chase.health);
        assertEquals(0, watched.blocks);
        does(new ClanOrder.Retreat());
        assertNull(fellowship.ordeal);
        Ordeal played = fight(true);
        assertTrue(played.blocks >= 4, "blocks " + played.blocks);
        assertTrue(played.isStanding());
        assertTrue(played.dealt > 2 * watched.dealt, played.dealt + " and " + watched.dealt);
        assertTrue(played.dealt < 2500, "damage " + played.dealt);
        assertEquals(1, fellowship.left(P));
        assertEquals(10, fellowship.clan.points);
    }

    @Test
    void theShieldsMustGoUpAtTheCorrectTime() {
        Ordeal o = start(four.getFirst());
        assertEquals("Nobody fights now.", order(new ClanOrder.Brace()).text());
        until(o.liftAt);
        assertTrue(o.landAt > 0);
        does(new ClanOrder.Brace());
        assertEquals("The shields are heavy. Wait a moment.", order(new ClanOrder.Brace()).text());
        until(o.landAt);
        // They went up too early.
        assertEquals(0, o.blocks);
        assertTrue(o.dazedUntil > realm.ticks());
        assertTrue(o.people.getFirst().hp < o.people.getFirst().maxHp());
        until(o.liftAt);
        until(o.landAt - 4);
        does(new ClanOrder.Brace());
        until(o.landAt);
        assertEquals(1, o.blocks);
        assertTrue(o.openUntil > realm.ticks());
        does(new ClanOrder.Brace());
    }

    @Test
    void allThreeWavesMustMeetAShield() {
        boss(Behemoth.MIREMAW);
        Ordeal o = start(four.getFirst());
        until(o.liftAt);
        for (int wave = 0; wave < 3; wave++) {
            until(o.landAt - 3);
            if (wave < 2) does(new ClanOrder.Brace());
            until(o.landAt);
        }
        assertEquals(1, o.blows);
        assertEquals(0, o.blocks);
        assertEquals(0, o.openUntil);
    }

    @Test
    void thePageDoesNotTellHowLongAMothWaits() {
        boss(Behemoth.CINDERMOTH);
        fellowship.luck = new Random() {
            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }
        };
        Ordeal o = start(four.getFirst());
        until(o.liftAt);
        assertEquals(32, o.landAt - realm.ticks());
        Map<?, ?> clan = (Map<?, ?>) ClanView.add(new HashMap<>(), realm).get("clan");
        Map<?, ?> fight = (Map<?, ?>) clan.get("fight");
        assertEquals(16, fight.get("lift"));
        assertEquals(false, fight.get("isSure"));
    }

    @Test
    void theGreatBlowNeedsFuryAndStandingPeople() {
        Ordeal o = start(four.getFirst());
        until(o.startsAt + 5);
        assertEquals("Your people are not ready.", order(new ClanOrder.Smite()).text());
        o.fury = Ordeals.FULL;
        double before = o.damage;
        does(new ClanOrder.Smite());
        assertTrue(o.damage > before + 10);
        assertEquals(0, o.fury);
        o.fury = Ordeals.FULL;
        o.dazedUntil = realm.ticks() + 5;
        assertEquals("Your people are on the ground.", order(new ClanOrder.Smite()).text());
    }

    @Test
    void anAttackNeedsPeopleWhoAreThere() {
        assertEquals("Choose at least one hero.", order(new ClanOrder.Assail(0, List.of())).text());
        Hero away = me.hero(four.get(1));
        away.unit = Hero.AWAY;
        assertEquals(away.champion.label + " is away.", order(new ClanOrder.Assail(0, List.of(four.get(1)))).text());
        assertEquals("Choose at most 4 heroes.", order(new ClanOrder.Assail(0, List.of(four.getFirst(), four.getFirst()))).text());
        assertEquals("Choose at most 4 heroes.", order(new ClanOrder.Assail(0, List.of(Champion.values()).subList(0, 5))).text());
        assertEquals("You do not have this hero.", order(new ClanOrder.Assail(0, List.of(Champion.values()[9]))).text());
        assertEquals("Nobody is in this squad.", order(new ClanOrder.Assail(2, List.of())).text());
        assertEquals("There is no such squad.", order(new ClanOrder.Assail(9, List.of())).text());
        assertEquals(3, fellowship.left(P));
        start(four.getFirst());
        assertEquals("Your people fight already.", order(new ClanOrder.Assail(0, List.of(four.getFirst()))).text());
        assertEquals(2, fellowship.left(P));
    }

    @Test
    void whoGoesHomeEarlyKeepsTheDamage() {
        Ordeal o = start(four.toArray(Champion[]::new));
        until(o.startsAt + 100);
        int damage = (int) Math.round(o.damage);
        assertTrue(damage > 20);
        does(new ClanOrder.Retreat());
        assertEquals(100_000 - damage, fellowship.chase.health);
        assertFalse(order(new ClanOrder.Retreat()).ok());
    }

    @Test
    void theLastDamageEndsTheFightAndTheBoss() {
        fellowship.chase.health = 60;
        Ordeal o = start(four.toArray(Champion[]::new));
        until(o.startsAt + 200);
        assertTrue(o.isOver);
        assertEquals(60, o.dealt);
        assertNull(fellowship.chase);
        assertTrue(fellowship.falls.getFirst().isWon());
        assertEquals(105, fellowship.clan.points);
    }

    @Test
    void aNewDayEndsTheFightAndTheMembersWaitForIt() {
        Ordeal o = start(four.toArray(Champion[]::new));
        until(o.startsAt + 100);
        realm.dawn(20_001);
        assertTrue(o.isOver);
        assertTrue(o.dealt > 0);
        assertEquals(3, fellowship.left(P));
    }

    @Test
    void aStrongerGroupDoesMoreDamageButNotWithoutALimit() {
        double one = start(four.getFirst()).rate;
        fellowship.ordeal = null;
        double all4 = start(four.toArray(Champion[]::new)).rate;
        fellowship.ordeal = null;
        for (Champion champion : four) me.hero(champion).level = 30;
        double strong = start(four.toArray(Champion[]::new)).rate;
        assertTrue(one < all4 && all4 < strong, one + " " + all4 + " " + strong);
        assertTrue(strong <= 3.01 * one);
    }
}
