package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The scenarios of the conquest: the resistance, the choice, the ruled towns, their governors and their defence. */
class ConquestTest extends ConquestScene {
    @Test
    void aHarderWinTakesMoreResistanceFromATown() {
        fight(ASHFORD, Odds.EASY, true);
        fight(GOLDFEN, Odds.FAIR, true);
        fight(THORNWICK, Odds.HARD, true);
        assertEquals(66, dominion().resistance(ASHFORD));
        assertEquals(50, dominion().resistance(GOLDFEN));
        assertEquals(0, dominion().resistance(THORNWICK));
        assertEquals(List.of(THORNWICK), view().get("broken"));
        assertEquals("This town gave up. Rule it or take its loot.", order(new Order.Declare(THORNWICK, Odds.EASY)));
        assertEquals("Ashford still resists.", order(new Order.Conquer(ASHFORD)));
        assertEquals("Goldfen still resists.", order(new Order.Plunder(GOLDFEN)));
    }

    @Test
    void resistanceGrowsBackAfterTenQuietMinutes() {
        fight(ASHFORD, Odds.FAIR, true);
        fight(ASHFORD, Odds.FAIR, false);
        for (int minute = 0; minute < 10; minute++) {
            assertEquals(50, dominion().resistance(ASHFORD), "minute " + minute);
            run(MINUTE);
        }
        assertEquals(50, dominion().resistance(ASHFORD));
        run(20 * MINUTE);
        assertEquals(70, dominion().resistance(ASHFORD));
        run(30 * MINUTE);
        assertEquals(100, dominion().resistance(ASHFORD));
        assertTrue(dominion().resolves.isEmpty());
    }

    @Test
    void aRuledTownKeepsItsPeopleAndHasPeaceWithThePlayer() {
        fight(ASHFORD, Odds.HARD, true);
        int people = realm.people(ASHFORD);
        int buildings = buildings(ASHFORD);
        Site centre = realm.centre(ASHFORD);
        assertFalse(realm.isVisible(P, centre.centreX(), centre.centreY()));
        assertEquals("", order(new Order.Conquer(ASHFORD)));
        run(10);
        assertEquals(people, realm.people(ASHFORD));
        assertEquals(buildings, buildings(ASHFORD));
        assertEquals(Pact.RULED, town(ASHFORD).get("pact"));
        assertEquals(0, town(ASHFORD).get("left"));
        assertTrue(realm.isVisible(P, centre.centreX(), centre.centreY()), "the player sees what the town sees");
        Site own = realm.centre(P);
        assertFalse(realm.isVisible(ASHFORD, own.centreX(), own.centreY()), "the town does not see the one of the player");
        assertNull(realm.envoys.ally(P));
        realm.bond(P, GOLDFEN).pact = Pact.TRUCE;
        realm.bond(P, GOLDFEN).until = realm.ticks() + 6000;
        assertTrue(realm.envoys.canAlly(P, GOLDFEN));
        assertEquals("", order(new Order.Propose(GOLDFEN, Wish.ALLIANCE, Price.FREE)));
        assertEquals(1, Goal.RIVALS.done(realm, lord));
        assertEquals(2, realm.rivalsLeft(lord));
    }

    @Test
    void theLootOfABrokenTownComesOneTime() {
        fight(ASHFORD, Odds.HARD, true);
        double[] before = lord.stock.clone();
        assertEquals("", order(new Order.Plunder(ASHFORD)));
        assertArrayEquals(new double[]{8920, 4960, 6940, 1980}, gained(before), 11);
        assertTrue(realm.isEnemy(P, ASHFORD));
        assertEquals(100, dominion().resistance(ASHFORD));
        assertEquals(List.of(), view().get("broken"));
        assertEquals("Ashford still resists.", order(new Order.Plunder(ASHFORD)));
        assertEquals("Ashford still resists.", order(new Order.Conquer(ASHFORD)));
    }

    @Test
    void theLevelOfTheTownCenterLimitsTheRuledTowns() {
        realm.centre(P).level = 22;
        rule(ASHFORD);
        rule(GOLDFEN);
        fight(THORNWICK, Odds.HARD, true);
        assertEquals("Your town can rule only 2 towns. One more at level 25.", order(new Order.Conquer(THORNWICK)));
        assertEquals(List.of(ASHFORD, GOLDFEN), dominion().fiefs.stream().map(f -> f.town).toList());
        assertEquals("", order(new Order.Plunder(THORNWICK)));
    }

    @Test
    void aGovernorMakesARuledTownSendMore() {
        realm.centre(P).level = 22;
        rule(ASHFORD);
        rule(GOLDFEN);
        berta(20);
        assertEquals("", order(new Order.Govern(GOLDFEN, Champion.BERTA)));
        Conquest conquest = new Conquest(realm, lord);
        assertEquals(List.of(40, 30, 30, 10), conquest.gifts(null));
        assertEquals(List.of(56, 42, 42, 14), conquest.gifts(Champion.BERTA));
        double[] before = lord.stock.clone();
        for (int second = 0; second < 60; second++) conquest.check();
        assertArrayEquals(new double[]{96, 72, 72, 24}, gained(before), .001);
    }

    /** What came into the stock of the player. */
    private double[] gained(double[] before) {
        return IntStream.range(0, before.length).mapToDouble(i -> lord.stock[i] - before[i]).toArray();
    }

    @Test
    void aHeroWhoGovernsIsRefusedForAllOtherWork() {
        rule(ASHFORD);
        Hero berta = berta(20);
        realm.raise(P, Structure.HERO_HALL, realm.centre(P).x + 6, realm.centre(P).y);
        assertEquals("", order(new Order.Govern(ASHFORD, Champion.BERTA)));
        String no = "Berta governs Ashford. Call this hero back first.";
        assertEquals(no, order(new Order.Lead(lord.host.battalions.getFirst().id, Champion.BERTA)));
        assertEquals(no, order(new Order.Appoint(1, Champion.BERTA, true)));
        assertEquals(no, order(new Order.Summon(Champion.BERTA)));
        assertEquals(no, order(new Order.Challenge(GOLDFEN, 0, Champion.BERTA)));
        assertEquals(no, order(new Order.Recycle(List.of(Champion.BERTA))));
        assertEquals(no, order(new Order.Govern(ASHFORD, Champion.BERTA)));
        assertEquals(Champion.BERTA, dominion().fief(ASHFORD).hero);
        assertEquals(Hero.AWAY, berta.unit);
        assertEquals(0, lord.heroesOut(), "a governor takes no place of a hero on the map");
    }

    @Test
    void aHeroWhoIsCalledBackIsFreeAtOnce() {
        rule(ASHFORD);
        Hero berta = berta(20);
        assertEquals("Nobody governs Ashford.", order(new Order.Govern(ASHFORD, null)));
        order(new Order.Govern(ASHFORD, Champion.BERTA));
        assertEquals("", order(new Order.Govern(ASHFORD, null)));
        assertEquals(0, berta.unit);
        assertEquals("", order(new Order.Lead(lord.host.battalions.getFirst().id, Champion.BERTA)));
        assertNotNull(dominion().fief(ASHFORD));
        assertNull(dominion().fief(ASHFORD).hero);
    }

    @Test
    void anAttackOnARuledTownGivesAWarningOfFiveMinutes() {
        rule(ASHFORD);
        berta(20);
        order(new Order.Govern(ASHFORD, Champion.BERTA));
        run(20 * MINUTE - 10);
        assertNull(dominion().assault);
        run(10);
        Assault assault = dominion().assault;
        String foe = realm.lords.get(assault.foe).name();
        assertTrue(hasNews(foe + " will attack Ashford."));
        Map<?, ?> shown = (Map<?, ?>) view().get("assault");
        assertEquals(5 * MINUTE, shown.get("left"));
        assertEquals(foe, shown.get("name"));
        assertEquals(3000, shown.get("soldiers"));
        assertEquals(70, shown.get("chance"));
    }

    @Test
    void thePlayerDefendsARuledTownWithHisBattalions() {
        rule(ASHFORD);
        attack();
        int gems = lord.gems;
        int laurels = lord.host.laurels;
        lord.host.glory = Glory.LEGEND.ordinal();
        assertEquals("", order(new Order.Defend(true)));
        War war = lord.host.war;
        assertEquals(3000, war.start(1), 3);
        end(true);
        assertNotNull(dominion().fief(ASHFORD));
        assertEquals(new Price(2790, 1550, 2170, 620), war.loot);
        assertEquals(List.of(10, 1, laurels + 2), List.of(lord.gems - gems, war.royals, lord.host.laurels));
        assertEquals(1, dominion().fief(ASHFORD).held);
        order(new Order.Withdraw());
        assertNull(dominion().assault);
        run(20 * MINUTE - 20);
        assertNull(dominion().assault);
        run(30);
        assertNotNull(dominion().assault);
    }

    @Test
    void aLostDefenceMakesTheTownFreeAgain() {
        rule(ASHFORD);
        Hero berta = berta(20);
        order(new Order.Govern(ASHFORD, Champion.BERTA));
        attack();
        int soldiers = lord.host.ready();
        // The chance is 70%, so some governors hold their town first.
        for (int i = 0; i < 40 && dominion().fief(ASHFORD) != null; i++) {
            attack();
            assertEquals("", order(new Order.Defend(false)));
        }
        assertNull(dominion().fief(ASHFORD));
        assertEquals(0, new Conquest(realm, lord).perSecond(Stuff.GOLD));
        assertTrue(realm.isEnemy(P, ASHFORD));
        assertEquals(100, dominion().resistance(ASHFORD));
        for (int other : List.of(GOLDFEN, THORNWICK)) assertEquals(Pact.WAR, realm.bond(ASHFORD, other).pact);
        assertEquals(0, berta.unit);
        assertEquals(soldiers, lord.host.ready());
        assertEquals("Nobody attacks your towns.", order(new Order.Defend(false)));
    }

    @Test
    void aRuledTownWithoutAHeroRebels() {
        rule(ASHFORD);
        Fief fief = dominion().fief(ASHFORD);
        run(MINUTE);
        assertEquals(1, fief.unrest);
        fief.unrest = 99;
        run(MINUTE);
        assertTrue(hasNews("Ashford rebels."));
        Map<?, ?> shown = (Map<?, ?>) view().get("assault");
        assertEquals(true, shown.get("isRebellion"));
        assertTrue((int) shown.get("left") > 5 * MINUTE - 20);
        assertEquals(50, shown.get("chance"));
        assertEquals("", order(new Order.Defend(true)));
        assertEquals("Ashford", lord.host.war.foe);
        end(true);
        assertEquals(0, fief.unrest);
        assertNotNull(dominion().fief(ASHFORD));
    }

    @Test
    void theTimeToAnswerWaitsWhileThePlayerIsAwayOrInABattle() {
        rule(ASHFORD);
        Assault assault = attack();
        run(2 * MINUTE);
        int left = assault.left;
        assertEquals(3 * MINUTE, left, 10);
        fill();
        assertEquals("", order(new Order.Declare(assault.foe == GOLDFEN ? THORNWICK : GOLDFEN, Odds.FAIR)));
        order(new Order.Begin());
        run(4 * MINUTE);
        order(new Order.Withdraw());
        for (int i = 0; i < 200 && lord.host.war != null; i++) {
            realm.advance();
            if (lord.host.war.isPaid) order(new Order.Withdraw());
        }
        realm.rest(8 * 3600);
        assertSame(assault, dominion().assault);
        assertEquals(left, assault.left);
        assertNotNull(dominion().fief(ASHFORD));
    }

    @Test
    void aSaveFromBeforeOpensAndItsRivalsPlayAsBefore(@TempDir Path folder) throws IOException {
        Realm old = before(folder);
        Lord player = old.lords.getFirst();
        assertEquals(List.of(2, 3, 3), List.of(player.host.won, player.host.laurels, player.host.battalions.size()));
        assertEquals(2831, player.host.ready());
        Realm calm = before(folder);
        calm.lords.getFirst().host.battalions.clear();
        for (Realm one : List.of(old, calm)) for (int i = 0; i < 20 * MINUTE; i++) one.advance();
        assertTrue(player.host.dominion.fiefs.isEmpty() && player.host.dominion.assault == null);
        for (int town = 1; town < 4; town++) assertEquals(100, player.host.dominion.resistance(town));
        assertEquals(List.of(2, 3, 3), List.of(player.host.won, player.host.laurels, player.host.battalions.size()));
        assertEquals(others(calm), others(old));
    }

    private static Realm before(Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(ConquestTest.class.getResourceAsStream("/saves/realm-before-conquest.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"), StandardCopyOption.REPLACE_EXISTING);
        }
        return new Storage(folder).loadRealm().orElseThrow();
    }

    private static String others(Realm realm) {
        StringBuilder text = new StringBuilder();
        for (Lord lord : realm.lords.subList(1, realm.lords.size())) text.append(lord.age).append(Arrays.toString(lord.stock)).append(realm.people(lord.id)).append(' ').append(realm.census.sites(lord.id).size()).append('\n');
        return text.toString();
    }
}
