package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the story brings to the map: its places, and what the player does there. */
class TrialsTest {
    private static final int P = Realm.PLAYER;
    private static final int SECOND = Realm.TICKS_PER_SECOND;
    private static final int MINUTE = 60 * SECOND;

    private Realm realm = new Realm(7, Realm.SIZE, 0, Level.NORMAL);
    private Lord lord = realm.lords.getFirst();
    private Plot plot = lord.plot;

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) {
            realm.units.values().removeIf(u -> u.owner == Realm.WILD && !u.kind.isStory());
            realm.advance();
        }
    }

    /** The third mission of a chapter is open. */
    private void open(Chapter chapter) {
        plot.chapter = chapter.ordinal();
        plot.act = 2;
        plot.hasBegun = true;
        run(SECOND);
        assertTrue(plot.isSet, "no place");
    }

    /** Soldiers that nobody can defeat. */
    private List<Unit> guard(double x, double y, int count) {
        List<Unit> group = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Unit unit = realm.add(P, Kind.SWORDSMAN, x, y);
            unit.most = unit.hp = 1_000_000;
            group.add(unit);
        }
        return group;
    }

    private void go(List<Unit> group, double x, double y) {
        for (Unit unit : group) {
            unit.rest();
            unit.x = x;
            unit.y = y;
        }
        realm.census.jump();
    }

    private void leave(List<Unit> group) {
        group.forEach(u -> realm.units.remove(u.id));
    }

    private double fromHome(double x, double y) {
        Site home = realm.centre(P);
        return Math.hypot(home.centreX() - x, home.centreY() - y);
    }

    @Test
    void whatOnlyTheStoryBringsToTheMapWaitsForThePlayer() {
        realm = new Realm(7, Realm.SIZE, 2, Level.NORMAL);
        lord = realm.lords.getFirst();
        plot = lord.plot;
        plot.act = 2;
        for (int i = 0; i < SECOND; i++) realm.advance();
        Spot cart = plot.target();
        List<Unit> thieves = realm.plots.foes.all();
        assertEquals(3, thieves.size());
        double gap = fromHome(cart.x, cart.y);
        assertTrue(gap >= Grounds.LEAST && gap <= Grounds.MOST + .5, "tiles: " + gap);
        assertTrue(realm.hasWay(realm.centre(P), (int) cart.y * realm.size + (int) cart.x));
        double x = cart.x;
        double y = cart.y;
        realm.rivals.clear();
        List<Integer> health = realm.census.sites(P).stream().map(Site::hp).toList();
        for (int i = 0; i < 120 * MINUTE; i++) {
            if (i % MINUTE == 0) realm.lords.getFirst().stock[Stuff.FOOD.ordinal()] = 200;
            realm.advance();
        }
        int dx = realm.shiftX;
        int dy = realm.shiftY;
        assertEquals(x + dx, plot.target().x);
        assertEquals(y + dy, plot.target().y);
        assertEquals(thieves, realm.plots.foes.all());
        for (Unit thief : thieves) assertTrue(cart.gap(thief.x, thief.y) < 5);
        assertEquals(2, plot.act);
        assertEquals(0, plot.done);
        assertEquals(health, realm.census.sites(P).stream().map(Site::hp).toList());
    }

    @Test
    void snipIsFreeWhenTheThievesFellAndSomebodyIsAtTheCart() {
        open(Chapter.COLD_HEARTHS);
        Spot cart = plot.target();
        List<Unit> group = guard(cart.x, cart.y, 1);
        run(SECOND);
        assertEquals(2, plot.act, "the thieves are still there");
        run(MINUTE);
        assertEquals(3, plot.act);
        assertTrue(plot.talks.stream().anyMatch(t -> t.moment() == Moment.DONE));
        leave(group);
    }

    @Test
    void aGroupThatLosesFindsAllThievesAgain() {
        open(Chapter.COLD_HEARTHS);
        Spot cart = plot.target();
        Unit first = realm.plots.foes.all().getFirst();
        realm.battle().hit(first, 1000, null, P, 0);
        run(30 * SECOND);
        assertEquals(2, realm.plots.foes.all().size());
        run(20 * SECOND);
        assertEquals(3, realm.plots.foes.all().size());
        assertTrue(realm.plots.foes.all().stream().allMatch(u -> u.hp == u.maxHp() && cart.gap(u.x, u.y) < 5));
        assertEquals(2, plot.act);
    }

    @Test
    void aBeaconNeedsSomebodyForTenSeconds() {
        open(Chapter.SMOKE);
        assertEquals(3, plot.spots.size());
        for (Spot one : plot.spots) for (Spot two : plot.spots) if (one != two) assertTrue(one.gap(two.x, two.y) >= 4);
        List<Unit> group = guard(plot.target().x, plot.target().y, 1);
        run((Trials.BEACON_SECONDS - 3) * SECOND);
        assertEquals(0, plot.done);
        run(4 * SECOND);
        assertEquals(1, plot.done);
        for (int i = 1; i < 3; i++) {
            go(group, plot.target().x, plot.target().y);
            run(11 * SECOND);
        }
        assertEquals(3, plot.act);
    }

    @Test
    void theTollHouseNeedsThreeMinutesAndThreeWaves() {
        open(Chapter.KNIGHT);
        Spot house = plot.target();
        run(10 * SECOND);
        assertEquals(0, plot.clock, "nothing starts without the player");
        guard(house.x + 1, house.y + 2, 5);
        int most = 0;
        int before = lord.deeds[Duty.FIGHT.ordinal()];
        for (int i = 0; i < 170; i++) {
            run(SECOND);
            most = Math.max(most, realm.plots.foes.all().size());
        }
        assertEquals(3, plot.wave);
        assertEquals(2, plot.act, "the time is not over");
        assertTrue(most >= 5 && most <= 10);
        run(30 * SECOND);
        assertEquals(3, plot.act);
        assertEquals(15, lord.deeds[Duty.FIGHT.ordinal()] - before);
    }

    @Test
    void aPlaceThatNobodyHoldsStartsAgain() {
        open(Chapter.KNIGHT);
        Spot house = plot.target();
        List<Unit> group = guard(house.x + 1, house.y + 2, 2);
        run(20 * SECOND);
        assertTrue(plot.done > 10);
        leave(group);
        run(12 * SECOND);
        assertEquals(0, plot.done);
        assertTrue(realm.plots.foes.all().isEmpty());
        guard(house.x + 1, house.y + 2, 2);
        run(8 * SECOND);
        assertEquals(1, plot.wave);
    }

    @Test
    void oneDropOfWaxShowsTheNextOne() {
        open(Chapter.CANDLE_LORD);
        Spot first = plot.target();
        List<Unit> group = guard(first.x, first.y, 1);
        run(SECOND);
        assertEquals(1, plot.done);
        assertNotEquals(first, plot.target());
        assertTrue(first.gap(plot.target().x, plot.target().y) <= 30);
        for (int i = 1; i < 4; i++) {
            go(group, plot.target().x, plot.target().y);
            run(SECOND);
        }
        assertEquals(3, plot.act);
    }

    @Test
    void theCatRunsAwayTwoTimes() {
        open(Chapter.WARMEST_PLACE);
        Spot cat = plot.target();
        List<Unit> group = guard(cat.x + 3.5, cat.y, 1);
        double x = cat.x;
        run(SECOND);
        assertNotEquals(x, cat.x);
        assertEquals(1, plot.done);
        go(group, cat.x + 3, cat.y);
        run(SECOND);
        assertEquals(2, plot.done);
        go(group, cat.x + 3.5, cat.y);
        realm.execute(P, new Order.Stop(List.of(group.getFirst().id)));
        run(2 * SECOND);
        assertEquals(2, plot.act, "at the last place somebody must go to her");
        go(group, cat.x + 1, cat.y);
        run(SECOND);
        assertEquals(3, plot.act);
    }

    @Test
    void theHousesOfWaxFallAndTheirGuardsComeBack() {
        open(Chapter.WAX_TOWN);
        assertEquals(5, realm.plots.foes.count(Kind.WAX_HOUSE));
        assertEquals(8, realm.plots.foes.count(Kind.WAX_THIEF));
        for (Unit unit : realm.plots.foes.all().stream().filter(u -> u.kind == Kind.WAX_HOUSE).limit(2).toList()) realm.battle().hit(unit, 100_000, null, P, 0);
        run(SECOND);
        assertEquals(2, plot.done);
        Unit ram = realm.add(P, Kind.RAM, 1, 1);
        Unit house = realm.plots.foes.all().stream().filter(u -> u.kind == Kind.WAX_HOUSE).findFirst().orElseThrow();
        assertTrue(realm.might.damage(ram, house) > 40, "a ram is good against them");
        guard(plot.target().x, plot.target().y, 6);
        run(20 * SECOND);
        for (Unit unit : realm.plots.foes.all().stream().filter(u -> u.kind == Kind.WAX_HOUSE).toList()) realm.battle().hit(unit, 100_000, null, P, 0);
        run(SECOND);
        assertEquals(3, plot.act);
        bossIsNext();
    }

    /** The sign at the top must lead to the boss, and not to the place of the mission before. */
    private void bossIsNext() {
        plot.act = 4;
        run(2 * SECOND);
        assertEquals(Prop.LAIR, plot.target().prop);
        assertEquals(1, realm.plots.foes.count(plot.now().boss.kind));
    }

    @Test
    void oonaWalksOnlyWithSoldiersAndSitsWhenSheIsHurt() {
        open(Chapter.LONG_DARK);
        Walk walk = plot.walk;
        assertNotNull(walk);
        double x = walk.x;
        double y = walk.y;
        run(20 * SECOND);
        assertEquals(x + y, walk.x + walk.y, "she waits for somebody");
        List<Unit> group = guard(walk.x + 1, walk.y, 4);
        run(4 * SECOND);
        assertTrue(Math.hypot(walk.x - x, walk.y - y) > 1);
        for (int i = 0; i < 60 && walk.attacks == 0; i++) {
            go(group, walk.x, walk.y);
            run(SECOND);
        }
        assertEquals(1, walk.attacks);
        go(group, 5, 5);
        run(30 * SECOND);
        assertTrue(walk.isHurt);
        double part = walk.part();
        run(20 * SECOND);
        assertEquals(part, walk.part());
        assertEquals(2, plot.act, "she waits, and the mission is not lost");
        for (int i = 0; i < 240 && plot.act == 2; i++) {
            if (group.stream().noneMatch(u -> u.task == Task.FIGHT)) go(group, walk.x + .5, walk.y);
            run(SECOND);
        }
        assertEquals(3, plot.act);
        assertEquals(3, walk.attacks);
        assertTrue(plot.spots.stream().anyMatch(s -> s.prop == Prop.HEARTH), "the hearth stays for the last chapter");
        bossIsNext();
    }

    @Test
    void aThiefWhoWaitsSomewhereAttacksAgain() {
        open(Chapter.KNIGHT);
        Spot house = plot.target();
        guard(house.x + 1, house.y + 2, 5);
        run(7 * SECOND);
        Unit thief = realm.plots.foes.all().getFirst();
        thief.rest();
        run(5 * SECOND);
        assertTrue(thief.hp <= 0 || thief.task == Task.FIGHT || thief.way != null || house.gap(thief.x, thief.y) < Trials.HELD);
        run(60 * SECOND);
        assertFalse(realm.units.containsKey(thief.id), "without this the mission could not end");
    }

    @Test
    void theHearthOfTheLastChapterIsTheOneThatOonaShowed() {
        open(Chapter.LONG_DARK);
        Spot hearth = plot.spots.stream().filter(s -> s.prop == Prop.HEARTH).findFirst().orElseThrow();
        plot.act = 3;
        plot.isSet = false;
        plot.walk = null;
        plot.spots.removeIf(p -> p.prop == Prop.MEETING);
        open(Chapter.FIRST_HEARTH);
        assertEquals(hearth, plot.target());
    }

    @Test
    void theEnemiesOfTheStoryLeaveEverybodyElseAlone() {
        realm = new Realm(7, Realm.SIZE, 1, Level.NORMAL);
        lord = realm.lords.getFirst();
        plot = lord.plot;
        plot.act = 2;
        for (int i = 0; i < SECOND; i++) realm.advance();
        realm.rivals.clear();
        Spot cart = plot.target();
        Unit knight = realm.add(1, Kind.KNIGHT, cart.x + 1, cart.y);
        for (int i = 0; i < MINUTE; i++) realm.advance();
        assertEquals(knight.maxHp(), knight.hp);
        assertTrue(realm.plots.foes.all().stream().allMatch(u -> u.hp == u.maxHp()));
        realm.execute(1, new Order.Attack(List.of(knight.id), realm.plots.foes.all().getFirst().id));
        for (int i = 0; i < MINUTE; i++) realm.advance();
        assertTrue(realm.plots.foes.all().stream().allMatch(u -> u.hp == u.maxHp()), "an order does not help either");
    }

    @Test
    void aPlaceThatIsLostComesAgainSomewhereElse() {
        open(Chapter.COLD_HEARTHS);
        Spot cart = plot.target();
        for (int y = 0; y < realm.size; y++) for (int x = 0; x < realm.size; x++) lord.known.add(x, y);
        assertFalse(realm.obstacle(lord, Structure.HOUSE, (int) cart.x, (int) cart.y) == null, "the player cannot build there");
        realm.raise(P, Structure.HOUSE, (int) cart.x, (int) cart.y);
        run(35 * SECOND);
        assertTrue(plot.isSet);
        assertTrue(cart.gap(plot.target().x, plot.target().y) > 3);
        assertEquals(3, realm.plots.foes.all().size());
        assertEquals(0, plot.done);
    }

    @Test
    void thePlacesMoveWithNewLand() {
        open(Chapter.LONG_DARK);
        double x = plot.walk.x;
        double hearth = plot.spots.getLast().x;
        int tile = plot.walk.way[0];
        int before = realm.size;
        realm.stretch(80, 0, before + 80);
        assertEquals(x + 80, plot.walk.x);
        assertEquals(hearth + 80, plot.spots.getLast().x);
        assertEquals(tile / before * (before + 80) + tile % before + 80, plot.walk.way[0]);
    }

    /** Each kind of place, on many maps: never in the ground of the town, and always with a way. */
    @Test
    void eachMapHasAPlaceForEachMission() {
        for (int seed = 1; seed <= 12; seed++) {
            for (Chapter chapter : Chapter.values()) {
                realm = new Realm(seed, seed % 4 == 0 ? Realm.SMALL : Realm.SIZE, seed % 4 == 0 ? 0 : 3, Level.EASY);
                lord = realm.lords.getFirst();
                plot = lord.plot;
                open(chapter);
                for (Spot spot : plot.spots) {
                    assertTrue(fromHome(spot.x, spot.y) >= 14, chapter + " on map " + seed + ": " + fromHome(spot.x, spot.y));
                    assertTrue(realm.hasWay(realm.centre(P), (int) spot.y * realm.size + (int) spot.x));
                }
            }
        }
    }

    @Test
    void theCatMakesEnemiesNearHerSofter() {
        Hero hero = new Hero(Champion.GARRICK);
        lord.heroes.add(hero);
        realm.stable.join(lord, Beast.SOOT);
        Unit man = realm.add(P, Kind.HERO, 60, 60);
        man.hero = hero;
        hero.unit = man.id;
        Unit troll = realm.add(Realm.WILD, Kind.TROLL, 62, 60);
        Unit friend = realm.add(P, Kind.VILLAGER, 61, 60);
        int before = realm.might.damage(troll, friend);
        Pet soot = lord.pet(Beast.SOOT);
        Unit cat = realm.add(P, Kind.HEARTH_CAT, 61, 61);
        cat.pet = soot;
        soot.unit = cat.id;
        assertEquals((int) Math.round(before * .9), realm.might.damage(troll, friend));
        soot.level = 13;
        assertEquals((int) Math.round(before * .8), realm.might.damage(troll, friend));
        assertEquals(realm.might.damage(man, troll), realm.might.damage(man, troll));
        assertEquals(List.of("Enemies near her hit 10% softer", "Enemies near her hit 15% softer", "Enemies near her hit 20% softer"), Beast.SOOT.effects());
    }
}
