package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who is in a clan, its peace, its help, its boss and its prizes. */
class ClanTest {
    private static final int P = Realm.PLAYER;
    private static final int ASHFORD = 1;
    private static final int GOLDFEN = 2;
    private static final int THORNWICK = 3;
    private static final int SECOND = Realm.TICKS_PER_SECOND;
    private static final int MINUTE = 60 * SECOND;
    private static final long DAY = 20_000;
    private static final Banner BANNER = new Banner(Weave.PLAIN, Emblem.OAK, 1, 5);

    private Realm realm;
    private Lord me;

    @BeforeEach
    void aSmallValley() {
        use(new Realm(5, Realm.SIZE, 3, Level.NORMAL));
        realm.rivals.clear();
    }

    /** All towns have the Feudal Age and level 5. */
    private void use(Realm one) {
        take(one);
        for (Lord lord : one.lords) {
            lord.age = Age.FEUDAL;
            realm.centre(lord.id).level = 5;
        }
        realm.dawn(DAY);
    }

    /** This map as it is. */
    private void take(Realm one) {
        realm = one;
        me = one.lords.getFirst();
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply order(ClanOrder order) {
        return realm.execute(P, order);
    }

    private void does(ClanOrder order) {
        assertEquals("", order(order).text());
    }

    /** The player joins a clan with these towns. */
    private Clan join(Integer... towns) {
        Clan clan = new Clan(++me.fellowship.lastClan, "Oaken Shield", BANNER, List.of(towns));
        me.fellowship.others.clear();
        me.fellowship.others.add(clan);
        does(new ClanOrder.Join(clan.number));
        return clan;
    }

    private Fellowship fellowship() {
        return me.fellowship;
    }

    /** Each member does exactly 1,000 damage with an attack in the Feudal Age. */
    private void calm() {
        fellowship().luck = new Random() {
            @Override
            public double nextDouble() {
                return .5;
            }
        };
    }

    private void boss(int most, int health, int days) {
        fellowship().chase = new Chase(1, Behemoth.BARROWBACK, most, days, 2000, 100);
        fellowship().chase.health = health;
    }

    private Map<?, ?> tab() {
        return (Map<?, ?>) ClanView.add(RealmView.state(realm, P, 0), realm).get("clan");
    }

    private int stock(int lord, Stuff stuff) {
        return (int) realm.lords.get(lord).stock[stuff.ordinal()];
    }

    private void stock(int lord, Stuff stuff, int amount) {
        realm.lords.get(lord).stock[stuff.ordinal()] = amount;
    }

    private boolean hears(String text) {
        return me.notices.stream().anyMatch(n -> n.text().equals(text));
    }

    private Hero hero(Champion champion) {
        Hero hero = new Hero(champion);
        me.heroes.add(hero);
        return hero;
    }

    // --- Who is in the clan

    @Test
    void aTownOfLevel5JoinsOneOfThreeClansNearIt() {
        use(new Realm(3, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL));
        realm.rivals.clear();
        run(SECOND);
        List<Clan> offers = List.copyOf(fellowship().others);
        assertEquals(3, offers.size());
        assertEquals(3, offers.stream().map(c -> c.name).distinct().count());
        List<Integer> near = realm.lords.stream().filter(l -> l != me).sorted((a, b) -> Double.compare(gap(a), gap(b))).limit(12).map(l -> l.id).toList();
        List<Integer> all = offers.stream().flatMap(c -> c.towns.stream()).toList();
        assertEquals(12, new HashSet<>(all).size());
        assertEquals(new HashSet<>(near), new HashSet<>(all));
        for (Clan clan : offers) assertEquals(4, clan.towns.size());
        Clan oak = new Clan(offers.getFirst().number, "Oaken Shield", BANNER, offers.getFirst().towns);
        fellowship().others.set(0, oak);
        does(new ClanOrder.Join(oak.number));
        Map<?, ?> shown = (Map<?, ?>) tab().get("clan");
        assertEquals("Oaken Shield", shown.get("name"));
        assertEquals(List.of(BANNER.weave(), BANNER.emblem(), BANNER.cloth(), BANNER.ink()), shown.get("banner"));
        assertEquals(5, ((List<?>) shown.get("towns")).size());
        assertEquals(1, shown.get("level"));
        assertEquals(0, shown.get("points"));
        assertEquals(List.of(), tab().get("offers"));
        assertEquals("Leave your clan first.", order(new ClanOrder.Join(offers.get(1).number)).text());
    }

    private double gap(Lord lord) {
        Site home = realm.centre(P);
        Site site = realm.centre(lord.id);
        return Math.hypot(home.x - site.x, home.y - site.y);
    }

    @Test
    void aTownThatTrustsThePlayerJoinsHisOwnClanAndADifferentOneRefuses() {
        Bond goldfen = realm.bond(P, GOLDFEN);
        realm.bond(P, ASHFORD).trust(ASHFORD, 45);
        goldfen.trust(GOLDFEN, 44);
        does(new ClanOrder.Found("Iron Oak", BANNER));
        does(new ClanOrder.Invite(ASHFORD));
        assertEquals("They do not trust you enough. Gifts and trade help.", order(new ClanOrder.Invite(GOLDFEN)).text());
        assertEquals("Iron Oak", fellowship().clan.name);
        assertEquals(List.of(P, ASHFORD), fellowship().clan.towns);
        assertEquals(44, goldfen.trust(GOLDFEN));
        assertTrue(realm.isEnemy(P, GOLDFEN));
    }

    @Test
    void aClanWith8TownsTakesNoOtherTown() {
        use(new Realm(3, Realm.WORLD, 9, Level.NORMAL));
        join(1, 2, 3, 4, 5, 6, 7);
        realm.bond(P, 8).trust(8, 45);
        assertEquals("Your clan has 8 towns already.", order(new ClanOrder.Invite(8)).text());
        assertEquals(8, fellowship().clan.towns.size());
        assertFalse(fellowship().clan.towns.contains(8));
    }

    @Test
    void aTownOfLevel4CannotJoinOrMakeAClan() {
        realm.centre(P).level = 4;
        run(SECOND);
        assertTrue(fellowship().others.isEmpty());
        fellowship().others.add(new Clan(1, "Oaken Shield", BANNER, List.of(ASHFORD)));
        String reason = "A clan needs a town center of level 5.";
        assertEquals(reason, order(new ClanOrder.Join(1)).text());
        assertEquals(reason, order(new ClanOrder.Found("Iron Oak", BANNER)).text());
        assertNull(fellowship().clan);
        assertTrue(realm.isEnemy(P, ASHFORD));
    }

    @ParameterizedTest
    @CsvSource({"A", "ThisNameHasMoreThan20", "<b>Oak</b>", "Oak  /  Iron", "''"})
    void aClanNeedsAGoodName(String name) {
        assertEquals("A name has 2 to 20 letters or numbers.", order(new ClanOrder.Found(name, BANNER)).text());
        assertNull(fellowship().clan);
    }

    @Test
    void aClanNeedsAFreeNameAndTwoColours() {
        fellowship().others.add(new Clan(1, "Oaken Shield", BANNER, List.of(ASHFORD)));
        assertEquals("A different clan has this name.", order(new ClanOrder.Found(" oaken  shield ", BANNER)).text());
        for (Banner banner : List.of(new Banner(Weave.PLAIN, Emblem.OAK, 2, 2), new Banner(Weave.PLAIN, Emblem.OAK, 6, 2), new Banner(Weave.PLAIN, Emblem.OAK, 2, -1)))
            assertEquals("Choose two different colours.", order(new ClanOrder.Found("Iron Oak", banner)).text());
        assertEquals("This clan is not there any more.", order(new ClanOrder.Join(7)).text());
        does(new ClanOrder.Found("Iron  Oak", BANNER));
        assertEquals("Iron Oak", fellowship().clan.name);
        assertEquals("Leave your clan first.", order(new ClanOrder.Found("Iron Ash", BANNER)).text());
    }

    @Test
    void anInvitationNeedsARealTown() {
        assertEquals("You are in no clan.", order(new ClanOrder.Invite(ASHFORD)).text());
        join(ASHFORD);
        assertEquals("Ashford is in your clan already.", order(new ClanOrder.Invite(ASHFORD)).text());
        for (int town : new int[]{-1, P, 4}) assertEquals("There is no such town.", order(new ClanOrder.Invite(town)).text());
        realm.lords.get(GOLDFEN).isFallen = true;
        assertEquals("This town has fallen.", order(new ClanOrder.Invite(GOLDFEN)).text());
    }

    @Test
    void aTownLeavesItsOldClanForTheOneOfThePlayer() {
        Clan old = new Clan(9, "Old Tusk", BANNER, List.of(ASHFORD, GOLDFEN));
        fellowship().others.add(old);
        does(new ClanOrder.Found("Iron Oak", BANNER));
        realm.bond(P, ASHFORD).trust(ASHFORD, 60);
        int health = fellowship().chase.health;
        does(new ClanOrder.Invite(ASHFORD));
        assertEquals(List.of(GOLDFEN), old.towns);
        assertEquals(health + 10_000, fellowship().chase.health);
        assertEquals(health + 10_000, fellowship().chase.most);
        assertEquals(2, fellowship().left(ASHFORD));
    }

    @Test
    void aRivalHasNoClan() {
        assertFalse(realm.execute(ASHFORD, new ClanOrder.Found("Iron Oak", BANNER)).ok());
        assertNull(realm.lords.get(ASHFORD).fellowship.clan);
    }

    // --- Peace

    private static void set(Rival rival, String field, Object value) throws ReflectiveOperationException {
        Field one = Rival.class.getDeclaredField(field);
        one.setAccessible(true);
        one.set(rival, value);
    }

    private static void send(Rival rival, List<Integer> people) throws ReflectiveOperationException {
        Field one = Rival.class.getDeclaredField("wave");
        one.setAccessible(true);
        List.class.getMethod("addAll", Collection.class).invoke(one.get(rival), people);
    }

    /** 14 soldiers of Ashford are on their way, 14 tiles in front of the town of the player. */
    private List<Unit> attack() throws ReflectiveOperationException {
        Rival rival = realm.rivals.stream().filter(r -> r.id() == ASHFORD).findFirst().orElseThrow();
        Site home = realm.centre(P);
        List<Unit> army = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            int tile = realm.freeTile(home.x + i % 5, home.y + home.structure.size + 14 + i / 5);
            army.add(realm.add(ASHFORD, Kind.SWORDSMAN, tile % realm.size + .5, tile / realm.size + .5));
        }
        List<Integer> people = army.stream().map(u -> u.id).toList();
        send(rival, people);
        set(rival, "waveSize", 14);
        set(rival, "waveGoal", home.id);
        assertTrue(realm.execute(ASHFORD, new Order.March(people, home.centreX(), home.y + 5.0)).ok());
        return army;
    }

    @Test
    void membersAndThePlayerHavePeaceInBothDirections() throws ReflectiveOperationException {
        use(new Realm(5, Realm.SIZE, 3, Level.NORMAL));
        Site home = realm.centre(P);
        realm.lords.get(ASHFORD).known.fill();
        List<Unit> army = attack();
        Site tower = realm.raise(P, Structure.WATCH_TOWER, home.x - 5, home.y + home.structure.size + 6);
        tower.finish();
        run(SECOND);
        assertTrue(realm.isEnemy(P, ASHFORD) && realm.isEnemy(P, GOLDFEN));
        join(ASHFORD, GOLDFEN);
        for (Unit unit : army) unit.hp = unit.maxHp();
        double own = realm.sites.values().stream().filter(s -> s.owner == P).mapToDouble(s -> s.hp).sum();
        double before = army.stream().mapToDouble(u -> Math.hypot(u.x - home.x, u.y - home.y)).average().orElseThrow();
        run(40 * SECOND);
        assertEquals(own, realm.sites.values().stream().filter(s -> s.owner == P).mapToDouble(s -> s.hp).sum());
        assertEquals(14, army.stream().filter(u -> u.hp == u.maxHp()).count());
        double after = army.stream().mapToDouble(u -> Math.hypot(u.x - home.x, u.y - home.y)).average().orElseThrow();
        assertTrue(after > before + 10, before + " -> " + after);
        List<?> towns = (List<?>) RealmView.state(realm, P, 0).get("towns");
        for (Object town : towns) assertEquals(((Map<?, ?>) town).get("id").equals(THORNWICK) ? Pact.WAR : Pact.TRUCE, ((Map<?, ?>) town).get("pact"));
        assertTrue(realm.isEnemy(ASHFORD, GOLDFEN));
        assertTrue(realm.isEnemy(P, THORNWICK));
        assertFalse(realm.execute(P, new Order.Attack(List.of(realm.add(P, Kind.SWORDSMAN, home.x, home.y + 6.5).id), realm.centre(ASHFORD).id)).ok());
    }

    @Test
    void thePeaceWithOneMemberCannotEndAlone() {
        join(ASHFORD, GOLDFEN);
        assertEquals("Ashford is in your clan. Only who leaves it can end this peace.", realm.execute(P, new Order.EndPeace(ASHFORD)).text());
        assertFalse(realm.execute(ASHFORD, new Order.EndPeace(P)).ok());
        assertFalse(realm.isEnemy(P, ASHFORD));
    }

    @Test
    void aTruceThatEndsInAClanBringsNoWar() {
        realm.bond(P, ASHFORD).pact = Pact.TRUCE;
        realm.bond(P, ASHFORD).until = realm.ticks() + 700;
        join(ASHFORD);
        run(2 * MINUTE);
        assertEquals(Pact.WAR, realm.bond(P, ASHFORD).pact);
        assertFalse(realm.isEnemy(P, ASHFORD));
        assertTrue(me.notices.stream().noneMatch(n -> n.text().contains("Ashford")));
    }

    @Test
    void thePeaceOfTheClanEndsOneMinuteAfterThePlayerLeaves() {
        realm.bond(P, GOLDFEN).pact = Pact.ALLIANCE;
        realm.bond(P, ASHFORD).trust(ASHFORD, 20);
        realm.bond(P, GOLDFEN).trust(GOLDFEN, 50);
        join(ASHFORD, GOLDFEN);
        does(new ClanOrder.Quit());
        assertEquals(20, realm.bond(P, ASHFORD).trust(ASHFORD));
        assertEquals(50, realm.bond(P, GOLDFEN).trust(GOLDFEN));
        assertNull(tab().get("clan"));
        assertNull(tab().get("chase"));
        assertEquals("You can join or make a clan again tomorrow.", tab().get("hold"));
        assertEquals("You can join or make a clan again tomorrow.", order(new ClanOrder.Join(fellowship().others.getFirst().number)).text());
        run(MINUTE - 1);
        assertFalse(realm.isEnemy(P, ASHFORD));
        assertFalse(hears("You are at war with Ashford."));
        run(1);
        assertTrue(realm.isEnemy(P, ASHFORD));
        assertTrue(hears("You are at war with Ashford."));
        assertTrue(realm.isAlly(P, GOLDFEN));
        realm.dawn(DAY + 1);
        assertNull(tab().get("hold"));
        does(new ClanOrder.Join(fellowship().others.getFirst().number));
        does(new ClanOrder.Quit());
        assertEquals("You are in no clan.", order(new ClanOrder.Quit()).text());
    }

    @Test
    void theClanKeepsItsPointsAndThePrizesThatWereTaken() {
        Clan clan = join(ASHFORD);
        clan.points = 950;
        does(new ClanOrder.TakeLevel());
        does(new ClanOrder.Quit());
        realm.dawn(DAY + 1);
        does(new ClanOrder.Join(clan.number));
        assertEquals(950, fellowship().clan.points);
        assertEquals(1, fellowship().clan.waiting());
        does(new ClanOrder.TakeLevel());
        assertEquals("No prize of your clan waits.", order(new ClanOrder.TakeLevel()).text());
    }

    @Test
    void aMemberThatFallsLeavesAFreePlaceInTheClan() {
        use(new Realm(3, Realm.WORLD, 9, Level.NORMAL));
        realm.rivals.clear();
        join(1, 2, 3, 4, 5, 6, 7);
        boss(80_000, 25_000, 5);
        fellowship().chase.done.put(ASHFORD, 10_000);
        fellowship().left.clear();
        realm.remove(realm.centre(ASHFORD));
        run(2 * SECOND);
        assertEquals(7, fellowship().clan.towns.size());
        assertFalse(fellowship().clan.towns.contains(ASHFORD));
        assertTrue(hears("Ashford has fallen."), me.notices.toString());
        assertEquals(25_000, fellowship().chase.health);
        for (int town = 2; town <= 7; town++) assertFalse(realm.isEnemy(P, town));
    }

    @Test
    void aSmallMapWithOneRivalHasAClanWithOneOtherTown() {
        use(new Realm(5, Realm.SIZE, 1, Level.NORMAL));
        realm.rivals.clear();
        run(SECOND);
        assertEquals(1, fellowship().others.size());
        assertEquals(List.of(ASHFORD), fellowship().others.getFirst().towns);
        does(new ClanOrder.Join(fellowship().others.getFirst().number));
        assertEquals(List.of(P, ASHFORD), fellowship().clan.towns);
        assertEquals(20_000, fellowship().chase.health);
        assertEquals(3, fellowship().left(P));
        assertEquals(false, RealmView.state(realm, P, 0).get("isWon"));
    }

    // --- Help

    @Test
    void membersWithEnoughWoodSendItWhenThePlayerAsksForHelp() {
        join(ASHFORD, GOLDFEN, THORNWICK);
        stock(P, Stuff.WOOD, 50);
        stock(ASHFORD, Stuff.WOOD, 600);
        stock(GOLDFEN, Stuff.WOOD, 500);
        stock(THORNWICK, Stuff.WOOD, 499);
        does(new ClanOrder.Ask(Stuff.WOOD));
        assertEquals(List.of(250, 500, 400, 499), IntStream.range(0, 4).mapToObj(i -> stock(i, Stuff.WOOD)).toList());
        assertEquals(10 * MINUTE, tab().get("askIn"));
        assertEquals(10, fellowship().clan.points);
    }

    @Test
    void thePlayerWaits10MinutesBeforeHeAsksAgain() {
        assertEquals("You are in no clan.", order(new ClanOrder.Ask(Stuff.WOOD)).text());
        join(ASHFORD);
        stock(ASHFORD, Stuff.FOOD, 200);
        assertEquals("No town of your clan has enough food now.", order(new ClanOrder.Ask(Stuff.FOOD)).text());
        stock(ASHFORD, Stuff.FOOD, 2000);
        does(new ClanOrder.Ask(Stuff.FOOD));
        int before = stock(P, Stuff.FOOD);
        fellowship().askAt = realm.ticks() + 1;
        assertEquals("Your clan helped you a short time ago.", order(new ClanOrder.Ask(Stuff.FOOD)).text());
        assertEquals(before, stock(P, Stuff.FOOD));
        assertEquals(10, fellowship().clan.points);
        fellowship().askAt = realm.ticks();
        does(new ClanOrder.Ask(Stuff.FOOD));
        realm.rest(600);
        does(new ClanOrder.Ask(Stuff.FOOD));
    }

    @Test
    void thePlayerGivesAMemberTheFoodThatItAsksFor() {
        join(ASHFORD, GOLDFEN);
        fellowship().clan.points = 40;
        for (int town : List.of(ASHFORD, GOLDFEN)) for (Stuff stuff : Stuff.values()) stock(town, stuff, 400);
        stock(ASHFORD, Stuff.FOOD, 30);
        run(Alms.PAUSE);
        assertEquals(new Fellowship.Plea(ASHFORD, Stuff.FOOD, realm.ticks() + 5 * MINUTE), fellowship().plea);
        stock(P, Stuff.FOOD, 250);
        stock(ASHFORD, Stuff.FOOD, 30);
        double trust = realm.bond(P, ASHFORD).trust(ASHFORD);
        fellowship().clan.points = 40;
        does(new ClanOrder.Aid(true));
        assertEquals(150, stock(P, Stuff.FOOD));
        assertEquals(130, stock(ASHFORD, Stuff.FOOD));
        assertEquals(50, fellowship().clan.points);
        assertNull(tab().get("plea"));
        assertTrue(realm.bond(P, ASHFORD).trust(ASHFORD) > trust);
        assertEquals("Nobody asks for help.", order(new ClanOrder.Aid(true)).text());
    }

    @Test
    void aNoToAMemberCostsNothing() {
        join(ASHFORD);
        fellowship().plea = new Fellowship.Plea(ASHFORD, Stuff.WOOD, realm.ticks() + 100);
        stock(P, Stuff.WOOD, 99);
        assertFalse(order(new ClanOrder.Aid(true)).ok());
        assertNotNull(fellowship().plea);
        double trust = realm.bond(P, ASHFORD).trust(ASHFORD);
        does(new ClanOrder.Aid(false));
        assertNull(fellowship().plea);
        assertEquals(99, stock(P, Stuff.WOOD));
        assertEquals(trust, realm.bond(P, ASHFORD).trust(ASHFORD));
        assertEquals(0, fellowship().clan.points);
    }

    // --- The boss

    @Test
    void theThirdAttackOfARealDayHurtsTheClanBossAndIsTheLastOne() {
        join(ASHFORD);
        boss(50_000, 50_000, 5);
        fellowship().chase.done.put(P, 3000);
        fellowship().left.put(P, 1);
        fellowship().left.put(ASHFORD, 0);
        Site home = realm.centre(P);
        List<Unit> people = new ArrayList<>();
        for (int i = 0; i < 6; i++) people.add(realm.add(P, Kind.SWORDSMAN, home.x + i, home.y + 6.5));
        people.getFirst().hp = 7;
        for (Unit unit : people) unit.squad = 1;
        List<Integer> before = people.stream().map(u -> u.hp).toList();
        does(new ClanOrder.Assail(1, List.of()));
        run(60);
        fellowship().ordeal.damage = 1200;
        fellowship().ordeal.fury = 0;
        new Ordeals(realm, me).finish();
        assertEquals(48_800, fellowship().chase.health);
        assertEquals(4200, fellowship().chase.done(P));
        assertEquals(before, people.stream().map(u -> realm.units.get(u.id).hp).toList());
        assertEquals(1200, ((Map<?, ?>) tab().get("fight")).get("dealt"));
        does(new ClanOrder.Retreat());
        assertTrue(((List<?>) tab().get("left")).contains(List.of(P, 0)));
        assertEquals("You have no attacks left today.", order(new ClanOrder.Assail(1, List.of())).text());
        assertEquals(48_800, fellowship().chase.health);
    }

    @Test
    void theOtherMembersAttackTheClanBossWhileThePlayerIsAway() {
        join(ASHFORD, GOLDFEN);
        calm();
        boss(50_000, 30_000, 5);
        fellowship().left.replaceAll((town, left) -> 0);
        realm.dawn(DAY + 2);
        assertEquals(22_000, fellowship().chase.health);
        assertEquals(4000, fellowship().chase.done(ASHFORD));
        assertEquals(4000, fellowship().chase.done(GOLDFEN));
        assertEquals(3, fellowship().chase.days);
        assertEquals(3, fellowship().left(P));
        realm.dawn(DAY + 2);
        assertEquals(22_000, fellowship().chase.health);
        // The clock of the computer goes back.
        realm.dawn(DAY);
        assertEquals(22_000, fellowship().chase.health);
    }

    @Test
    void eachMemberGetsItsPartOfThePrizeWhenTheClanBossFalls() {
        join(ASHFORD, GOLDFEN, THORNWICK);
        calm();
        boss(50_000, 1000, 5);
        fellowship().chase.done.putAll(Map.of(P, 20_000, ASHFORD, 16_500, GOLDFEN, 12_500, THORNWICK, 0));
        fellowship().clan.points = 195;
        for (int town = 0; town < 4; town++) stock(town, Stuff.GOLD, 0);
        int gems = me.gems;
        int prizes = me.prize;
        new Chases(realm, me).strike(ASHFORD);
        Fellowship.Fall fall = fellowship().falls.getFirst();
        assertEquals(List.of(40, 800, 40), List.of(fall.percent(), fall.gold(), fall.gems()));
        assertEquals(Goods.ROYAL, fall.chest());
        assertTrue(fall.isWon());
        assertEquals(prizes + 1, me.prize);
        Prize chest = me.prizes.getLast();
        assertEquals(800 + chest.gold(), stock(P, Stuff.GOLD));
        assertEquals(gems + 40 + chest.gems(), me.gems);
        assertEquals(List.of(700, 500, 0), IntStream.range(1, 4).mapToObj(i -> stock(i, Stuff.GOLD)).toList());
        assertEquals(300, fellowship().clan.points);
        assertEquals(2, fellowship().clan.level());
        assertEquals(1, ((Map<?, ?>) tab().get("clan")).get("waits"));
        assertNull(fellowship().chase);
        gems = me.gems;
        does(new ClanOrder.TakeLevel());
        assertEquals(prizes + 2, me.prize);
        assertEquals(gems + 10 + me.prizes.getLast().gems(), me.gems);
        assertEquals("The next boss comes tomorrow.", order(new ClanOrder.Assail(0, List.of())).text());
        realm.dawn(DAY + 1);
        assertEquals(40_000, fellowship().chase.most);
        does(new ClanOrder.Cheer());
        assertFalse(order(new ClanOrder.Cheer()).ok());
    }

    @ParameterizedTest
    @CsvSource({"2499,", "2500,CHEST", "9999,CHEST", "10000,ROYAL"})
    void theChestDependsOnThePartOfTheDamage(int damage, Goods chest) {
        join(ASHFORD);
        boss(50_000, 1, 5);
        fellowship().chase.done.put(P, damage);
        int prizes = me.prize;
        new Chases(realm, me).strike(ASHFORD);
        assertEquals(chest, fellowship().falls.getFirst().chest());
        assertEquals(prizes + (chest == null ? 0 : 1), me.prize);
    }

    @Test
    void theBossFallsWhileThePlayerIsAwayAndTheNextOneComes() {
        join(ASHFORD, GOLDFEN);
        calm();
        boss(30_000, 3000, 5);
        realm.dawn(DAY + 1);
        assertEquals(1, fellowship().falls.size());
        assertEquals(30_000, fellowship().chase.most);
        assertEquals(26_000, fellowship().chase.health);
        assertEquals(Behemoth.MIREMAW, fellowship().chase.boss);
    }

    @Test
    void aBossGoesAwayAfter7DaysAndPaysForItsLostHealth() {
        join(ASHFORD);
        calm();
        int first = fellowship().chase.number;
        boss(200_000, 190_000, 7);
        fellowship().chase.done.put(P, 10_000);
        stock(P, Stuff.GOLD, 0);
        realm.dawn(DAY + 6);
        assertEquals(first, fellowship().chase.number);
        realm.dawn(DAY + 7);
        Fellowship.Fall fall = fellowship().falls.getFirst();
        assertFalse(fall.isWon());
        assertEquals(List.of(5, 100, 5), List.of(fall.percent(), fall.gold(), fall.gems()));
        assertTrue(fellowship().chase.number > first);
    }

    @Test
    void aLongTimeWithoutThePlayerIsNotEndless() {
        join(ASHFORD);
        realm.dawn(DAY + 5000);
        assertTrue(fellowship().chases <= 1 + Chases.LONGEST);
        assertTrue(fellowship().falls.size() <= 3);
    }

    @Test
    void theBossIsStrongerInALaterAge() {
        me.age = Age.CASTLES;
        join(ASHFORD);
        assertEquals(16_000 + 10_000, fellowship().chase.most);
        assertEquals(3200, fellowship().chase.gold);
        assertEquals(700, Chases.blow(Age.DARK), .01);
        assertEquals(1000, Chases.blow(Age.FEUDAL), .01);
        assertEquals(3400, Chases.blow(Age.GOLDEN), .01);
    }

    @Test
    void theMembersAttackDuringTheFirstDay() {
        join(ASHFORD, GOLDFEN);
        run(20 * MINUTE);
        assertTrue(fellowship().chase.health < 30_000 - 3000, "health " + fellowship().chase.health);
        assertEquals(0, fellowship().left(ASHFORD) + fellowship().left(GOLDFEN));
        assertEquals(3, fellowship().left(P));
    }

    @Test
    void theLevelsAskForMoreAndMorePoints() {
        assertEquals(List.of(0, 300, 900, 1800, 3000, 4500, 6300, 8400, 10_800, 13_500), IntStream.rangeClosed(1, 10).mapToObj(Clan::points).toList());
        Clan clan = join(ASHFORD);
        clan.points = 299;
        assertEquals(1, clan.level());
        clan.points = 100_000;
        assertEquals(10, clan.level());
        assertEquals(9, clan.waiting());
        assertTrue(Clans.isRoyal(5) && Clans.isRoyal(10) && !Clans.isRoyal(4));
    }

    // --- Saves and the others

    @Test
    void aSaveFromBeforeTheClansOpensWithTheSameRelations(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v9.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Storage storage = new Storage(folder);
        Realm old = storage.loadRealm().orElseThrow();
        old.rivals.clear();
        Lord lord = old.lords.getFirst();
        old.centre(P).level = 4;
        lord.age = Age.FEUDAL;
        Bond truce = old.bond(ASHFORD, GOLDFEN);
        truce.pact = Pact.TRUCE;
        truce.until = old.ticks() + 5 * MINUTE;
        for (int other : List.of(ASHFORD, GOLDFEN)) old.bond(other, THORNWICK).pact = Pact.WAR;
        lord.fellowship = null;
        double[] stock = lord.stock.clone();
        int buildings = old.sites.size();
        storage.saveRealm(old);
        take(storage.loadRealm().orElseThrow());
        assertNull(fellowship().clan);
        assertTrue(Arrays.equals(stock, me.stock));
        assertEquals(lord.heroes.size(), me.heroes.size());
        assertEquals(buildings, realm.sites.size());
        assertEquals("A clan needs a town center of level 5.", tab().get("hold"));
        assertEquals(5 * MINUTE, realm.bond(ASHFORD, GOLDFEN).until - realm.ticks());
        assertFalse(realm.isEnemy(ASHFORD, GOLDFEN));
        assertTrue(realm.isEnemy(ASHFORD, THORNWICK) && realm.isEnemy(GOLDFEN, THORNWICK));
        run(SECOND);
        assertTrue(fellowship().others.isEmpty());
    }

    @Test
    void aSaveKeepsTheClanAndTheFight(@TempDir Path folder) throws IOException {
        join(ASHFORD, GOLDFEN);
        hero(Champion.values()[0]);
        does(new ClanOrder.Assail(0, List.of(Champion.values()[0])));
        run(100);
        Storage storage = new Storage(folder);
        storage.saveRealm(realm);
        double damage = continued();
        take(storage.loadRealm().orElseThrow());
        assertFalse(realm.isEnemy(P, ASHFORD));
        assertEquals(damage, continued());
    }

    private double continued() {
        run(400);
        assertTrue(fellowship().ordeal.isOver);
        return fellowship().ordeal.damage;
    }

    @Test
    void theRivalsStayAsTheyWereWhenThePlayerHasNoClan() {
        Realm with = new Realm(11, Realm.SIZE, 3, Level.NORMAL);
        Realm without = new Realm(11, Realm.SIZE, 3, Level.NORMAL);
        with.dawn(DAY);
        without.dawn(DAY);
        with.centre(P).level = without.centre(P).level = 5;
        without.lords.getFirst().fellowship.day = 1;
        without.lords.getFirst().fellowship.freeDay = 9;
        for (int i = 0; i < 3000; i++) {
            with.advance();
            without.advance();
        }
        assertFalse(with.lords.getFirst().fellowship.others.isEmpty());
        assertTrue(without.lords.getFirst().fellowship.others.isEmpty());
        assertEquals(state(without), state(with));
        assertEquals(without.random.nextLong(), with.random.nextLong());
        assertEquals(without.wildLuck.nextLong(), with.wildLuck.nextLong());
    }

    private static List<String> state(Realm realm) {
        return realm.units.values().stream().map(u -> u.id + " " + u.kind + " " + u.x + " " + u.y + " " + u.hp).toList();
    }

    @Test
    void theSameSeedGivesTheSameClanAndTheSameBoss() {
        List<String> two = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            use(new Realm(17, Realm.SIZE, 3, Level.NORMAL));
            run(SECOND);
            Clan clan = fellowship().others.getFirst();
            does(new ClanOrder.Join(clan.number));
            run(3 * MINUTE);
            realm.dawn(DAY + 3);
            two.add(clan.name + clan.towns + fellowship().chase.done + fellowship().chase.health);
        }
        assertEquals(two.getFirst(), two.getLast());
    }

    @Test
    void aTownThatMovesToTheWorldTakesItsPrizesAndLeavesTheClan() {
        Clan clan = join(ASHFORD, GOLDFEN);
        clan.points = 900;
        int gems = me.gems;
        int prizes = me.prize;
        take(realm.widen(9, Realm.WORLD, 5, Level.NORMAL));
        assertNull(fellowship().clan);
        assertEquals(prizes + 2, me.prize);
        assertTrue(me.gems >= gems + 20);
        assertEquals(DAY, fellowship().day);
        assertTrue(realm.isEnemy(P, ASHFORD));
    }
}
