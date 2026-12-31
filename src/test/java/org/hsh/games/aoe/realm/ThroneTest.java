package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who takes the black tower, who loses it, and what it gives. */
class ThroneTest {
    private static final int P = Realm.PLAYER;
    private static final int SECOND = Realm.TICKS_PER_SECOND;
    private final Realm realm = new Realm(3, Realm.WORLD, 5, Level.NORMAL);
    private final Throne throne = realm.throne;
    private final Lord me = realm.lords.getFirst();

    /** Only the tower moves in these tests. */
    @BeforeEach
    void onlyTheTower() {
        realm.rivals.clear();
        me.age = Age.CASTLES;
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private void clear() {
        for (Unit unit : List.copyOf(realm.census.units(Realm.WILD))) if (unit.kind.isDemon()) realm.units.remove(unit.id);
    }

    private List<Unit> army(int owner, int count) {
        List<Unit> army = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int tile = realm.freeTile((int) throne.x - 2 + i, (int) throne.doorY() + 1);
            army.add(realm.add(owner, Kind.SWORDSMAN, tile % realm.size + .5, tile / realm.size + .5));
        }
        return army;
    }

    private void go(List<Unit> army) {
        army.stream().filter(u -> realm.units.containsKey(u.id)).forEach(u -> realm.units.remove(u.id));
    }

    private List<Unit> crown(int owner) {
        clear();
        List<Unit> army = army(owner, 4);
        run((Thrones.SECONDS + 2) * SECOND);
        assertEquals(owner, throne.holder);
        return army;
    }

    @Test
    void theDemonsStayInTheirVillage() {
        List<Unit> demons = realm.census.units(Realm.WILD).stream().filter(u -> u.kind.isDemon()).toList();
        assertEquals(18, demons.size());
        run(120 * SECOND);
        for (Unit unit : demons) assertTrue(throne.gap(unit.x, unit.y) < Hollow.RADIUS + 4, unit.kind + " is " + throne.gap(unit.x, unit.y) + " away");
    }

    @Test
    void noDealAppearsInTheVillage() {
        // The market is so near that many places for a deal are in the village.
        int tile = realm.freeTile((int) throne.x, (int) throne.y + Hollow.RADIUS + 14);
        realm.raise(P, Structure.MARKET, tile % realm.size, tile / realm.size);
        int count = 0;
        for (int i = 0; i < 60; i++) {
            realm.bargains.deals.clear();
            run(60 * SECOND / 2);
            for (Deal deal : realm.bargains.deals) assertFalse(realm.thrones.isTaken(deal.x, deal.y));
            count += realm.bargains.deals.size();
        }
        assertTrue(count > 0, "no deal at all");
    }

    @Test
    void aFewSoldiersOfASmallTownDoNotWin() {
        List<Unit> army = army(P, 8);
        run(90 * SECOND);
        assertEquals(Realm.WILD, throne.holder);
        assertTrue(army.stream().noneMatch(u -> realm.units.containsKey(u.id)));
    }

    @Test
    void whoStandsThereAloneTakesTheThrone() {
        clear();
        army(P, 3);
        run((Thrones.SECONDS - 4) * SECOND);
        assertEquals(P, throne.taker);
        assertEquals(Realm.WILD, throne.holder, "not at once");
        run(6 * SECOND);
        assertEquals(P, throne.holder);
        assertEquals(1, throne.reigns);
        assertTrue(me.notices.stream().anyMatch(n -> n.text().contains("throne")));
    }

    @Test
    void whileADemonIsThereNobodyTakesIt() {
        clear();
        Unit imp = realm.add(Realm.WILD, Kind.IMP, throne.x, throne.doorY() + 2);
        imp.most = imp.hp = 1_000_000;
        List<Unit> army = army(P, 3);
        army.forEach(u -> u.most = u.hp = 1_000_000);
        run((Thrones.SECONDS + 5) * SECOND);
        assertEquals(Realm.WILD, throne.holder);
    }

    @Test
    void villagersAndShelteredTownsDoNotTakeIt() {
        me.age = Age.values()[0];
        clear();
        realm.add(P, Kind.VILLAGER, throne.x, throne.doorY() + 1);
        run((Thrones.SECONDS + 5) * SECOND);
        assertEquals(Realm.WILD, throne.holder);
        realm.shelter();
        assertFalse(realm.thrones.canTake(P));
        clear();
        army(P, 3);
        run((Thrones.SECONDS + 5) * SECOND);
        assertEquals(Realm.WILD, throne.holder, "a town that nobody can attack does not get the throne");
        realm.centre(P).level = Upgrades.SAFE;
        assertTrue(realm.thrones.canTake(P));
    }

    @Test
    void theHolderLosesItWhenNobodyDefends() {
        List<Unit> mine = crown(P);
        List<Unit> theirs = army(1, 5);
        theirs.forEach(u -> u.most = u.hp = 1);
        mine.forEach(u -> u.most = u.hp = 1_000_000);
        run(10 * SECOND);
        assertEquals(P, throne.holder, "its guards defend it");
        go(mine);
        army(1, 5);
        run((Thrones.SECONDS + 3) * SECOND);
        assertEquals(1, throne.holder);
        assertEquals(0, realm.thrones.bonus(me));
        assertFalse(realm.execute(P, new Order.ChooseBoon(Boon.FIRE)).ok());
        assertTrue(throne.longest[P] > 0);
    }

    @Test
    void anAllyGuardsTheThroneAndAFriendDoesNotTakeIt() {
        List<Unit> mine = crown(P);
        go(mine);
        Bond bond = realm.bond(P, 1);
        assertTrue(realm.execute(P, new Order.Propose(1, Wish.TRUCE, Price.FREE)).ok());
        assertTrue(realm.execute(1, new Order.Answer(P, true)).ok());
        List<Unit> friends = army(1, 4);
        run((Thrones.SECONDS + 3) * SECOND);
        assertEquals(P, throne.holder, "a truce is no way to the throne");
        bond.pact = Pact.ALLIANCE;
        friends.forEach(u -> u.most = u.hp = 1_000_000);
        army(2, 1).forEach(u -> u.most = u.hp = 1_000_000);
        run((Thrones.SECONDS + 3) * SECOND);
        assertEquals(P, throne.holder);
        assertTrue(throne.isContested);
    }

    @Test
    void onlyTheHolderGetsTheBonusAndItGrowsToALimit() {
        assertEquals(0, realm.thrones.bonus(me));
        crown(P);
        double first = realm.thrones.bonus(me);
        assertTrue(first > 0);
        assertEquals(0, realm.thrones.bonus(realm.lords.get(1)));
        throne.since = realm.ticks() - Thrones.STEP_TICKS;
        assertTrue(realm.thrones.bonus(me) > first);
        throne.since = realm.ticks() - 100 * Thrones.STEP_TICKS;
        assertEquals(Thrones.STEPS, realm.thrones.step());
        assertTrue(realm.thrones.bonus(me) <= .2);
        double gold = me.stock[Stuff.GOLD.ordinal()];
        run(10 * SECOND);
        assertTrue(me.stock[Stuff.GOLD.ordinal()] >= gold + 9 * realm.thrones.gold());
    }

    @Test
    void theThroneGivesGemsAndChests() {
        crown(P);
        int gems = me.gems;
        int chests = me.prizes.size();
        for (int i = 0; i < 3; i++) {
            throne.prizeAt = realm.ticks();
            run(SECOND);
        }
        assertTrue(me.gems >= gems + 3 * Thrones.GEMS);
        assertTrue(me.prizes.size() > chests);
        assertEquals(3, throne.prizes);
    }

    @ParameterizedTest
    @EnumSource(Boon.class)
    void theHolderChoosesOnePowerAndUsesIt(Boon boon) {
        assertFalse(realm.execute(P, new Order.ChooseBoon(boon)).ok(), "the demons do not share");
        List<Unit> mine = crown(P);
        assertFalse(realm.execute(P, new Order.UseBoon()).ok(), "choose first");
        assertFalse(realm.execute(1, new Order.ChooseBoon(boon)).ok());
        assertTrue(realm.execute(P, new Order.ChooseBoon(boon)).ok());
        assertFalse(realm.execute(P, new Order.ChooseBoon(boon)).ok(), "only one");
        int hp = 5000;
        Unit enemy = army(1, 1).getFirst();
        enemy.most = enemy.hp = hp;
        Hero hero = new Hero(Champion.values()[0]);
        me.heroes.add(hero);
        Unit unit = realm.add(P, Kind.HERO, throne.x, throne.doorY() + 2);
        unit.hero = hero;
        hero.unit = unit.id;
        unit.hp = 5;
        mine.forEach(u -> u.most = u.hp = 10_000);
        realm.advance();
        int demons = demons(P);
        Reply reply = realm.execute(P, new Order.UseBoon());
        assertTrue(reply.ok(), reply.text());
        assertFalse(realm.execute(P, new Order.UseBoon()).ok(), "the tower rests");
        switch (boon) {
            case FIRE -> assertTrue(enemy.hp < hp - 50);
            case PACT -> {
                assertEquals(demons + 8, demons(P));
                run(boon.ticks + SECOND);
                assertEquals(0, demons(P), "they go again");
            }
            case BLESSING -> {
                assertEquals(unit.maxHp(), unit.hp);
                assertEquals(Boons.BLESSING, realm.thrones.boons.blessing(me));
                assertEquals(0, realm.thrones.boons.blessing(realm.lords.get(1)));
            }
        }
    }

    private int demons(int owner) {
        return (int) realm.census.units(owner).stream().filter(u -> u.kind.isDemon()).count();
    }

    @Test
    void theHolderCannotHideBehindTheLight() {
        me.gems = 500;
        assertTrue(realm.execute(P, new Order.RaiseWard()).ok());
        assertTrue(realm.ward != null);
        crown(P);
        assertNull(realm.ward, "the light goes out");
        assertFalse(realm.execute(P, new Order.RaiseWard()).ok());
    }

    @Test
    void theDemonsComeBackSlowlyWhileNobodyHoldsIt() {
        clear();
        run(61 * SECOND);
        int now = demons(Realm.WILD);
        assertTrue(now >= 1 && now <= 3, now + " demons");
        assertNull(realm.thrones.boss());
        throne.bossAt = realm.ticks();
        run(31 * SECOND);
        assertTrue(realm.thrones.boss() != null);
    }

    @Test
    void theThroneIsEmptyWhenItsTownFalls() {
        List<Unit> theirs = crown(1);
        go(theirs);
        realm.lords.get(1).isFallen = true;
        run(2 * SECOND);
        assertEquals(Realm.WILD, throne.holder);
    }

    @Test
    void thePageKnowsTheHolderButNotWhoStandsThere() {
        Map<String, Object> view = ThroneView.state(realm);
        assertEquals(Realm.WILD, view.get("holder"));
        List<Unit> army = crown(1);
        view = ThroneView.state(realm);
        assertEquals(1, view.get("holder"));
        assertTrue((int) view.get("held") >= 0);
        go(army);
        army(2, 4);
        run(5 * SECOND);
        assertEquals(2, throne.taker);
        assertEquals(Realm.WILD, ThroneView.state(realm).get("taker"), "the player does not see them");
        assertTrue(RealmView.state(realm, P, 0).containsKey("throne"));
    }
}
