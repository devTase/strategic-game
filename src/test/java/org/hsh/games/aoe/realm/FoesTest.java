package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What is special about the enemies of the story, and the tricks of the bosses. */
class FoesTest extends StoryScene {
    private static void health(Unit unit, double part) {
        unit.hp = (int) Math.round(unit.maxHp() * part);
    }

    @Test
    void theEnemiesOfALaterChapterAreStronger() {
        Unit first = foe(Kind.WAX_THIEF);
        assertEquals(Kind.WAX_THIEF.hp, first.hp);
        assertEquals(1, foes().force(first));
        plot.chapter = 4;
        Unit later = foe(Kind.WAX_THIEF);
        assertEquals(3 * Kind.WAX_THIEF.hp, later.hp);
        assertEquals(later.hp, later.maxHp());
        assertEquals(2.2, foes().force(later), 1e-9);
    }

    @Test
    void theStrengthOfABossIsTheSameInEachChapter() {
        int health = foe(Kind.RUSK).maxHp();
        plot.chapter = 4;
        Unit rusk = foe(Kind.RUSK);
        assertEquals(health, rusk.maxHp());
        assertEquals(1, foes().force(rusk));
        assertEquals(1, Foes.pace(rusk));
        assertEquals(Kind.RUSK.armour, Foes.armour(rusk));
    }

    @Test
    void theBoarOfWaxBecomesSoftAndSlow() {
        Unit boar = foe(Kind.DRIPSNOUT);
        assertEquals(5, Foes.armour(boar));
        assertEquals(1, Foes.pace(boar));
        health(boar, .4);
        assertEquals(2, Foes.armour(boar));
        assertEquals(.7, Foes.pace(boar), .001);
        boar.hp = 0;
        assertEquals(0, Foes.armour(boar));
        assertEquals(.5, Foes.pace(boar));
    }

    @Test
    void theLongThreadIsFasterAndHitsHarderAtItsEnd() {
        Unit thread = foe(Kind.LONG_THREAD);
        assertEquals(1, foes().force(thread));
        assertEquals(1, Foes.pace(thread));
        health(thread, .5);
        assertEquals(1.25, foes().force(thread), .001);
        assertEquals(1.4, Foes.pace(thread), .001);
        thread.hp = 0;
        assertEquals(1.5, foes().force(thread));
        assertEquals(1.8, Foes.pace(thread), 1e-9);
    }

    @Test
    void theOgreStopsToCountHisFingersInAFight() {
        Unit ogre = foe(Kind.GRABB);
        Unit thief = foe(Kind.WAX_THIEF);
        while (realm.ticks() / SECOND % 9 != 0 || realm.ticks() == 0) realm.advance();
        ogre.wait = thief.wait = 3;
        ogre.task = Task.IDLE;
        foes().check();
        assertEquals(3, ogre.wait, "he counts only in a fight");
        ogre.task = thief.task = Task.FIGHT;
        foes().check();
        assertEquals(25, ogre.wait);
        assertEquals(3, thief.wait);
        while (realm.ticks() / SECOND % 9 != 4) realm.advance();
        ogre.wait = 3;
        ogre.task = Task.FIGHT;
        foes().check();
        assertEquals(3, ogre.wait, "he counts only now and then");
    }

    @Test
    void tallowGivesUpWithAThirdOfHisHealth() {
        Unit tallow = foe(Kind.TALLOW);
        tallow.hp = (int) (tallow.maxHp() * .3) + 1;
        int left = tallow.hp;
        foes().suffer(tallow);
        assertEquals(left, tallow.hp);
        tallow.hp--;
        foes().suffer(tallow);
        assertEquals(0, tallow.hp);
    }

    @Test
    void theLastTallowLightsTwoCandles() {
        Unit tallow = foe(Kind.TALLOW_LAST);
        tallow.hp = 1;
        foes().suffer(tallow);
        assertEquals(2, plot.candles);
        assertEquals(1, tallow.hp);
        tallow.hp = 0;
        foes().suffer(tallow);
        assertEquals(tallow.maxHp() / 3, tallow.hp);
        assertTrue(hasNews("Wendric Tallow lights his second candle."));
        assertFalse(hasNews("Wendric Tallow lights his last candle."));
        tallow.hp = 0;
        foes().suffer(tallow);
        assertTrue(hasNews("Wendric Tallow lights his last candle."));
        tallow.hp = 0;
        foes().suffer(tallow);
        assertEquals(0, tallow.hp);
    }

    @Test
    void hisCandlesAreBackWithFullHealth() {
        Unit tallow = foe(Kind.TALLOW_LAST);
        plot.candles = 0;
        tallow.hp--;
        foes().check();
        assertEquals(0, plot.candles);
        tallow.hp++;
        foe(Kind.WAX_THIEF);
        foes().check();
        assertEquals(2, plot.candles);
    }

    @Test
    void aThiefWithFullHealthBringsNoCandle() {
        foe(Kind.WAX_THIEF);
        plot.candles = 1;
        foes().check();
        assertEquals(1, plot.candles);
    }

    @Test
    void whoIsGoneIsNowhereAnyMore() {
        Unit one = foe(Kind.WAX_THIEF);
        Unit two = foe(Kind.WAX_THIEF);
        Unit three = foe(Kind.WAX_THIEF);
        foes().remove(one);
        assertEquals(List.of(two.id, three.id), plot.foes);
        assertNull(realm.units.get(one.id));
        assertFalse(realm.census.near(two.x, two.y, 1).contains(one));
        realm.units.remove(two.id);
        foes().check();
        assertEquals(List.of(three.id), plot.foes);
        foes().clear();
        assertTrue(plot.foes.isEmpty());
        assertNull(realm.units.get(three.id));
    }

    @Test
    void whoStandsStillGetsTheOrderAgainAndWhoFightsDoesNot() {
        List<Unit> group = foes().put(Kind.WAX_THIEF, 2, home.centreX() + 16, home.centreY(), 2);
        Unit idle = group.getFirst();
        Unit fights = group.getLast();
        fights.task = Task.FIGHT;
        foes().push(home.centreX(), home.centreY() + 5);
        assertTrue(idle.task == Task.MOVE && idle.isMarching, "task " + idle.task);
        assertEquals(Task.FIGHT, fights.task);
        assertNull(fights.way);
    }

    @Test
    void aGroupStandsAroundItsPoint() {
        double x = home.centreX() + 16;
        double y = home.centreY();
        List<Unit> group = foes().put(Kind.WAX_THIEF, 4, x, y, 3);
        for (Unit unit : group) assertTrue(Math.hypot(unit.x - x, unit.y - y) < 6);
        assertEquals(4, group.stream().map(u -> (int) u.y * realm.size + (int) u.x).distinct().count());
        assertEquals(4, foes().count(Kind.WAX_THIEF));
        assertEquals(0, foes().count(Kind.RUSK));
    }
}
