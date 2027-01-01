package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the player hears about the towns that he rules, and what the page shows. */
class ConquestNewsTest extends ConquestScene {
    private Champion govern(int town, int level) {
        berta(level);
        assertEquals("", order(new Order.Govern(town, Champion.BERTA)));
        return Champion.BERTA;
    }

    /** The guard fights alone now. */
    private Fate alone() {
        attack().left = 1;
        run(Realm.TICKS_PER_SECOND);
        return dominion().fate;
    }

    @Test
    void aWinTellsIfTheTownGaveUp() {
        fight(ASHFORD, Odds.FAIR, true);
        assertEquals(Fate.Verdict.WEAKER, dominion().fate.verdict());
        assertFalse(hasNews("Ashford gives up."));
        fight(ASHFORD, Odds.HARD, true);
        assertEquals(new Fate(2, Fate.Verdict.BROKEN, ASHFORD, lord.host.wars), dominion().fate);
        assertTrue(hasNews("Ashford gives up."));
        assertEquals(List.of(ASHFORD), view().get("broken"));
        order(new Order.Conquer(ASHFORD));
        assertEquals(new Fate(3, Fate.Verdict.RULED, ASHFORD, 0), dominion().fate);
        assertTrue(hasNews("You rule Ashford now."));
    }

    @Test
    void thePageShowsTheLootAndTheGiftsOfATownThatGaveUp() {
        assertNull(view().get("loot"));
        fight(ASHFORD, Odds.HARD, true);
        assertEquals(List.of(40, 30, 30, 10), view().get("gifts"));
        List<?> loot = (List<?>) view().get("loot");
        double food = stock();
        order(new Order.Plunder(ASHFORD));
        assertEquals((int) loot.getFirst(), stock() - food, 1);
    }

    @Test
    void thePageShowsEachRuledTown() {
        rule(ASHFORD);
        govern(ASHFORD, 20);
        dominion().fief(ASHFORD).held = 3;
        Map<?, ?> one = (Map<?, ?>) ((List<?>) view().get("towns")).getFirst();
        assertEquals(Map.of("id", ASHFORD, "hero", Champion.BERTA, "unrest", 0, "held", 3, "gifts", List.of(56, 42, 42, 14)), one);
    }

    @Test
    void thePageShowsTheAttackAndWhatAWinBrings() {
        rule(ASHFORD);
        Assault assault = attack();
        Map<?, ?> view = (Map<?, ?>) view().get("assault");
        assertEquals(ASHFORD, view.get("town"));
        assertEquals(assault.foe, view.get("foe"));
        assertEquals(realm.lords.get(assault.foe).name(), view.get("name"));
        assertEquals(false, view.get("isRebellion"));
        assertEquals(50, view.get("chance"));
        assertEquals(assault.left, view.get("left"));
        assertEquals(WarView.prize(new Campaigns(realm, lord), Odds.FAIR), view.get("prize"));
        assertTrue(hasNews(view.get("name") + " will attack Ashford."));
    }

    @Test
    void aGovernorWhoCannotLoseHoldsTheTownEachTime() {
        rule(ASHFORD);
        govern(ASHFORD, 50);
        for (int i = 1; i <= 12; i++) {
            Fate fate = alone();
            assertEquals(Fate.Verdict.HELD, fate.verdict());
            assertEquals(i, dominion().fief(ASHFORD).held);
        }
        String news = lord.notices.stream().map(Notice::text).filter(t -> t.startsWith("Berta holds Ashford against ")).findFirst().orElse("");
        assertTrue(news.endsWith("."));
    }

    @Test
    void aGuardWithoutAChanceLosesTheTownAndItIsAngry() {
        berta(-50);
        for (int town : List.of(ASHFORD, GOLDFEN)) {
            rule(town);
            assertEquals("", order(new Order.Govern(town, Champion.BERTA)));
            realm.bond(P, town).trust(town, 200);
            double trust = realm.bond(P, town).trust(town);
            assertEquals(new Fate(dominion().fate.number() + 1, Fate.Verdict.LOST, town, 0), alone());
            assertEquals(trust - 30, realm.bond(P, town).trust(town), 1);
            assertTrue(hasNews(realm.lords.get(town).name() + " is free again. You do not rule it any more."));
            assertEquals(Pact.WAR, realm.bond(P, town).pact);
        }
    }

    @Test
    void aTownThatThePlayerSetsFreeHasATruce() {
        rule(ASHFORD);
        assertEquals("", order(new Order.Release(ASHFORD)));
        assertEquals(realm.ticks() + Envoys.TRUCE_TICKS, realm.bond(P, ASHFORD).until);
        assertTrue(hasNews("Ashford is free, and you have a truce."));
    }

    @Test
    void aRebellionHasItsOwnNews() {
        rule(ASHFORD);
        dominion().fief(ASHFORD).unrest = Fief.MOST_UNREST;
        run(Realm.TICKS_PER_SECOND);
        assertTrue(hasNews("Ashford rebels."));
        assertEquals(true, ((Map<?, ?>) view().get("assault")).get("isRebellion"));
        Champion hero = govern(ASHFORD, 50);
        alone();
        assertTrue(hasNews(hero.label + " holds Ashford."));
        assertEquals(0, dominion().fief(ASHFORD).unrest);
    }

    @Test
    void aNewGovernorSendsTheOldOneHome() {
        rule(ASHFORD);
        govern(ASHFORD, 20);
        Hero second = new Hero(Champion.ROWENA);
        lord.heroes.add(second);
        assertEquals("", order(new Order.Govern(ASHFORD, Champion.ROWENA)));
        assertEquals(0, lord.hero(Champion.BERTA).unit);
        assertEquals(Hero.AWAY, second.unit);
        assertEquals(Champion.ROWENA, dominion().fief(ASHFORD).hero);
    }

    @Test
    void aHeroInABattleCannotGovern() {
        rule(ASHFORD);
        berta(20);
        lord.host.rests.clear();
        lord.host.battalions.getFirst().hero = Champion.BERTA;
        assertEquals("", order(new Order.Declare(GOLDFEN, Odds.FAIR)));
        assertEquals("Your battalions are in a war.", order(new Order.Govern(ASHFORD, Champion.BERTA)));
        lord.heroes.add(new Hero(Champion.ROWENA));
        assertEquals("", order(new Order.Govern(ASHFORD, Champion.ROWENA)), "who is not in it can govern");
    }

    @Test
    void aHeroWhoGovernsIsNotOnTheMapAndRidesInNoTournament() {
        rule(ASHFORD);
        Hero berta = berta(20);
        realm.summon(berta, realm.raise(P, Structure.HERO_HALL, realm.centre(P).x + 6, realm.centre(P).y));
        Unit unit = realm.units.get(berta.unit);
        realm.census.jump();
        assertTrue(realm.census.near(unit.x, unit.y, 2).contains(unit));
        order(new Order.Govern(ASHFORD, Champion.BERTA));
        assertFalse(realm.census.near(unit.x, unit.y, 2).contains(unit));
        assertEquals("Berta governs Ashford. Call this hero back first.", order(new Order.Decide(Choice.JOIN, Champion.BERTA)));
    }

    @Test
    void onlyTheNearestEnemiesAttack() {
        realm = new Realm(7, Realm.WORLD, 99, Level.NORMAL);
        realm.rivals.clear();
        lord = realm.lords.getFirst();
        dominion().fiefs.add(new Fief(ASHFORD));
        for (int i = 0; i < 40; i++) {
            dominion().calm = 0;
            new Conquest(realm, lord).check();
            int foe = dominion().assault.foe;
            long nearer = realm.lords.stream().filter(l -> l.id != P && l.id != ASHFORD && World.knows(realm, lord, l) && gap(l.id) < gap(foe)).count();
            assertTrue(nearer < 3, "nearer towns: " + nearer);
            dominion().assault = null;
            run(Realm.TICKS_PER_SECOND);
        }
    }

    private double stock() {
        return lord.stock[Stuff.FOOD.ordinal()];
    }

    private double gap(int town) {
        Site one = realm.centre(town);
        Site two = realm.centre(ASHFORD);
        return Math.hypot(one.centreX() - two.centreX(), one.centreY() - two.centreY());
    }
}
