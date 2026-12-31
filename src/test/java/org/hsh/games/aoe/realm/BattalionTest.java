package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The battalions in the town: how many, how large, what they cost and who leads them. */
class BattalionTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = town(7, 32);
    private final Lord lord = realm.lords.getFirst();

    /** A game with one rival and a town of the player with this level. */
    static Realm town(long seed, int level) {
        Realm realm = new Realm(seed, Realm.SIZE, 1, Level.NORMAL);
        Lord lord = realm.lords.getFirst();
        for (Age age : Age.values()) if (Upgrades.first(age) <= level) lord.age = age;
        for (Site site : realm.sites.values()) if (site.owner == P && site.structure == Structure.TOWN_CENTER) site.level = level;
        for (int i = 0; i < 4; i++) lord.stock[i] = 50_000;
        return realm;
    }

    private Battalion raise(Arm arm) {
        assertEquals("", realm.execute(P, new Order.Raise(arm)).text());
        return lord.host.battalions.getLast();
    }

    private void refuse(Order order, String reason) {
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        int count = lord.host.battalions.size();
        assertEquals(reason, realm.execute(P, order).text());
        assertEquals(gold, lord.stock[Stuff.GOLD.ordinal()]);
        assertEquals(count, lord.host.battalions.size());
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    @Test
    void aBattalionGrowsWithTheTownTo20000() {
        assertEquals(19, Recruits.FIRST);
        assertEquals(1000, Recruits.most(19));
        assertEquals(20_000, Recruits.most(32));
        for (int level = 20; level <= Upgrades.MOST; level++) assertTrue(Recruits.most(level) > Recruits.most(level - 1), "level " + level);
        assertEquals(List.of(0, 3, 3, 4, 5, 5), List.of(Recruits.slots(18), Recruits.slots(19), Recruits.slots(21), Recruits.slots(22), Recruits.slots(25), Recruits.slots(32)));
    }

    @Test
    void aSmallTownHasNoBattalions() {
        Realm small = town(7, 18);
        assertEquals("Your town center needs level 19.", small.execute(P, new Order.Raise(Arm.FOOT)).text());
        assertEquals("Your town center needs level 19.", small.execute(P, new Order.Declare(-1, Odds.EASY)).text());
        assertEquals(false, view(small).get("isOpen"));
        assertEquals(50_000, small.lords.getFirst().stock[0]);
    }

    @ParameterizedTest
    @EnumSource(Arm.class)
    void theTownPaysAndTheSoldiersComeOneAfterTheOther(Arm arm) {
        int people = realm.people(P);
        double food = lord.stock[Stuff.FOOD.ordinal()];
        Battalion battalion = raise(arm);
        assertEquals(food - Recruits.price(arm, 32).food(), lord.stock[Stuff.FOOD.ordinal()], 1);
        assertEquals(0, battalion.ready());
        assertEquals(20_000, battalion.target);
        run(Realm.TICKS_PER_SECOND * 60);
        assertEquals(60 * Realm.TICKS_PER_SECOND * Recruits.rate(32), battalion.soldiers, 50);
        assertEquals(people, realm.people(P), "they need no room");
    }

    @Test
    void theNumberOfBattalionsHasALimit() {
        for (int i = 0; i < 5; i++) raise(Arm.FOOT);
        refuse(new Order.Raise(Arm.FOOT), "Your town cannot lead more battalions.");
        assertTrue(realm.execute(P, new Order.Disband(lord.host.battalions.getFirst().id)).ok());
        raise(Arm.RIDERS);
        assertEquals(5, lord.host.battalions.stream().map(b -> b.id).distinct().count());
    }

    @Test
    void whatIsNotPossibleChangesNothing() {
        refuse(new Order.Fill(0), "No soldiers are missing.");
        refuse(new Order.Disband(9), "There is no such battalion.");
        refuse(new Order.Lead(9, null), "There is no such battalion.");
        refuse(new Order.Withdraw(), "Your battalions are at home.");
        refuse(new Order.Begin(), "Your battalions are at home.");
        lord.host.menace = Menace.DEAD;
        refuse(new Order.Declare(-1, Odds.EASY), "Raise a battalion first.");
        lord.stock[Stuff.GOLD.ordinal()] = 10;
        assertFalse(realm.execute(P, new Order.Raise(Arm.FOOT)).ok());
        assertTrue(lord.host.battalions.isEmpty());
        assertEquals(50_000, lord.stock[Stuff.FOOD.ordinal()]);
    }

    @Test
    void theTownPaysOnlyForTheSoldiersWhoAreMissing() {
        Battalion battalion = raise(Arm.FOOT);
        battalion.soldiers = battalion.target;
        battalion.lose(5000);
        assertEquals(15_000, battalion.ready());
        run(Realm.TICKS_PER_SECOND * 5);
        assertEquals(15_000, battalion.ready(), "losses stay lost");
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        assertTrue(realm.execute(P, new Order.Fill(0)).ok());
        assertEquals(Recruits.price(Arm.FOOT, 32).gold() / 4.0, gold - lord.stock[Stuff.GOLD.ordinal()], 11);
        assertEquals(20_000, battalion.target);
    }

    @Test
    void aHeroLeadsOneBattalionAndMakesItBetter() {
        Battalion one = raise(Arm.FOOT);
        Battalion two = raise(Arm.SPEARS);
        assertEquals("You do not have this hero.", realm.execute(P, new Order.Lead(one.id, Champion.ROWENA)).text());
        Hero hero = new Hero(Champion.ROWENA);
        lord.heroes.add(hero);
        War war = new War(1, "Nobody", -1, null, Odds.FAIR, 20_000, 1);
        Corps.Skill plain = new Skills(realm, lord).own(one, Kind.ROYAL_GUARD, war);
        assertTrue(realm.execute(P, new Order.Lead(one.id, Champion.ROWENA)).ok());
        Corps.Skill led = new Skills(realm, lord).own(one, Kind.ROYAL_GUARD, war);
        hero.level = 12;
        Corps.Skill high = new Skills(realm, lord).own(one, Kind.ROYAL_GUARD, war);
        assertTrue(led.hit() > plain.hit() && led.guard() > plain.guard() && high.hit() > led.hit() && plain.zeal() == 0 && led.zeal() > 0);
        assertTrue(realm.execute(P, new Order.Lead(two.id, Champion.ROWENA)).ok());
        assertNull(one.hero, "nobody leads two battalions");
        assertTrue(realm.execute(P, new Order.Lead(two.id, null)).ok());
        assertNull(two.hero);
    }

    @ParameterizedTest
    @EnumSource(Talent.class)
    void eachTalentHasItsWords(Talent talent) {
        assertFalse(Skills.effect(talent).isBlank());
    }

    @Test
    void recruitsComeAlsoWhileThePlayerIsAway() {
        Battalion battalion = raise(Arm.RIDERS);
        realm.rest(120);
        assertEquals(1200 * Recruits.rate(32), battalion.soldiers, 50);
        realm.rest(8 * 3600);
        assertEquals(20_000, battalion.ready());
    }

    @Test
    void aGreatEnemyOffersABattleAndLeavesAgain() {
        run(Realm.TICKS_PER_SECOND);
        Menace first = lord.host.menace;
        assertNotNull(first);
        assertTrue(lord.notices.stream().anyMatch(n -> n.text().equals(first.label + " offers you a battle.") && n.tone() == Notice.Tone.NEWS));
        lord.host.menaceLeft = 5;
        run(Realm.TICKS_PER_SECOND);
        assertNull(lord.host.menace);
        lord.host.menaceLeft = 5;
        run(Realm.TICKS_PER_SECOND);
        assertEquals(first.next(), lord.host.menace);
        assertNull(lord.host.war, "it never comes by surprise");
    }

    @Test
    void theBattalionsGoWithTheTownToTheWorld() {
        raise(Arm.FOOT).soldiers = 777;
        lord.host.laurels = 9;
        Realm world = realm.widen(3, Realm.WORLD, 9, Level.NORMAL);
        Host host = world.lords.getFirst().host;
        assertEquals(777, host.battalions.getFirst().ready());
        assertEquals(9, host.laurels);
    }

    static Map<?, ?> view(Realm realm) {
        return (Map<?, ?>) RealmView.state(realm, P, 0).get("host");
    }
}
