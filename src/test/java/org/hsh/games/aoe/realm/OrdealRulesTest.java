package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The times and numbers of the fight with the boss of a clan, and what the page shows of it. */
class OrdealRulesTest extends ClanScene {
    private final List<Champion> three = List.of(Champion.values()).subList(0, 3);

    @BeforeEach
    void threeHeroes() {
        join(ASHFORD);
        calm();
        for (Champion champion : three) {
            Hero hero = new Hero(champion);
            hero.level = 6;
            me.heroes.add(hero);
        }
        use(Behemoth.BARROWBACK);
    }

    private void use(Behemoth behemoth) {
        boss(behemoth, 100_000, 100_000);
        fellowship.strikeAt = Integer.MAX_VALUE;
    }

    private Ordeal start() {
        does(new ClanOrder.Assail(0, three));
        return fellowship.ordeal;
    }

    private Map<?, ?> fight() {
        return (Map<?, ?>) tab().get("fight");
    }

    /** The shields are up when the blow lands. */
    private void block(Ordeal o) {
        until(o.landAt - 3);
        does(new ClanOrder.Brace());
        until(o.landAt);
    }

    @Test
    void theFightersAreCopiesWithNumbersBelowZero() {
        Ordeal o = start();
        assertEquals(List.of(-1, -2, -3), o.people.stream().map(u -> u.id).toList());
        assertTrue(o.people.stream().allMatch(u -> u.hp == u.maxHp() && u.owner == P));
        assertEquals(1, o.parts[0] + o.parts[1] + o.parts[2], 1e-9);
        assertEquals(List.of(25, 400), List.of(o.startsAt - realm.ticks(), o.endsAt - o.startsAt));
        assertEquals(40, o.liftAt - o.startsAt);
    }

    @Test
    void aFightNeedsAClanABossAndAnAttack() {
        fellowship.left.put(P, 0);
        assertEquals("You have no attacks left today.", order(new ClanOrder.Assail(0, three)));
        fellowship.chase = null;
        assertEquals("The next boss comes tomorrow.", order(new ClanOrder.Assail(0, three)));
        assertEquals("Nobody fights now.", order(new ClanOrder.Smite()));
        assertEquals("Nobody fights now.", order(new ClanOrder.Retreat()));
        does(new ClanOrder.Quit());
        assertEquals("You are in no clan.", order(new ClanOrder.Assail(0, three)));
    }

    @Test
    void aBlowThatLandsHurtsEverybodyAndStopsTheWeapons() {
        Ordeal o = start();
        until(o.liftAt);
        assertEquals(17, o.landAt - realm.ticks());
        until(o.landAt);
        for (Unit unit : o.people) assertEquals(Math.round(unit.maxHp() * .18), unit.maxHp() - unit.hp);
        assertEquals(20, o.dazedUntil - realm.ticks());
        assertEquals(34, o.liftAt - realm.ticks());
        assertEquals(20, fight().get("dazed"));
        assertEquals(List.of(1, 0), List.of(o.blows, o.blocks));
        double damage = o.damage;
        run(19);
        assertEquals(damage, o.damage);
        run(20);
        assertTrue(o.damage > damage);
    }

    @Test
    void aBlowThatAShieldStopsOpensTheBoss() {
        Ordeal o = start();
        until(o.liftAt);
        double fury = o.fury;
        block(o);
        for (Unit unit : o.people) assertEquals(Math.max(1, Math.round(unit.maxHp() * .18 * .12)), unit.maxHp() - unit.hp);
        assertEquals(1, o.blocks);
        assertEquals(26, o.openUntil - realm.ticks());
        assertEquals(26, fight().get("open"));
        assertEquals(Math.min(100, fury + 17 * 1.3 + 20), o.fury, 1.4);
        assertEquals(0, o.dazedUntil);
        assertEquals(0, fight().get("tired"), "the shields are ready again");
    }

    @Test
    void theBossLosesTwiceAsMuchWhileItIsOpen() {
        Ordeal o = start();
        until(o.startsAt + 2);
        o.fury = Ordeals.FULL;
        double before = o.damage;
        does(new ClanOrder.Smite());
        double normal = o.damage - before;
        assertEquals(24 * o.rate, normal, 1e-9);
        o.fury = Ordeals.FULL;
        o.openUntil = realm.ticks() + 1;
        before = o.damage;
        does(new ClanOrder.Smite());
        assertEquals(2 * normal, o.damage - before, 1e-9);
        Ordeal.Hit last = o.hits.getLast();
        assertEquals(new Ordeal.Hit(realm.ticks(), -1, 0, (int) Math.round(2 * normal), true, false), last);
        o.openUntil = realm.ticks();
        o.fury = Ordeals.FULL;
        before = o.damage;
        does(new ClanOrder.Smite());
        assertEquals(normal, o.damage - before, 1e-9);
    }

    @Test
    void theShieldsAreHeavyForSomeTime() {
        Ordeal o = start();
        until(o.startsAt);
        does(new ClanOrder.Brace());
        assertEquals(List.of(9, 28), List.of(fight().get("guard"), fight().get("tired")));
        run(27);
        assertEquals("The shields are heavy. Wait a moment.", order(new ClanOrder.Brace()));
        run(1);
        does(new ClanOrder.Brace());
        assertEquals(realm.ticks() + 9, o.guardUntil);
    }

    @Test
    void theThreeWavesLandOneAfterTheOther() {
        use(Behemoth.MIREMAW);
        Ordeal o = start();
        until(o.liftAt);
        for (int left = 3; left > 0; left--) {
            assertEquals(left, fight().get("hitsLeft"));
            assertEquals(left == 3 ? 15 : 12, o.landAt - realm.ticks());
            block(o);
        }
        assertEquals(List.of(1, 1, 0), List.of(o.blocks, o.blows, o.landAt));
        assertEquals(0, fight().get("hitsLeft"));
        assertTrue(o.openUntil > realm.ticks());
    }

    @Test
    void thePageShowsTheFight() {
        Ordeal o = start();
        Map<?, ?> view = fight();
        assertEquals(List.of(25, 425, 0, false), List.of(view.get("start"), view.get("left"), view.get("lift"), view.get("isSure")));
        until(o.liftAt);
        assertEquals(List.of(17, false), List.of(fight().get("lift"), fight().get("isSure")));
        until(o.landAt - 9);
        assertEquals(List.of(9, true), List.of(fight().get("lift"), fight().get("isSure")));
        view = fight();
        assertEquals(List.of(Behemoth.BARROWBACK, 100_000, 100_000, 1), List.of(view.get("boss"), view.get("health"), view.get("most"), view.get("blows")));
        assertEquals((int) Math.round(o.damage), view.get("damage"));
        assertEquals((int) o.fury, view.get("fury"));
        Unit unit = o.people.getFirst();
        assertEquals(List.of(-1, Kind.HERO, unit.hp, unit.maxHp(), three.getFirst().name(), unit.reach()), ((List<?>) view.get("people")).getFirst());
        Ordeal.Hit hit = o.hits.getFirst();
        assertEquals(List.of(hit.tick(), hit.from(), 0, hit.amount(), 0, 0), ((List<?>) view.get("hits")).getFirst());
        until(o.landAt);
        List<?> blow = (List<?>) ((List<?>) fight().get("hits")).getLast();
        assertEquals(List.of(1, 0), blow.subList(4, 6));
    }

    @Test
    void oldHitsGoAwayAndTheFightEndsInTime() {
        Ordeal o = start();
        for (Unit unit : o.people) unit.hp = 1_000_000;
        until(o.startsAt + 200);
        assertFalse(o.hits.isEmpty());
        assertTrue(o.hits.stream().allMatch(h -> realm.ticks() - h.tick() <= 14));
        until(o.endsAt - 1);
        assertFalse(o.isOver);
        until(o.endsAt);
        assertTrue(o.isOver);
        assertEquals(0, o.landAt);
        assertEquals((int) Math.round(o.damage), o.dealt);
        assertEquals(o.dealt, fellowship.chase.done(P));
        double damage = o.damage;
        run(20);
        assertEquals(damage, o.damage);
        assertTrue(o.hits.isEmpty());
        assertEquals(List.of(true, o.dealt), List.of(fight().get("isOver"), fight().get("dealt")));
    }

    @Test
    void theFirstOneWhoStandsGivesTheGreatBlowAndItCanEndTheFight() {
        Ordeal o = start();
        until(o.startsAt + 2);
        o.people.getFirst().hp = 0;
        o.fury = Ordeals.FULL;
        fellowship.chase.health = (int) (o.damage + 10 * o.rate);
        does(new ClanOrder.Smite());
        assertEquals(-2, o.hits.getLast().from());
        assertTrue(o.isOver);
        assertEquals(1, fellowship.falls.size());
    }

    @Test
    void whoFellHitsNobodyAndLosesNothingMore() {
        Ordeal o = start();
        o.people.get(1).hp = 0;
        until(o.liftAt);
        until(o.landAt);
        assertEquals(0, o.people.get(1).hp);
        assertTrue(o.hits.stream().noneMatch(h -> h.from() == -2 || h.to() == -2));
    }

    @Test
    void theFirstHitsComeOneAfterTheOther() {
        Ordeal o = start();
        int pause = Kind.HERO.pause;
        assertEquals(List.of(1, 1 + pause / 3, 1 + pause * 2 / 3), o.people.stream().map(u -> u.wait).toList());
    }

    @Test
    void theFightEndsWhenNobodyStands() {
        Ordeal o = start();
        until(o.startsAt + 1);
        for (Unit unit : o.people) unit.hp = 0;
        assertEquals(false, fight().get("isStanding"));
        run(1);
        assertTrue(o.isOver);
        assertEquals(2, fellowship.left(P));
    }

    @Test
    void aSquadOnAMissionCannotFight() {
        Squad squad = me.squad(1);
        assertEquals("Nobody is in this squad.", order(new ClanOrder.Assail(1, List.of())));
        for (int i = 0; i < 14; i++) realm.add(P, Kind.MILITIA, realm.centre(P).centreX() + 4, realm.centre(P).centreY() + i * .3).squad = squad.number;
        squad.journey = new Squad.Journey(null, new ArrayList<>(), 0);
        assertEquals("This squad is on a mission.", order(new ClanOrder.Assail(1, List.of())));
        squad.journey = null;
        does(new ClanOrder.Assail(1, List.of()));
        assertEquals(12, fellowship.ordeal.people.size(), "not more than 12 people");
        assertEquals("", ((List<?>) ((List<?>) fight().get("people")).getFirst()).get(4));
    }
}
