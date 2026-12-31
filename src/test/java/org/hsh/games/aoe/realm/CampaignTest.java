package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** A war from the first order to the prize: who can be the enemy, the orders on the field, and what the town gets. */
class CampaignTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = army(7, 32);
    private final Lord lord = realm.lords.getFirst();

    /** A town with full battalions of all kinds that knows its rival. */
    private static Realm army(long seed, int level) {
        Realm realm = BattalionTest.town(seed, level);
        Lord lord = realm.lords.getFirst();
        for (int i = 0; i < Recruits.slots(level); i++) {
            Battalion battalion = new Battalion(++lord.host.lastBattalion, Arm.values()[i]);
            battalion.soldiers = battalion.target = Recruits.most(level);
            lord.host.battalions.add(battalion);
        }
        lord.host.menace = Menace.HORDE;
        lord.host.menaceLeft = 100_000;
        return realm;
    }

    private String order(Order order) {
        return realm.execute(P, order).text();
    }

    private War declare(Odds odds) {
        assertEquals("", order(new Order.Declare(Campaigns.WILD, odds)));
        return lord.host.war;
    }

    private static void run(Realm realm, int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    /** One side has almost no soldiers more, so the battle ends soon. */
    private void end(War war, int winner) {
        for (Block block : war.blocks) if (war.corps(block).side != winner) block.morale = -1;
        for (int i = 0; i < 200 && !war.isPaid; i++) realm.advance();
        assertTrue(war.isPaid);
        assertEquals(winner, war.winner);
    }

    private static String picture(War war) {
        StringBuilder text = new StringBuilder();
        for (Block b : war.blocks) text.append(b.id).append(' ').append(b.x).append(' ').append(b.y).append(' ').append(b.men).append(' ').append(b.morale).append(' ').append(b.posture).append('\n');
        return text.toString();
    }

    @Test
    void whoIsNotAnEnemyIsRefused() {
        assertEquals("You do not know this town.", order(new Order.Declare(P, Odds.EASY)));
        assertEquals("You do not know this town.", order(new Order.Declare(77, Odds.EASY)));
        know();
        realm.bond(P, 1).pact = Pact.TRUCE;
        assertEquals("You have peace with this town.", order(new Order.Declare(1, Odds.EASY)));
        lord.host.menace = null;
        assertEquals("No great enemy is in the land now.", order(new Order.Declare(Campaigns.WILD, Odds.EASY)));
        assertNull(lord.host.war);
    }

    private void know() {
        for (Site site : realm.sites.values()) lord.seen.add(site.id);
        lord.known.fill();
    }

    @ParameterizedTest
    @EnumSource(Odds.class)
    void theEnemyFitsTheArmyOfThePlayer(Odds odds) {
        know();
        assertEquals("", order(new Order.Declare(1, odds)));
        War war = lord.host.war;
        assertEquals(odds.men, (double) war.start(1) / war.start(0), .01);
        assertEquals(5, war.corps.stream().filter(c -> c.side == 1).count());
        assertEquals(realm.lords.get(1).name(), war.foe);
        assertEquals("Your battalions are in a war already.", order(new Order.Declare(1, odds)));
        assertEquals("Your battalions are in a war.", order(new Order.Disband(1)));
        assertEquals("Your battalions are in a war.", order(new Order.Lead(1, null)));
    }

    @Test
    void thePlayerPutsTheBattalionsAndThenTheBattleBegins() {
        War war = declare(Odds.EASY);
        run(realm, 50);
        assertEquals(0, war.tick, "it waits for the player");
        assertEquals("", order(new Order.Deploy(0, 200, 300)));
        assertEquals(200, war.corps.getFirst().x);
        assertEquals("", order(new Order.Deploy(0, 1400, -90)));
        assertEquals(WarOrders.LAST, war.corps.getFirst().x, "not among the enemies");
        assertEquals("There is no such battalion.", order(new Order.Deploy(5, 200, 300)));
        assertEquals("The battle did not begin.", order(new Order.Drive(List.of(0), 700, 600)));
        assertEquals("", order(new Order.Begin()));
        assertEquals("The battle goes on already.", order(new Order.Deploy(0, 200, 300)));
        assertEquals("The battle goes on already.", order(new Order.Begin()));
        run(realm, 50);
        assertEquals(50, war.tick);
    }

    @Test
    void theBattalionsFollowTheOrders() {
        War war = declare(Odds.EASY);
        order(new Order.Begin());
        Corps one = war.corps.get(0);
        Corps two = war.corps.get(1);
        assertEquals("", order(new Order.Stance(List.of(0, 1, 2, 3, 4), Will.HOLD)));
        double x = two.x;
        assertEquals("", order(new Order.Drive(List.of(0), 200, 200)));
        run(realm, 100);
        assertTrue(one.middleX < 400, "it goes to its place");
        assertEquals(x, two.x, .01, "it holds its place");
        assertEquals("", order(new Order.Storm(List.of(1), 6)));
        assertEquals(6, two.prey);
        assertEquals("", order(new Order.Array(List.of(1), Formation.WEDGE)));
        assertEquals(Formation.WEDGE, two.formation);
        assertEquals("", order(new Order.Stance(List.of(1), Will.AUTO)));
        assertEquals(Will.AUTO, two.will);
        assertEquals("This battalion does not fight.", order(new Order.Storm(List.of(1), 2)));
        assertEquals("Choose a battalion first.", order(new Order.Storm(List.of(7), 6)), "enemies do not follow");
        assertEquals("This needs a place or a target.", order(new Order.Stance(List.of(1), Will.GO)));
        assertEquals("No hero leads this battalion.", order(new Order.Inspire(0)));
        assertEquals("There is no such battalion.", order(new Order.Inspire(6)));
    }

    @Test
    void timeStandsStillOrGoesFaster() {
        War war = declare(Odds.EASY);
        order(new Order.Begin());
        assertEquals("", order(new Order.Tempo(0)));
        run(realm, 20);
        assertEquals(0, war.tick);
        assertEquals("", order(new Order.Tempo(4)));
        run(realm, 20);
        assertEquals(80, war.tick);
        assertFalse(realm.execute(P, new Order.Tempo(9)).ok());
    }

    @Test
    void theSameSeedGivesTheSameBattleAlsoAfterASave(@TempDir Path folder) throws IOException {
        Realm two = army(7, 32);
        for (Realm one : List.of(realm, two)) {
            one.execute(P, new Order.Declare(Campaigns.WILD, Odds.HARD));
            one.execute(P, new Order.Begin());
            run(one, 700);
        }
        assertEquals(picture(lord.host.war), picture(two.lords.getFirst().host.war));
        new Storage(folder).saveRealm(realm);
        Realm copy = new Storage(folder).loadRealm().orElseThrow();
        run(copy, 500);
        run(two, 500);
        assertEquals(picture(two.lords.getFirst().host.war), picture(copy.lords.getFirst().host.war));
    }

    @Test
    void aWinGivesLootGemsChestsAndGlory() {
        War war = declare(Odds.FAIR);
        order(new Order.Begin());
        run(realm, 900);
        int gems = lord.gems;
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        long wars = lord.deeds[Duty.WAR.ordinal()];
        end(war, 0);
        assertTrue(war.gems >= Odds.FAIR.gems && lord.gems >= gems + war.gems);
        assertTrue(lord.stock[Stuff.GOLD.ordinal()] >= gold + war.loot.gold() - 1 && war.loot.gold() > 2000);
        assertEquals(wars + 1, lord.deeds[Duty.WAR.ordinal()]);
        assertEquals(1, lord.host.won);
        assertEquals(Glory.COMMANDER, Glory.of(lord.host.laurels));
        assertEquals("The Horde of the Steppe", lord.host.triumphs.getFirst().foe());
        assertNull(lord.host.menace, "it does not come again at once");
        assertEquals(100_000 - war.fallen, lord.host.ready(), 5);
        assertTrue(war.fallen > 0 && war.saved > 0);
        int prizes = lord.prizes.size();
        assertEquals("", order(new Order.Withdraw()));
        assertNull(lord.host.war);
        assertEquals(prizes + war.royals, lord.prizes.size());
    }

    @Test
    void aDefeatCostsSoldiersAndNothingElse() {
        int heroes = lord.heroes.size();
        long sites = own();
        War war = declare(Odds.EASY);
        order(new Order.Begin());
        run(realm, 900);
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        end(war, 1);
        assertEquals(1, lord.host.lost);
        assertEquals(0, lord.host.laurels);
        assertEquals(Price.FREE, war.loot);
        assertTrue(lord.stock[Stuff.GOLD.ordinal()] >= gold);
        assertTrue(lord.host.ready() < 100_000 && lord.host.ready() > 0);
        assertEquals(heroes, lord.heroes.size());
        assertEquals(sites, own());
        assertNotNull(lord.host.menace, "the player can try again");
        assertEquals("", order(new Order.Withdraw()));
    }

    private long own() {
        return realm.sites.values().stream().filter(s -> s.owner == P).count();
    }

    @Test
    void aTownThatLostNeedsTimeForANewArmy() {
        assertEquals("", order(new Order.Declare(1, Odds.EASY)));
        order(new Order.Begin());
        end(lord.host.war, 0);
        order(new Order.Withdraw());
        assertEquals("This town needs time for a new army.", order(new Order.Declare(1, Odds.EASY)));
        run(realm, 3000);
        assertEquals("", order(new Order.Declare(1, Odds.EASY)));
    }

    @Test
    void aSmallArmyGetsOnlyASmallPrize() {
        for (Battalion battalion : lord.host.battalions) battalion.soldiers = 400;
        War war = declare(Odds.HARD);
        order(new Order.Begin());
        end(war, 0);
        assertEquals(0, lord.host.laurels + war.gems + war.royals);
        assertTrue(war.loot.gold() < 150);
        assertEquals(0, lord.deeds[Duty.WAR.ordinal()]);
    }

    @Test
    void whoRetreatsKeepsTheOnesWhoLive() {
        declare(Odds.HARD);
        assertEquals("", order(new Order.Withdraw()));
        assertNull(lord.host.war);
        assertEquals(100_000, lord.host.ready(), "a battle that did not begin costs nothing");
        Hero hero = new Hero(Champion.ROWENA);
        lord.heroes.add(hero);
        order(new Order.Lead(1, Champion.ROWENA));
        War war = declare(Odds.HARD);
        order(new Order.Begin());
        run(realm, 100);
        assertEquals("", order(new Order.Withdraw()));
        run(realm, 100);
        assertEquals(1, hero.level, "nobody learns from a retreat at once");
        assertTrue(war.isPaid && war.isRetreat);
        assertEquals(1, war.winner);
        assertTrue(lord.host.ready() > 95_000);
        assertEquals("The battle is over.", order(new Order.Drive(List.of(0), 700, 600)));
    }

    @Test
    void eachGloryComesOneTime() {
        for (Glory glory : Glory.values()) assertEquals(glory, Glory.of(glory.laurels));
        lord.host.laurels = Glory.MARSHAL.laurels - 1;
        lord.host.glory = Glory.COMMANDER.ordinal();
        War war = declare(Odds.EASY);
        order(new Order.Begin());
        end(war, 0);
        assertTrue(war.isNewGlory);
        assertEquals(Glory.MARSHAL.ordinal(), lord.host.glory);
        order(new Order.Withdraw());
        lord.host.menace = Menace.DEAD;
        war = declare(Odds.EASY);
        order(new Order.Begin());
        end(war, 0);
        assertFalse(war.isNewGlory);
    }

    @Test
    void aWarChangesNothingForTheOthers() {
        Realm calm = army(7, 32);
        run(realm, 300);
        run(calm, 300);
        War war = declare(Odds.HARD);
        order(new Order.Begin());
        run(realm, 600);
        run(calm, 600);
        end(war, 0);
        run(calm, realm.ticks() - calm.ticks());
        order(new Order.Withdraw());
        run(realm, 1200);
        run(calm, 1200);
        assertEquals(others(calm), others(realm));
    }

    /** All that the rivals have, and the units of everybody. */
    private static String others(Realm realm) {
        StringBuilder text = new StringBuilder();
        for (Unit unit : realm.units.values()) text.append(unit.id).append(unit.kind).append(unit.owner).append(' ').append(unit.x).append(' ').append(unit.y).append(' ').append(unit.hp).append('\n');
        for (Lord lord : realm.lords.subList(1, realm.lords.size())) text.append(Arrays.toString(lord.stock)).append(lord.heroes.size()).append(lord.age);
        return text.toString();
    }

    @Test
    void aGameFromBeforeTheWarsContinues(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v4.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm old = new Storage(folder).loadRealm().orElseThrow();
        assertNotNull(old.lords.getFirst().host);
        run(old, 100);
        assertEquals(false, BattalionTest.view(old).get("isOpen"));
    }

    @Test
    void thePageGetsBlocksAndNotTheSecretsOfTheEnemy() {
        assertEquals(2, ((List<?>) BattalionTest.view(realm).get("foes")).size(), "the horde and the rival");
        War war = declare(Odds.FAIR);
        order(new Order.Begin());
        run(realm, 200);
        Map<?, ?> view = (Map<?, ?>) BattalionTest.view(realm).get("war");
        assertEquals(war.blocks.size(), ((List<?>) view.get("blocks")).size());
        for (Object one : (List<?>) view.get("corps")) {
            Map<?, ?> corps = (Map<?, ?>) one;
            if ((int) corps.get("side") == 1) assertEquals(-1, corps.get("prey"));
        }
    }

    @Test
    void whoOnlyWatchesWinsAgainstAnEasyEnemyAndSometimesAgainstAFairOne() {
        int easy = 0;
        int hard = 0;
        for (int seed = 1; seed <= 10; seed++) {
            if (watch(army(seed, 32), Odds.EASY)) easy++;
            if (watch(army(seed, 32), Odds.HARD)) hard++;
        }
        assertTrue(easy >= 7, "easy " + easy);
        assertTrue(hard <= 5, "hard " + hard);
    }

    private static boolean watch(Realm realm, Odds odds) {
        Lord lord = realm.lords.getFirst();
        realm.execute(P, new Order.Declare(Campaigns.WILD, odds));
        War war = lord.host.war;
        war.isBegun = true;
        for (Warfare warfare = new Warfare(war); war.winner < 0; ) warfare.advance();
        return war.winner == 0;
    }
}
