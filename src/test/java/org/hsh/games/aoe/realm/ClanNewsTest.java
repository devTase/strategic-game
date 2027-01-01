package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The help, the boss and the days of a clan, and what the page shows of them. */
class ClanNewsTest extends ClanScene {
    private static final int SECOND = Realm.TICKS_PER_SECOND;

    private String name(int town) {
        return realm.lords.get(town).name();
    }

    private double gap(int town) {
        Site one = realm.centre(P);
        Site two = realm.centre(town);
        return Math.hypot((double) one.x - two.x, (double) one.y - two.y);
    }

    // --- Help

    @Test
    void theNewsTellWhoSendsSomething() {
        join(ASHFORD, GOLDFEN);
        realm.lords.get(ASHFORD).stock[Stuff.WOOD.ordinal()] = 600;
        does(new ClanOrder.Ask(Stuff.WOOD));
        assertTrue(hasNews(name(ASHFORD) + " sends you 100 wood."));
        fellowship.askAt = 0;
        for (int town : List.of(ASHFORD, GOLDFEN)) realm.lords.get(town).stock[Stuff.FOOD.ordinal()] = 600;
        does(new ClanOrder.Ask(Stuff.FOOD));
        assertTrue(hasNews(name(ASHFORD) + " and " + name(GOLDFEN) + " send you 200 food."));
    }

    @Test
    void aMemberWaitsFiveMinutesForAnAnswerAndThenTheNextOneAsks() {
        join(ASHFORD);
        Lord poor = realm.lords.get(ASHFORD);
        poor.stock[Stuff.FOOD.ordinal()] = 99;
        run(Alms.PAUSE);
        assertNotNull(fellowship.plea);
        assertTrue(hasNews(name(ASHFORD) + " asks your clan for 100 food."));
        assertEquals(Map.of("town", ASHFORD, "stuff", Stuff.FOOD.ordinal(), "left", 3000), tab().get("plea"));
        run(3000 - SECOND);
        assertNotNull(fellowship.plea);
        run(SECOND);
        assertNull(fellowship.plea);
        poor.stock[Stuff.FOOD.ordinal()] = 99;
        run(Alms.PAUSE - SECOND);
        assertNull(fellowship.plea);
        run(SECOND);
        assertNotNull(fellowship.plea);
        fellowship.clan.towns.remove((Integer) ASHFORD);
        run(SECOND);
        assertNull(fellowship.plea, "it is not in the clan any more");
    }

    @Test
    void aMemberWith100PiecesAsksForNothing() {
        join(ASHFORD);
        for (Stuff stuff : Stuff.values()) realm.lords.get(ASHFORD).stock[stuff.ordinal()] = 100;
        fellowship.pleaAt = 0;
        new Alms(realm, me).check();
        assertNull(fellowship.plea);
    }

    // --- The boss

    @ParameterizedTest
    @EnumSource(Behemoth.class)
    void theBossesComeOneAfterTheOther(Behemoth boss) {
        fellowship.chases = 3 + boss.ordinal();
        join(ASHFORD);
        assertEquals(boss, fellowship.chase.boss);
        assertEquals(4 + boss.ordinal(), fellowship.chase.number);
        assertEquals(20_000, fellowship.chase.most);
    }

    @Test
    void theMembersWaitBetweenTwoAttacks() {
        join(ASHFORD, GOLDFEN);
        calm();
        Chase chase = boss(Behemoth.BARROWBACK, 100_000, 100_000);
        int first = fellowship.strikeAt;
        until(first - 1);
        assertEquals(100_000, chase.health);
        until(first + SECOND);
        assertEquals(99_000, chase.health);
        assertEquals(1800, fellowship.strikeAt - first, SECOND);
        assertEquals(5, fellowship.clan.points);
        until(first + 1700);
        assertEquals(99_000, chase.health);
        until(first + 4 * 1800 + 200);
        assertEquals(96_000, chase.health, "each of the two has two attacks for one day");
    }

    @Test
    void theEndOfABossHasItsNewsAndItsParts() {
        Clan clan = join(ASHFORD, GOLDFEN);
        calm();
        Chase chase = boss(Behemoth.MIREMAW, 20_000, 1000);
        chase.done.put(P, 10_000);
        chase.done.put(THORNWICK, 9000);
        double gold = realm.lords.get(ASHFORD).stock[Stuff.GOLD.ordinal()];
        int gems = me.gems;
        new Chases(realm, me).strike(ASHFORD);
        assertTrue(hasNews("Your clan defeats Old Miremaw."));
        assertEquals(105, clan.points);
        Fellowship.Fall fall = fellowship.falls.getFirst();
        assertEquals(List.of(List.of(P, 50, 1000), List.of(ASHFORD, 5, 100)), fall.shares(), "who left gets nothing");
        assertEquals(gold + 100, realm.lords.get(ASHFORD).stock[Stuff.GOLD.ordinal()]);
        assertEquals(Goods.ROYAL, fall.chest());
        assertTrue(me.gems >= gems + 50);
        assertNull(tab().get("chase"));
        Map<?, ?> view = (Map<?, ?>) ((List<?>) tab().get("falls")).getFirst();
        assertEquals(List.of(1, Behemoth.MIREMAW, true, 50, 1000, 50, Goods.ROYAL, fall.shares()),
                List.of(view.get("number"), view.get("boss"), view.get("isWon"), view.get("percent"), view.get("gold"), view.get("gems"), view.get("chest"), view.get("shares")));
    }

    @Test
    void aBossThatGoesAwayHasDifferentNews() {
        join(ASHFORD);
        boss(Behemoth.CINDERMOTH, 900_000, 900_000).days = 1;
        realm.dawn(DAY + 1);
        assertTrue(hasNews("Cindermoth goes away."));
        assertFalse(hasNews("Your clan defeats Cindermoth."));
    }

    @Test
    void thePlayerSeesOnlyTheLastThreeEnds() {
        join(ASHFORD);
        for (int i = 1; i <= 5; i++) {
            fellowship.chase = new Chase(i, Behemoth.BARROWBACK, 10, 7, 2000, 100);
            fellowship.left.put(ASHFORD, 2);
            new Chases(realm, me).strike(ASHFORD);
        }
        assertEquals(List.of(3, 4, 5), fellowship.falls.stream().map(Fellowship.Fall::number).toList());
        does(new ClanOrder.Cheer());
        assertEquals(List.of(4, 5), fellowship.falls.stream().map(Fellowship.Fall::number).toList());
    }

    @Test
    void thePageShowsTheBossAndTheAttacksOfToday() {
        join(ASHFORD);
        calm();
        boss(Behemoth.BARROWBACK, 50_000, 40_000);
        new Chases(realm, me).strike(ASHFORD);
        Map<?, ?> chase = (Map<?, ?>) tab().get("chase");
        assertEquals(List.of(Behemoth.BARROWBACK, 39_000, 50_000, 7, 2000, 100),
                List.of(chase.get("boss"), chase.get("health"), chase.get("most"), chase.get("days"), chase.get("gold"), chase.get("gems")));
        assertEquals(List.of(List.of(ASHFORD, 1000)), chase.get("done"));
        assertEquals(List.of(List.of(P, 3), List.of(ASHFORD, 1)), tab().get("left"));
    }

    // --- Who is in the clan

    @Test
    void thePageShowsTheClansAndTheirTowns() {
        run(SECOND);
        List<?> offers = (List<?>) tab().get("offers");
        assertEquals(1, offers.size());
        Clan clan = fellowship.others.getFirst();
        Map<?, ?> offer = (Map<?, ?>) offers.getFirst();
        assertEquals(List.of(clan.number, clan.name, 1), List.of(offer.get("number"), offer.get("name"), offer.get("level")));
        int town = clan.towns.getFirst();
        assertEquals(List.of(town, name(town), Age.FEUDAL.ordinal(), 5), ((List<?>) offer.get("towns")).getFirst());
        assertEquals(List.of(clan.banner.weave(), clan.banner.emblem(), clan.banner.cloth(), clan.banner.ink()), offer.get("banner"));
        assertNull(tab().get("clan"));
        does(new ClanOrder.Join(clan.number));
        assertEquals(List.of(), tab().get("offers"));
    }

    @Test
    void thePageShowsThePointsOfTheClan() {
        Clan clan = join(ASHFORD);
        clan.points = 950;
        Map<?, ?> view = (Map<?, ?>) tab().get("clan");
        assertEquals(List.of(950, 900, 1800, 2, 3), List.of(view.get("points"), view.get("from"), view.get("next"), view.get("waits"), view.get("level")));
        clan.points = 90_000;
        assertEquals(0, ((Map<?, ?>) tab().get("clan")).get("next"));
    }

    @Test
    void aNewLevelHasItsNews() {
        join(ASHFORD).points = 290;
        new Clans(realm, me).earn(9);
        assertFalse(hasNews("Your clan is now level 2."));
        new Clans(realm, me).earn(1);
        assertTrue(hasNews("Your clan is now level 2."));
    }

    @Test
    void theNearestTownsAreInTheClansAndEachClanHasItsNumber() {
        use(new Realm(5, Realm.WORLD, 99, Level.NORMAL));
        run(SECOND);
        assertEquals(List.of(1, 2, 3), fellowship.others.stream().map(c -> c.number).toList());
        assertEquals(3, fellowship.others.stream().map(c -> c.name).distinct().count());
        List<Integer> inside = fellowship.others.stream().flatMap(c -> c.towns.stream()).toList();
        assertEquals(12, inside.stream().distinct().count());
        for (Clan clan : fellowship.others) assertEquals(4, clan.towns.size());
        double farthest = inside.stream().mapToDouble(this::gap).max().orElseThrow();
        for (Lord lord : realm.lords) if (lord.id != P && !inside.contains(lord.id)) assertTrue(gap(lord.id) >= farthest);
        int first = fellowship.others.getFirst().number;
        does(new ClanOrder.Join(first));
        does(new ClanOrder.Quit());
        assertEquals(3, fellowship.others.size(), "the old clan waits with the others");
    }

    @Test
    void anInvitationHasItsNewsAndAFullClanTakesNobody() {
        join(ASHFORD);
        realm.bond(P, GOLDFEN).trust(GOLDFEN, 45);
        does(new ClanOrder.Invite(GOLDFEN));
        assertTrue(hasNews(name(GOLDFEN) + " joins your clan."));
        assertEquals(2, fellowship.left(GOLDFEN));
        does(new ClanOrder.Quit());
        fellowship.freeDay = 0;
        Clan full = new Clan(9, "Full House", BANNER, List.of(1, 2, 3, 1, 2, 3, 1, 2));
        fellowship.others.add(full);
        assertEquals("This clan has 8 towns already.", order(new ClanOrder.Join(9)));
        assertNull(fellowship.clan);
    }

    @Test
    void aClockThatGoesBackClosesNoClanForLong() {
        join(ASHFORD);
        does(new ClanOrder.Quit());
        assertEquals("You can join or make a clan again tomorrow.", tab().get("hold"));
        realm.dawn(DAY - 100);
        assertNull(tab().get("hold"));
        realm.dawn(DAY - 99);
        assertEquals(DAY - 99, fellowship.day);
    }

    @Test
    void aClanWithoutTownsIsGone() {
        fellowship.others.clear();
        Clan clan = new Clan(7, "Empty House", BANNER, List.of(ASHFORD));
        fellowship.others.add(clan);
        realm.lords.get(ASHFORD).isFallen = true;
        new Clans(realm, me).check();
        assertFalse(fellowship.others.contains(clan));
    }

    @Test
    void theMembersDoNotAttackWhileThePlayerFights() {
        join(ASHFORD);
        calm();
        Chase chase = boss(Behemoth.BARROWBACK, 100_000, 100_000);
        fellowship.ordeal = new Ordeal(1, Behemoth.BARROWBACK, List.of(), new double[0], 1, 0, 100);
        fellowship.strikeAt = 0;
        new Chases(realm, me).check();
        assertEquals(100_000, chase.health);
        fellowship.ordeal.isOver = true;
        new Chases(realm, me).check();
        assertEquals(99_000, chase.health);
    }

    @Test
    void thePageShowsTheTimeUntilTheNextHelp() {
        join(ASHFORD);
        run(50);
        fellowship.askAt = realm.ticks() + 70;
        assertEquals(70, tab().get("askIn"));
        run(100);
        assertEquals(0, tab().get("askIn"));
    }

    @Test
    void whoLeavesTheClanLeavesItsBossAndItsAttacks() {
        join(ASHFORD);
        does(new ClanOrder.Quit());
        assertNull(fellowship.chase);
        assertEquals(List.of(), tab().get("left"));
        assertEquals("You are in no clan.", order(new ClanOrder.Ask(Stuff.FOOD)));
        assertEquals("You are in no clan.", order(new ClanOrder.Quit()));
    }
}
