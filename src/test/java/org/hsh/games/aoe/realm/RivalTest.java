package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

class RivalTest {
    private static final int P = Realm.PLAYER;

    private static Realm large(long seed, Level level) {
        return new Realm(seed, Realm.SIZE, Realm.MAX_RIVALS, level);
    }

    private static void run(Realm realm, int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private static Site centre(Realm realm, int owner) {
        return realm.sites.values().stream().filter(s -> s.owner == owner && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
    }

    private static long count(Realm realm, int owner, Structure structure) {
        return realm.sites.values().stream().filter(s -> s.owner == owner && s.structure == structure && s.isReady).count();
    }

    private static String picture(Realm realm) {
        StringBuilder all = new StringBuilder();
        for (Lord lord : realm.lords) all.append(RealmView.state(realm, lord.id, 0));
        return all.toString();
    }

    @Test
    void eachTownHasTheSameStartAndAWayToAllOthers() {
        LongStream.range(0, 12).parallel().forEach(seed -> {
            Realm realm = large(seed, Level.NORMAL);
            Unit walker = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.SCOUT).findFirst().orElseThrow();
            for (Lord lord : realm.lords) {
                Site home = centre(realm, lord.id);
                assertEquals(5, realm.people(lord.id));
                for (Growth growth : List.of(Growth.BERRIES, Growth.GOLD, Growth.STONE, Growth.TREE)) {
                    long near = realm.nodes.values().stream().filter(n -> n.growth == growth && Math.hypot(n.x - home.centreX(), n.y - home.centreY()) < 18).count();
                    assertTrue(near >= 3, "map " + seed + ", town " + lord.id + ", " + growth + " " + near);
                }
                assertTrue(realm.route(walker, home.x, home.y, home.structure.size, 1), "map " + seed + ", way to town " + lord.id);
                for (Lord other : realm.lords) {
                    Site there = centre(realm, other.id);
                    assertTrue(other == lord || Math.hypot(there.x - home.x, there.y - home.y) > 80, "map " + seed);
                }
            }
        });
    }

    @Test
    void aRivalBuildsATownWithTheSamePricesAsAPerson() {
        Realm realm = large(3, Level.NORMAL);
        run(realm, 12_000);
        for (int id = 1; id <= Realm.MAX_RIVALS; id++) {
            Lord lord = realm.lords.get(id);
            assertTrue(lord.age.compareTo(Age.FEUDAL) >= 0, lord.name());
            assertTrue(count(realm, id, Structure.HOUSE) >= 3 && count(realm, id, Structure.BARRACKS) >= 1 && count(realm, id, Structure.FARM) >= 2, lord.name());
            assertTrue(realm.people(id) >= 25, lord.name());
            for (double stock : lord.stock) assertTrue(stock >= 0);
        }
        assertEquals(5, realm.people(P), "nobody plays for the person");
    }

    @Test
    void aGameWithRivalsIsTheSameForTheSameSeedAndAfterASave() throws Exception {
        Realm one = large(5, Level.HARD);
        Realm two = large(5, Level.HARD);
        run(one, 9000);
        run(two, 9000);
        assertEquals(picture(one), picture(two));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(one);
        }
        Realm copy = (Realm) new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray())).readObject();
        run(two, 3000);
        run(copy, 3000);
        assertEquals(picture(two), picture(copy));
    }

    @Test
    void rivalsMakeWarAndTheTownOfAPersonWhoDoesNothingFalls() {
        Realm realm = large(1, Level.HARD);
        for (int minute = 0; minute < 70 && !realm.lords.getFirst().isFallen; minute++) run(realm, 600);
        assertTrue(realm.lords.getFirst().isFallen);
        assertEquals(0, realm.people(P));
        assertFalse(realm.execute(P, new Order.Stop(List.of(1))).ok());
        assertEquals(1, ((List<?>) ((List<?>) RealmView.state(realm, P, 0).get("lords")).getFirst()).get(2));
    }

    @Test
    void whoLosesTheLastTownCenterIsOutAndTheLastTownWins() {
        Realm realm = large(2, Level.EASY);
        for (int id = 1; id <= Realm.MAX_RIVALS; id++) {
            assertEquals(false, RealmView.state(realm, P, 0).get("isWon"));
            realm.remove(centre(realm, id));
            run(realm, Realm.TICKS_PER_SECOND);
            assertTrue(realm.lords.get(id).isFallen);
            assertEquals(0, realm.people(id));
            String name = realm.lords.get(id).name();
            assertTrue(realm.lords.getFirst().notices.stream().anyMatch(n -> n.text().equals(name + " has fallen.")));
        }
        assertEquals(true, RealmView.state(realm, P, 0).get("isWon"));
        assertFalse(realm.lords.getFirst().isFallen);
    }

    @Test
    void aTownKnowsABuildingOnlyAfterSomebodySawIt() {
        // The player hears about the towns of the rivals, but not about the camps of the bandits. The rivals hear nothing.
        Realm realm = large(4, Level.NORMAL);
        Lord lord = realm.lords.getFirst();
        Site home = realm.sites.values().stream().filter(s -> s.owner == Realm.WILD && !lord.seen.contains(s.id)).findFirst().orElseThrow();
        java.util.Arrays.fill(lord.explored, true);
        assertFalse(realm.knows(lord, home), "known ground is not a known building");
        assertFalse(realm.knows(realm.lords.get(1), centre(realm, 2)));
        assertFalse(realm.execute(P, new Order.Attack(List.of(scout(realm).id), home.id)).ok());
        Unit scout = scout(realm);
        int tile = realm.freeTile(home.x - 2, home.y);
        scout.x = tile % realm.size + .5;
        scout.y = tile / realm.size + .5;
        run(realm, 5);
        assertTrue(realm.knows(lord, home));
        if (realm.units.containsKey(scout.id)) realm.remove(scout);
        run(realm, 100);
        assertTrue(realm.knows(lord, home), "the map remembers it");
    }

    private static Unit scout(Realm realm) {
        return realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.SCOUT).findFirst().orElseThrow();
    }

    @Test
    void soldiersOnAMarchFightOnTheWayAndThenContinue() {
        Realm realm = new Realm(7);
        Site home = centre(realm, P);
        double x = home.x + 1.5;
        double y = home.y + 5.5;
        Unit soldier = realm.add(P, Kind.MILITIA, x, y);
        soldier.hp = 5000;
        Unit bandit = realm.add(Realm.WILD, Kind.BANDIT, x - 4, y);
        bandit.wait = 5000;
        run(realm, 5);
        assertTrue(realm.execute(P, new Order.March(List.of(soldier.id), x - 6, y)).ok());
        run(realm, 400);
        assertFalse(realm.units.containsKey(bandit.id), "it fought the bandit");
        assertTrue(Math.hypot(soldier.x - x + 6, soldier.y - y) < 2.5, "it arrived");
        assertEquals(Task.IDLE, soldier.task);
    }

    @Test
    void aSoldierWithoutAnOrderGoesBackToItsPlaceAfterAFight() {
        Realm realm = new Realm(7);
        Site home = centre(realm, P);
        Unit soldier = realm.add(P, Kind.MILITIA, home.x + 1.5, home.y + 5.5);
        soldier.hp = 5000;
        Unit bandit = realm.add(Realm.WILD, Kind.BANDIT, home.x - 3.5, home.y + 5.5);
        bandit.wait = 5000;
        run(realm, 500);
        assertFalse(realm.units.containsKey(bandit.id));
        assertTrue(Math.hypot(soldier.x - home.x - 1.5, soldier.y - home.y - 5.5) < 1.5);
    }

    @Test
    void villagersRepairABuilding() {
        Realm realm = new Realm(7);
        Site home = centre(realm, P);
        List<Integer> villagers = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).map(u -> u.id).toList();
        assertFalse(realm.execute(P, new Order.Help(villagers, home.id)).ok(), "nothing to repair");
        home.hp = home.structure.hp * .9;
        assertTrue(realm.execute(P, new Order.Help(villagers, home.id)).ok());
        run(realm, 1500);
        assertEquals(home.structure.hp, home.hp);
        assertTrue(realm.units.values().stream().noneMatch(u -> u.task == Task.BUILD));
    }

    @Test
    void aGameWithRivalsFromTheVersionWithTwoAgesContinues(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v2.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm realm = new Storage(folder).loadRealm().orElseThrow();
        assertEquals(Realm.SIZE, realm.size);
        int[] people = realm.lords.stream().mapToInt(l -> realm.people(l.id)).toArray();
        run(realm, 6000);
        for (Lord lord : realm.lords.subList(1, realm.lords.size())) {
            assertTrue(lord.isFallen || people[lord.id] == 0 || realm.people(lord.id) > 5, lord.name());
            assertNotNull(lord.heroes);
        }
        assertFalse(picture(realm).isEmpty());
        assertFalse(realm.isSmall());
    }

    @Test
    void aGameWithHeroesFromBeforeTheSquadsContinues(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v3.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm realm = new Storage(folder).loadRealm().orElseThrow();
        Lord lord = realm.lords.getFirst();
        assertTrue(lord.heroes.size() > 1 && realm.leftAt() == 0);
        List<Integer> army = realm.units.values().stream().filter(u -> u.owner == P && u.kind != Kind.VILLAGER).map(u -> u.id).toList();
        assertTrue(realm.execute(P, new Order.Form(1, army)).ok());
        run(realm, 1200);
        assertFalse(realm.quests.units(lord, 1).isEmpty());
        assertFalse(picture(realm).isEmpty());
    }

    @Test
    void aGameWithSquadsFromBeforeTheMerchantContinues(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v4.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm realm = new Storage(folder).loadRealm().orElseThrow();
        Lord lord = realm.lords.getFirst();
        assertTrue(lord.missions > 0 && lord.wares.isEmpty());
        assertFalse(picture(realm).isEmpty(), "with the prizes from before");
        realm.dawn(20_000);
        run(realm, 1200);
        assertEquals(6, lord.wares.size());
        assertEquals(3, lord.errands.size());
        assertTrue(realm.execute(P, new Order.TakeGift()).ok());
        assertFalse(picture(realm).isEmpty());
    }

    @Test
    void aTownFromTheFirstVersionContinues(@TempDir Path folder) throws IOException {
        try (InputStream save = getClass().getResourceAsStream("/saves/realm-v1.sav")) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm realm = new Storage(folder).loadRealm().orElseThrow();
        assertEquals(Realm.SMALL, realm.size);
        int people = realm.people(P);
        assertTrue(people > 5);
        Steward steward = new Steward(realm);
        steward.play(3000);
        assertTrue(realm.people(P) >= people);
        assertFalse(realm.lords.getFirst().isFallen);
    }
}
