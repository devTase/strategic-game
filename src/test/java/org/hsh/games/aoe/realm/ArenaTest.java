package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The duels of heroes and squads, and the ranking of the towns. */
class ArenaTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 3, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private final Lord other = realm.lords.get(1);
    private Unit hero;

    @BeforeEach
    void bothTownsHaveAHero() {
        realm.rivals.clear();
        hall();
        hero = hero(P, Champion.values()[0], 5);
        hero(1, Champion.values()[1], 1);
    }

    private Site centre(int owner) {
        return realm.sites.values().stream().filter(s -> s.owner == owner && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
    }

    private void hall() {
        Site home = centre(P);
        Arrays.fill(lord.explored, true);
        for (int gap = 5; gap < 40; gap++) {
            if (realm.obstacle(lord, Structure.HERO_HALL, home.x + gap, home.y) != null) continue;
            realm.place(P, Structure.HERO_HALL, home.x + gap, home.y).finish();
            return;
        }
        throw new AssertionError("No place for the hall");
    }

    private Unit beside(int owner, Kind kind) {
        Site home = centre(owner);
        int tile = realm.freeTile(home.x + 1, home.y + home.structure.size + 1);
        return realm.add(owner, kind, tile % realm.size + .5, tile / realm.size + .5);
    }

    private Unit hero(int owner, Champion champion, int level) {
        Unit unit = beside(owner, Kind.HERO);
        unit.hero = new Hero(champion);
        unit.hero.level = level;
        unit.hero.unit = unit.id;
        unit.hp = unit.maxHp();
        realm.lords.get(owner).heroes.add(unit.hero);
        return unit;
    }

    private Reply order(Order order) {
        return realm.execute(P, order);
    }

    private Reply challenge() {
        return order(new Order.Challenge(1, 0, hero.hero.champion));
    }

    private void untilTheEnd() {
        for (int i = 0; i < 1200 && !lord.duel.isOver(); i++) realm.advance();
        assertTrue(lord.duel.isOver());
    }

    @Test
    void aDuelNeedsAHallAndAHeroOnBothSides() {
        assertFalse(order(new Order.Challenge(2, 0, hero.hero.champion)).ok(), "This town has no hero");
        assertFalse(order(new Order.Challenge(P, 0, hero.hero.champion)).ok());
        assertFalse(order(new Order.Challenge(9, 0, hero.hero.champion)).ok());
        assertFalse(order(new Order.Challenge(1, 0, Champion.values()[3])).ok(), "The player does not have this hero");
        assertFalse(order(new Order.Challenge(1, 0, null)).ok());
        assertNull(lord.duel);
        assertTrue(challenge().ok());
        assertFalse(challenge().ok(), "One duel at a time");
    }

    @Test
    void nobodyOnTheMapLosesHealth() {
        hero.hp = 20;
        int units = realm.units.size();
        assertTrue(challenge().ok());
        assertEquals(hero.maxHp(), lord.duel.one.people.getFirst().hp, "Everybody starts with full health");
        untilTheEnd();
        assertEquals(units, realm.units.size());
        assertTrue(realm.units.containsKey(hero.id));
        assertTrue(hero.hp >= 20);
    }

    @Test
    void theWinnerGetsPointsAndAPrize() {
        other.points = 50;
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        assertTrue(challenge().ok());
        untilTheEnd();
        assertEquals(P, lord.duel.winner);
        assertTrue(lord.points > 0);
        assertTrue(other.points < 50);
        assertEquals(1, lord.victories);
        assertEquals(1, lord.streak);
        assertTrue(lord.stock[Stuff.GOLD.ordinal()] >= gold + lord.duel.gold && lord.duel.gold > 0);
        assertTrue(order(new Order.LeaveArena()).ok());
        assertNull(lord.duel);
        assertFalse(challenge().ok(), "The other town rests first");
    }

    @Test
    void aNewRankBringsItsPrizeOnlyOneTime() {
        lord.points = Rank.BRONZE.points - 1;
        assertTrue(challenge().ok());
        untilTheEnd();
        assertTrue(lord.duel.isNewRank);
        assertTrue(lord.duel.gems >= Rank.BRONZE.gems);
        order(new Order.LeaveArena());
        lord.points = Rank.BRONZE.points - 1;
        lord.ringAt[1] = 0;
        assertTrue(challenge().ok());
        untilTheEnd();
        assertEquals(P, lord.duel.winner);
        assertFalse(lord.duel.isNewRank);
    }

    @Test
    void whoLeavesAFightLosesIt() {
        lord.points = 30;
        assertTrue(challenge().ok());
        assertTrue(order(new Order.LeaveArena()).ok());
        assertNull(lord.duel);
        assertTrue(lord.points < 30);
        assertTrue(other.points > 0);
        assertFalse(order(new Order.LeaveArena()).ok());
    }

    @Test
    void aGreatBlowNeedsFuryAndAShieldStopsMostOfIt() {
        assertFalse(order(new Order.GreatBlow()).ok(), "Nobody fights");
        assertTrue(challenge().ok());
        assertFalse(order(new Order.GreatBlow()).ok(), "The duel did not start");
        while (realm.ticks() < lord.duel.startsAt) realm.advance();
        assertFalse(order(new Order.GreatBlow()).ok(), "No fury yet");
        int open = blow(false);
        int blocked = blow(true);
        assertTrue(open > 3 * blocked, open + " and " + blocked);
        assertTrue(order(new Order.LiftShield()).ok());
        assertFalse(order(new Order.LiftShield()).ok(), "The shield needs a rest");
    }

    /** The damage of one great blow. */
    private int blow(boolean isBlocked) {
        lord.duel.hits.clear();
        lord.duel.two.people.getFirst().hp = 1000;
        lord.duel.one.people.getFirst().hp = 1000;
        lord.duel.one.fury = Arena.FULL;
        assertTrue(order(new Order.GreatBlow()).ok());
        if (isBlocked) lord.duel.two.guardUntil = realm.ticks() + Arena.LIFT + 1;
        for (int i = 0; i < Arena.LIFT; i++) realm.advance();
        Duel.Hit hit = lord.duel.hits.stream().filter(Duel.Hit::isGreat).findFirst().orElseThrow();
        assertEquals(isBlocked, hit.isBlocked());
        return hit.amount();
    }

    @Test
    void aSquadNeedsAHeroAndSoldiers() {
        assertFalse(order(new Order.Challenge(1, 1, null)).ok());
        hero.squad = 1;
        assertFalse(order(new Order.Challenge(1, 1, null)).ok(), "The hero is alone");
        for (int i = 0; i < 12; i++) beside(P, Kind.SPEARMAN).squad = 1;
        for (int i = 0; i < 3; i++) beside(1, Kind.ARCHER);
        assertTrue(order(new Order.Challenge(1, 1, null)).ok());
        assertTrue(lord.duel.isTeam);
        assertEquals(Arena.MOST, lord.duel.one.people.size());
        assertTrue(lord.duel.two.people.size() >= 4);
        untilTheEnd();
        assertEquals(12, realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.SPEARMAN).count());
    }

    @Test
    void aFallenTownCannotFight() {
        other.isFallen = true;
        assertFalse(challenge().ok());
    }

    @Test
    void theSameSeedGivesTheSameDuel() {
        ArenaTest twin = new ArenaTest();
        twin.bothTownsHaveAHero();
        for (ArenaTest one : List.of(this, twin)) {
            assertTrue(one.challenge().ok());
            one.untilTheEnd();
        }
        assertEquals(lord.duel.one.health(), twin.lord.duel.one.health());
        assertEquals(realm.ticks(), twin.realm.ticks());
    }

    @Test
    void anOldGameGetsTheArena(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v8.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Storage storage = new Storage(folder);
        Realm old = storage.loadRealm().orElseThrow();
        for (int i = 0; i < 3000; i++) old.advance();
        assertEquals(0, old.lords.getFirst().points);
        storage.saveRealm(old);
        Realm again = storage.loadRealm().orElseThrow();
        for (int i = 0; i < 600; i++) {
            old.advance();
            again.advance();
        }
        assertEquals(old.units.size(), again.units.size());
        assertEquals(old.lords.stream().map(l -> l.points).toList(), again.lords.stream().map(l -> l.points).toList());
    }
}
