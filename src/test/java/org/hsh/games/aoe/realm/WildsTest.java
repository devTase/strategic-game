package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.LongStream;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The enemies and the bosses that appear on the map, and the guards of the towers. */
class WildsTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(7);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply order(Order order) {
        return realm.execute(P, order);
    }

    /** Only what the test puts on the map is there. */
    private void clear() {
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
    }

    private Site tower() {
        clear();
        int tile = place(9);
        return realm.raise(P, Structure.WATCH_TOWER, tile % realm.size, tile / realm.size);
    }

    /** An open tile with open ground around it, this far from the town center. */
    private int place(double distance) {
        for (int i = 0; i < 360; i++) {
            int x = (int) (centre.centreX() + Math.cos(i) * distance);
            int y = (int) (centre.centreY() + Math.sin(i) * distance);
            boolean isFree = true;
            for (int ty = y - 2; ty <= y + 2; ty++) for (int tx = x - 2; tx <= x + 2; tx++) isFree &= realm.isOpen(tx, ty) && realm.siteAt(tx, ty) == null;
            if (isFree) return y * realm.size + x;
        }
        return fail("no place");
    }

    private Unit soldier(Kind kind, Site beside) {
        return realm.add(P, kind, beside.centreX() + 1.5, beside.centreY() + 1.5);
    }

    private Unit guard(Kind kind, Site tower) {
        Unit unit = soldier(kind, tower);
        assertTrue(order(new Order.Enter(List.of(unit.id), tower.id)).ok());
        run(30);
        assertTrue(tower.guards.contains(unit));
        return unit;
    }

    private Unit enemy(Kind kind, Site near, double distance) {
        Unit unit = realm.add(Realm.WILD, kind, near.centreX() + distance, near.centreY());
        unit.hp = kind.hp;
        return unit;
    }

    @Test
    void enemiesOfManyKindsAppearButNeverInTheHeartOfATown() {
        LongStream.of(3, 4).parallel().forEach(seed -> {
            Realm map = new Realm(seed, Realm.SIZE, 3, Level.NORMAL);
            Set<Integer> known = new HashSet<>(map.units.keySet());
            Set<Kind> kinds = EnumSet.noneOf(Kind.class);
            int most = 0;
            for (int i = 0; i < 18_000; i++) {
                if (i == 6000) for (Lord town : map.lords) town.age = Age.CASTLES;
                map.advance();
                int now = 0;
                for (Unit unit : map.units.values()) {
                    if (unit.isRoaming) now++;
                    if (unit.owner != Realm.WILD || !known.add(unit.id)) continue;
                    kinds.add(unit.kind);
                    for (Site site : map.sites.values()) {
                        if (site.structure == Structure.TOWN_CENTER && site.isReady) assertTrue(Math.hypot(unit.x - site.centreX(), unit.y - site.centreY()) > Wilds.HEART, unit.kind + " in a town");
                    }
                }
                most = Math.max(most, now);
            }
            assertTrue(kinds.size() >= 7, "only " + kinds);
            assertTrue(most > 20 && most < map.size * map.size / 1000 + 12, "enemies: " + most);
            assertTrue(kinds.stream().anyMatch(k -> Boss.of(k) != null), "no boss");
        });
    }

    @Test
    void thePageShowsWhereABossLivesButNotHowItIs() {
        int before = lord.notices.size();
        for (int i = 0; i < 9000 && realm.units.values().stream().noneMatch(u -> Boss.of(u.kind) != null); i++) realm.advance();
        Unit boss = realm.units.values().stream().filter(u -> Boss.of(u.kind) != null).findFirst().orElseThrow();
        assertTrue(lord.notices.stream().anyMatch(n -> n.text().contains(boss.kind.label)), "notices before: " + before);
        assertFalse(realm.isVisible(P, boss.x, boss.y));
        var view = RealmView.state(realm, P, 0);
        assertEquals(1, ((List<?>) view.get("bosses")).size());
        assertTrue(((List<?>) view.get("units")).stream().noneMatch(u -> ((List<?>) u).getFirst().equals(boss.id)));
    }

    @Test
    void uglyMonstersComeInEachAge() {
        List<Kind> ugly = List.of(Kind.TOAD, Kind.OGRE, Kind.CYCLOPS);
        for (Age age : Age.values()) assertTrue(Pack.in(age).stream().anyMatch(p -> ugly.contains(p.kind)), age.label);
        assertEquals(List.of(Boss.GREAT_BEAR, Boss.GULPMAW), Boss.in(Age.DARK));
        assertEquals(List.of(Boss.STONE_GIANT, Boss.OGRE_KING, Boss.GAZER), Boss.in(Age.GOLDEN));
        assertEquals(Boss.SLUDGE, Boss.titan(Age.POWDER));
    }

    @Test
    void theDragonIsRareAndGoesAwayAgain() {
        for (Age age : Age.values()) assertFalse(Boss.in(age).contains(Boss.DRAGON), age.label);
        clear();
        int tile = place(30);
        assertTrue(realm.wilds.visit(Boss.DRAGON, List.of(centre), tile));
        assertFalse(realm.wilds.visit(Boss.DRAGON, List.of(centre), tile), "there is only one");
        Unit dragon = realm.units.values().stream().filter(u -> u.kind == Kind.DRAGON).findFirst().orElseThrow();
        assertTrue(lord.notices.stream().anyMatch(n -> n.text().contains("Few people ever see it")));
        dragon.leavesAt = realm.ticks() + 20;
        run(40);
        assertFalse(realm.units.containsKey(dragon.id));
    }

    @Test
    void mostGamesEndBeforeTheDragonComes() {
        lord.age = Age.GOLDEN;
        int wakes = 400;
        int dragons = 0;
        for (int i = 0; i < wakes; i++) {
            clear();
            realm.wilds.wake();
            if (realm.units.values().stream().anyMatch(u -> u.kind == Kind.DRAGON)) dragons++;
        }
        assertTrue(dragons > 0 && dragons < wakes / 12, "it came " + dragons + " times");
    }

    @Test
    void whoDefeatsABossGetsItsLoot() {
        clear();
        int tile = place(12);
        Unit boss = realm.add(Realm.WILD, Kind.GREAT_BEAR, tile % realm.size + .5, tile / realm.size + .5);
        boss.hp = 5;
        realm.add(P, Kind.SWORDSMAN, boss.x + 1, boss.y);
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        int gems = lord.gems;
        run(60);
        assertFalse(realm.units.containsKey(boss.id));
        assertTrue(lord.stock[Stuff.GOLD.ordinal()] >= gold + Boss.GREAT_BEAR.loot.gold());
        assertTrue(lord.gems >= gems + Boss.GREAT_BEAR.gems);
        assertTrue(lord.prizes.stream().anyMatch(p -> p.title() != null && p.title().contains(Kind.GREAT_BEAR.label)));
    }

    /** The page tells the player this number of soldiers, so it must be enough, and a small group must not be. */
    @Test
    void theArmyThatThePageNamesDefeatsEachBoss() {
        for (Boss boss : Boss.values()) {
            assertTrue(survivors(boss, boss.army) > 0, boss + " against its army");
            assertEquals(0, survivors(boss, boss.army / 2), boss + " against half of it");
        }
    }

    /** Half of the soldiers fight with a sword and half with a bow, and they have no hero and no crafts. */
    private int survivors(Boss boss, int soldiers) {
        Realm map = new Realm(1, Realm.SIZE, 0, Level.EASY);
        map.units.values().removeIf(u -> u.owner == Realm.WILD);
        map.lords.getFirst().age = boss.age;
        Site town = map.sites.values().iterator().next();
        int tile = -1;
        for (int i = 0; tile < 0; i++) {
            int x = 20 + i * 37 % 200;
            int y = 20 + i * 53 % 200;
            boolean isFree = Math.hypot(x - town.x, y - town.y) > 30;
            for (int ty = y - 6; ty <= y + 6; ty++) for (int tx = x - 6; tx <= x + 6; tx++) isFree &= map.isOpen(tx, ty);
            if (isFree) tile = y * map.size + x;
        }
        Unit enemy = map.add(Realm.WILD, boss.kind, tile % map.size + .5, tile / map.size + .5);
        for (int i = 0; i < boss.guards; i++) map.add(Realm.WILD, boss.guard, enemy.x + 1 + i % 3, enemy.y - 1 + i / 3);
        List<Kind> kinds = Arrays.stream(Kind.values()).filter(k -> k.canGuard() && !k.isSpecial() && k.age.compareTo(boss.age) <= 0).toList();
        Kind sword = kinds.stream().filter(k -> k.reach < 1).reduce((a, b) -> b).orElseThrow();
        Kind bow = kinds.stream().filter(k -> k.reach >= 1).reduce((a, b) -> b).orElse(sword);
        List<Integer> army = new ArrayList<>();
        for (int i = 0; i < soldiers; i++) army.add(map.add(P, i % 2 == 0 ? sword : bow, enemy.x - 5 + i % 5, enemy.y + 4 + i / 5 * .5).id);
        for (int i = 0; i < 1500 && map.units.containsKey(enemy.id) && army.stream().anyMatch(map.units::containsKey); i++) {
            if (i % 50 == 5) map.execute(P, new Order.Attack(army.stream().filter(map.units::containsKey).toList(), enemy.id));
            map.advance();
        }
        return map.units.containsKey(enemy.id) ? 0 : (int) army.stream().filter(map.units::containsKey).count();
    }

    @Test
    void noTownCanTrainAnEnemy() {
        lord.age = Age.GOLDEN;
        for (Kind kind : Kind.values()) if (kind.home == null) assertFalse(order(new Order.Train(centre.id, kind)).ok(), kind.name());
    }

    @Test
    void theHitOfADragonHurtsEverybodyNearIt() {
        clear();
        int tile = place(16);
        Unit dragon = realm.add(Realm.WILD, Kind.DRAGON, tile % realm.size + .5, tile / realm.size + .5);
        List<Unit> group = new ArrayList<>();
        for (int i = 0; i < 3; i++) group.add(realm.add(P, Kind.SWORDSMAN, dragon.x + 1, dragon.y - .5 + i * .5));
        run(5);
        assertTrue(group.stream().allMatch(u -> u.hp < u.maxHp()), group.stream().map(u -> u.hp).toList().toString());
    }

    @Test
    void aTowerShootsOnlyWithAGuard() {
        Site tower = tower();
        Unit bandit = enemy(Kind.TROLL, tower, 8);
        run(12);
        bandit.homeX = bandit.x;
        assertEquals(bandit.kind.hp, bandit.hp, "nobody is on the tower");
        realm.units.remove(bandit.id);
        Unit archer = guard(Kind.ARCHER, tower);
        assertFalse(realm.units.containsKey(archer.id));
        Unit far = enemy(Kind.TROLL, tower, 11.5);
        far.wait = 1000;
        run(12);
        assertEquals(far.kind.hp, far.hp, "outside its circle");
        realm.units.remove(far.id);
        Unit near = enemy(Kind.TROLL, tower, 8);
        run(30);
        assertTrue(near.hp < near.kind.hp);
        assertTrue(realm.shots.stream().anyMatch(s -> s.by() == null));
    }

    @Test
    void moreGuardsShootFasterAndTheTownGetsTheGold() {
        Site tower = tower();
        guard(Kind.ARCHER, tower);
        int one = shots(tower);
        guard(Kind.SPEARMAN, tower);
        guard(Kind.SPEARMAN, tower);
        assertTrue(shots(tower) >= 2 * one);
        clear();
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        Unit wolf = enemy(Kind.WOLF, tower, 6);
        wolf.hp = 1;
        run(25);
        assertFalse(realm.units.containsKey(wolf.id));
        assertTrue(lord.stock[Stuff.GOLD.ordinal()] >= gold + Kind.WOLF.bounty());
    }

    /** Arrows in 10 seconds at an enemy that does not fall. */
    private int shots(Site tower) {
        clear();
        Unit target = enemy(Kind.STONE_GIANT, tower, 6);
        int count = 0;
        for (int i = 0; i < 100; i++) {
            target.hp = target.kind.hp;
            target.x = tower.centreX() + 6;
            target.y = tower.centreY();
            tower.hp = tower.structure.hp;
            realm.advance();
            int tick = realm.ticks();
            count += (int) realm.shots.stream().filter(s -> s.tick() == tick && s.by() == null && Math.abs(s.fromX() - tower.centreX()) < .1 && Math.abs(s.fromY() - tower.centreY()) < .1).count();
        }
        return count;
    }

    @Test
    void aTowerHasRoomForThreeSoldiersOnFoot() {
        Site tower = tower();
        List<Unit> group = new ArrayList<>();
        for (int i = 0; i < 5; i++) group.add(soldier(Kind.SPEARMAN, tower));
        int people = realm.people(P);
        assertTrue(order(new Order.Enter(group.stream().map(u -> u.id).toList(), tower.id)).ok());
        run(60);
        assertEquals(3, tower.guards.size());
        assertEquals(people, realm.people(P), "a guard needs its room too");
        assertFalse(order(new Order.Enter(group.stream().map(u -> u.id).toList(), tower.id)).ok(), "it is full");
        Unit rider = soldier(Kind.SCOUT, tower);
        Unit villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        assertFalse(order(new Order.Enter(List.of(rider.id, villager.id), tower.id)).ok());
        assertFalse(order(new Order.Enter(List.of(group.getFirst().id), centre.id)).ok());
    }

    @Test
    void guardsComeDownWhenTheyMustAndWhenTheTowerFalls() {
        Site tower = tower();
        Unit one = guard(Kind.ARCHER, tower);
        Unit two = guard(Kind.SPEARMAN, tower);
        assertTrue(order(new Order.Leave(tower.id, one.id)).ok());
        assertTrue(realm.units.containsKey(one.id) && !realm.units.containsKey(two.id));
        assertFalse(order(new Order.Leave(tower.id, one.id)).ok(), "it is not there");
        realm.remove(tower);
        assertTrue(realm.units.containsKey(two.id));
        assertTrue(realm.isOpen(two.tileX(), two.tileY()));
        run(50);
        assertEquals(two.maxHp(), two.hp);
    }

    @Test
    void rivalsPutGuardsOnTheirTowers() {
        Realm map = new Realm(4, Realm.SIZE, 3, Level.NORMAL);
        boolean hasGuard = false;
        for (int i = 0; i < 30_000 && !hasGuard; i++) {
            map.advance();
            hasGuard = i % 100 == 0 && map.sites.values().stream().anyMatch(s -> s.owner > 0 && !s.guards.isEmpty());
        }
        assertTrue(hasGuard);
    }

    @Test
    void aGameFromBeforeTheMonstersContinues(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v5.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm old = new Storage(folder).loadRealm().orElseThrow();
        List<Site> towers = old.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.WATCH_TOWER).toList();
        assertFalse(towers.isEmpty());
        assertTrue(towers.stream().noneMatch(Site::canShoot));
        for (int i = 0; i < 4300; i++) old.advance();
        assertTrue(old.units.values().stream().anyMatch(u -> u.isRoaming));
        assertTrue(old.units.values().stream().anyMatch(u -> Boss.of(u.kind) != null));
        assertFalse(RealmView.state(old, P, 0).isEmpty());
    }
}
