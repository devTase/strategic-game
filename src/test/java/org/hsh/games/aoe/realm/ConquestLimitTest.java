package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The limits and refusals of the conquest, and what becomes of ruled towns in each special case. */
class ConquestLimitTest extends ConquestScene {
    @ParameterizedTest
    @CsvSource({"18, 0", "19, 1", "21, 1", "22, 2", "25, 3", "28, 4", "30, 5", "31, 5", "32, 6"})
    void eachLevelHasItsLimit(int level, int most) {
        assertEquals(most, Conquest.most(level));
    }

    @Test
    void aRuledTownIsNoTargetAndNoPartnerForEnvoys() {
        rule(ASHFORD);
        run(10);
        Site house = realm.centre(ASHFORD);
        Unit soldier = realm.add(P, Kind.SWORDSMAN, house.x - 3, house.y - 3);
        assertEquals("You rule Ashford.", order(new Order.Attack(List.of(soldier.id), house.id)));
        assertFalse(realm.isEnemy(ASHFORD, P));
        assertEquals("You rule this town.", order(new Order.Declare(ASHFORD, Odds.EASY)));
        assertEquals("You rule Ashford.", order(new Order.Propose(ASHFORD, Wish.TRIBUTE, Price.only(Stuff.GOLD, 100))));
        assertEquals("You rule Ashford. Set it free first.", order(new Order.EndPeace(ASHFORD)));
        assertFalse(realm.envoys.canAlly(P, ASHFORD));
        run(12_000);
        assertEquals(Pact.RULED, realm.bond(P, ASHFORD).pact, "it does not end as a truce does");
    }

    @Test
    void theTownsOfThePlayerHavePeaceWithEachOther() {
        realm.centre(P).level = 22;
        rule(ASHFORD);
        rule(GOLDFEN);
        assertFalse(realm.isEnemy(ASHFORD, GOLDFEN));
        assertTrue(realm.isEnemy(ASHFORD, THORNWICK));
        assertEquals("", order(new Order.Release(GOLDFEN)));
        assertTrue(realm.isEnemy(ASHFORD, GOLDFEN));
        assertEquals(Pact.TRUCE, realm.bond(P, GOLDFEN).pact);
        assertEquals("You do not rule this town.", order(new Order.Release(GOLDFEN)));
        assertEquals("You do not rule this town.", order(new Order.Govern(GOLDFEN, null)));
    }

    @Test
    void anEnemyFromTheWildComesWhenNobodyElseIsLeft() {
        realm.centre(P).level = 25;
        rule(ASHFORD);
        rule(GOLDFEN);
        rule(THORNWICK);
        assertEquals(0, realm.rivalsLeft(lord));
        lord.host.menace = Menace.TROLLS;
        lord.host.menaceLeft = 1_000_000;
        Assault assault = attack();
        assertNotNull(assault.menace);
        assertEquals("", order(new Order.Defend(true)));
        assertEquals(assault.menace.label, lord.host.war.foe);
        end(true);
        assertEquals(Menace.TROLLS, lord.host.menace, "the great enemy with its offer is a different one");
        assertEquals(3, dominion().fiefs.size());
    }

    @Test
    void anAttackEndsWhenItsTownHasPeaceWithThePlayer() {
        rule(ASHFORD);
        Assault assault = attack();
        realm.bond(P, assault.foe).pact = Pact.TRUCE;
        realm.bond(P, assault.foe).until = realm.ticks() + 6000;
        run(10);
        assertNull(dominion().assault);
        assertEquals(Conquest.CALM, dominion().calm);
        assertNotNull(dominion().fief(ASHFORD));
    }

    @Test
    void aTownThatGaveUpAttacksNobody() {
        rule(ASHFORD);
        Assault assault = attack();
        fight(assault.foe, Odds.HARD, true);
        run(10);
        assertNull(dominion().assault);
        assertTrue(hasNews("Ashford is safe from " + realm.lords.get(assault.foe).name() + " again."));
        assertNotEquals(assault.foe, attack().foe);
    }

    @Test
    void withoutAnAnswerTheGuardFightsAlone() {
        rule(ASHFORD);
        Assault assault = attack();
        run(assault.left - 10);
        assertSame(assault, dominion().assault);
        run(10);
        assertNull(dominion().assault);
        Fate.Verdict verdict = dominion().fate.verdict();
        assertEquals(dominion().fief(ASHFORD) != null ? Fate.Verdict.HELD : Fate.Verdict.LOST, verdict);
    }

    @Test
    void aBattleThatDidNotBeginCostsNoTownAndSendsNothing() {
        rule(ASHFORD);
        attack();
        assertEquals("", order(new Order.Defend(true)));
        Conquest conquest = new Conquest(realm, lord);
        assertEquals(0, conquest.perSecond(Stuff.FOOD));
        assertEquals("Your battalions are in a war.", order(new Order.Defend(false)));
        assertEquals("Your battalions are in a war.", order(new Order.Release(ASHFORD)));
        order(new Order.Begin());
        assertEquals(40 / 60.0, conquest.perSecond(Stuff.FOOD), 1e-9);
        order(new Order.Tempo(0));
        assertEquals(0, conquest.perSecond(Stuff.FOOD), "a pause is no way to wait for goods");
        order(new Order.Tempo(1));
        order(new Order.Withdraw());
        run(300);
        assertNull(dominion().fief(ASHFORD), "a retreat loses the town");
        assertEquals(Fate.Verdict.LOST, dominion().fate.verdict());
    }

    @Test
    void whoGoesHomeBeforeTheBattleCanStillAnswer() {
        rule(ASHFORD);
        Assault assault = attack();
        order(new Order.Defend(true));
        order(new Order.Withdraw());
        assertSame(assault, dominion().assault);
        assertEquals("", order(new Order.Defend(true)));
        end(true);
        assertNull(dominion().assault);
    }

    @Test
    void aSmallArmyTakesNoResistanceAndMeetsAGreatAttack() {
        for (Battalion battalion : lord.host.battalions) battalion.soldiers = battalion.target = 200;
        assertEquals("", order(new Order.Declare(ASHFORD, Odds.HARD)));
        end(true);
        assertEquals(100, dominion().resistance(ASHFORD));
        assertEquals(Fate.Verdict.FIRM, dominion().fate.verdict());
        order(new Order.Withdraw());
        rule(ASHFORD);
        for (Battalion battalion : lord.host.battalions) battalion.soldiers = battalion.target = 100;
        attack();
        assertEquals(900, new Campaigns(realm, lord).strength(dominion().assault));
        lord.host.battalions.clear();
        assertEquals("Raise a battalion first.", order(new Order.Defend(true)));
        assertEquals(0, ((Map<?, ?>) view().get("assault")).get("soldiers"));
    }

    @Test
    void aTownThatFallsIsLostAndItsHeroComesHome() {
        rule(ASHFORD);
        Hero berta = berta(5);
        order(new Order.Govern(ASHFORD, Champion.BERTA));
        realm.remove(realm.centre(ASHFORD));
        run(20);
        assertNull(dominion().fief(ASHFORD));
        assertEquals(0, berta.unit);
        assertTrue(hasNews("Ashford has fallen. You do not rule it any more."));
    }

    @Test
    void aHeroFromTheMapCanGovernAndABusyOneCannot() {
        rule(ASHFORD);
        Hero berta = berta(20);
        assertEquals("You do not have this hero.", order(new Order.Govern(ASHFORD, Champion.ROWENA)));
        Site hall = realm.raise(P, Structure.HERO_HALL, realm.centre(P).x + 6, realm.centre(P).y);
        berta.readyAt = realm.ticks() + 100;
        assertEquals("Berta still rests.", order(new Order.Govern(ASHFORD, Champion.BERTA)));
        berta.readyAt = 0;
        realm.summon(berta, hall);
        int unit = berta.unit;
        lord.host.battalions.getFirst().hero = Champion.BERTA;
        assertEquals("", order(new Order.Govern(ASHFORD, Champion.BERTA)));
        assertFalse(realm.units.containsKey(unit));
        assertNull(lord.host.battalions.getFirst().hero);
        order(new Order.Govern(ASHFORD, null));
        berta.unit = Hero.AWAY;
        assertEquals("Berta is away. Choose another hero.", order(new Order.Govern(ASHFORD, Champion.BERTA)));
    }

    @Test
    void theChanceGoesDownWhenTheHeroLeaves() {
        rule(ASHFORD);
        berta(30);
        order(new Order.Govern(ASHFORD, Champion.BERTA));
        attack();
        Conquest conquest = new Conquest(realm, lord);
        assertEquals(80, conquest.chance(dominion().fief(ASHFORD)));
        order(new Order.Govern(ASHFORD, null));
        assertEquals(50, conquest.chance(dominion().fief(ASHFORD)));
    }

    @Test
    void ruledTownsSendAPartWhileThePlayerIsAway() {
        rule(ASHFORD);
        Arrays.fill(lord.income, 0);
        List<Integer> stock = realm.rest(3600).stock();
        assertEquals(List.of(75, 56, 56, 19), stock);
        realm.lords.getFirst().host.dominion.fiefs.clear();
        assertEquals(List.of(0, 0, 0, 0), realm.rest(3600).stock());
    }

    @Test
    void anotherLandHasNoRuledTowns(@TempDir Path folder) throws IOException {
        rule(ASHFORD);
        Hero berta = berta(20);
        order(new Order.Govern(ASHFORD, Champion.BERTA));
        order(new Order.Declare(GOLDFEN, Odds.HARD));
        new Storage(folder).saveRealm(realm);
        realm = new Storage(folder).loadRealm().orElseThrow();
        assertEquals(Champion.BERTA, realm.lords.getFirst().host.dominion.fief(ASHFORD).hero);
        realm = realm.widen(9, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
        lord = realm.lords.getFirst();
        assertTrue(dominion().fiefs.isEmpty());
        assertEquals(0, lord.hero(berta.champion).unit);
        assertTrue(realm.isEnemy(P, ASHFORD));
        assertTrue(hasNews("The towns that you ruled stay behind. Their governors are home."));
        end(true);
        assertEquals(100, dominion().resistance(GOLDFEN), "this is a different town now");
    }

    @Test
    void theOrdersOfThePageHaveTheirReasons() {
        assertEquals("There is no such town.", order(new Order.Conquer(P)));
        assertEquals("There is no such town.", order(new Order.Plunder(77)));
        assertEquals("You do not rule this town.", order(new Order.Release(ASHFORD)));
        assertEquals("Nobody attacks your towns.", order(new Order.Defend(true)));
        rule(ASHFORD);
        assertEquals("You rule Ashford already.", order(new Order.Conquer(ASHFORD)));
        fight(GOLDFEN, Odds.HARD, true);
        assertEquals("Your town can rule only 1 town. One more at level 22.", order(new Order.Conquer(GOLDFEN)));
    }
}
