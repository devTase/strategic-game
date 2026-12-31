package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The man of the town center who explores the land. */
class LurkerTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = quiet(new Realm(5));

    /** The small valley without animals and bandits, so nobody disturbs him. */
    private static Realm quiet(Realm realm) {
        for (Unit unit : List.copyOf(realm.units.values())) if (unit.owner == Realm.WILD) realm.remove(unit);
        for (Site site : List.copyOf(realm.sites.values())) if (site.owner == Realm.WILD) realm.remove(site);
        return realm;
    }

    private static void run(Realm realm, int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private static Lurker man(Realm realm) {
        return realm.lords.getFirst().lurker;
    }

    private static Unit unit(Realm realm) {
        return Lurker.unit(realm, P);
    }

    private static int known(Realm realm) {
        int count = 0;
        for (int tile = 0; tile < realm.size * realm.size; tile++) if (realm.lords.getFirst().known.has(tile)) count++;
        return count;
    }

    private Reply out(Realm realm) {
        return realm.execute(P, new Order.CallLurker(true));
    }

    private static String news(Realm realm) {
        return realm.lords.getFirst().notices.toString();
    }

    @Test
    void heGoesOutAndUncoversMoreWithTime() {
        int before = known(realm);
        assertNull(unit(realm));
        assertTrue(out(realm).ok());
        run(realm, 200);
        int soon = known(realm);
        run(realm, 400);
        assertTrue(soon > before, soon + " after " + before);
        assertTrue(known(realm) > soon);
    }

    @Test
    void nobodyMistakesHimForAHeroWhoIsAway() {
        out(realm);
        assertNotNull(unit(realm));
        assertNull(realm.units.get(Hero.AWAY));
        assertSame(unit(realm), realm.units.get(Lurker.NUMBER));
    }

    @Test
    void thereIsOnlyOneOfHim() {
        out(realm);
        out(realm);
        assertEquals(1, realm.units.values().stream().filter(u -> u.kind == Kind.LURKER).count());
        assertFalse(realm.execute(P, new Order.Train(realm.centre(P).id, Kind.LURKER)).ok());
    }

    @Test
    void heComesHomeByOrder() {
        out(realm);
        run(realm, 300);
        assertTrue(realm.execute(P, new Order.CallLurker(false)).ok());
        run(realm, 1200);
        assertNull(unit(realm));
        assertEquals(Lurker.Mode.HOME, man(realm).mode);
        assertFalse(realm.execute(P, new Order.CallLurker(false)).ok());
    }

    @Test
    void heGoesWhereThePlayerSendsHim() {
        out(realm);
        Site home = realm.centre(P);
        assertTrue(realm.execute(P, new Order.SendLurker(home.x + 20, home.y)).ok());
        double far = 1e9;
        for (int i = 0; i < 300; i++) {
            realm.advance();
            far = Math.min(far, Math.hypot(unit(realm).x - home.x - 20, unit(realm).y - home.y));
        }
        assertTrue(far < 6, "nearest " + far);
    }

    /** All tiles that somebody can walk to from the town. */
    private static BitSet reachable(Realm realm) {
        Site home = realm.centre(P);
        BitSet seen = new BitSet();
        Deque<Integer> open = new ArrayDeque<>(List.of(realm.freeTile(home.x - 1, home.y + home.structure.size)));
        seen.set(open.peek());
        while (!open.isEmpty()) {
            int tile = open.poll();
            for (int next : new int[]{tile - 1, tile + 1, tile - realm.size, tile + realm.size}) {
                if (next < 0 || next >= realm.size * realm.size || seen.get(next) || !realm.isOpen(next % realm.size, next / realm.size, P)) continue;
                seen.set(next);
                open.add(next);
            }
        }
        return seen;
    }

    @Test
    void atTheEndHeKnowsAllThatHeCanReachAndComesHome() {
        Site home = realm.centre(P);
        // An island of land in the sea that nobody can reach.
        for (int y = 4; y < 24; y++) for (int x = 4; x < 24; x++) if (Math.hypot(x - home.x, y - home.y) > 8 && (x < 8 || x >= 20 || y < 8 || y >= 20)) realm.land[y * realm.size + x] = Terrain.SEA;
        out(realm);
        for (int i = 0; i < 20_000 && unit(realm) != null; i += 10) {
            run(realm, 10);
            quiet(realm);
        }
        assertNull(unit(realm), "he is still out, and the town knows " + known(realm));
        assertTrue(news(realm).contains("knows all the land"), news(realm));
        reachable(realm).stream().forEach(tile -> assertTrue(realm.lords.getFirst().known.has(tile), tile % realm.size + " " + tile / realm.size));
        assertTrue(out(realm).ok());
        assertNotEquals(Lurker.Mode.EXPLORE, man(realm).mode, "nothing is left");
    }

    @Test
    void heCountsNowhereAsAVillagerOrASoldier() {
        Lord lord = realm.lords.getFirst();
        int people = realm.people(P);
        int score = realm.score(lord);
        out(realm);
        Unit unit = unit(realm);
        assertEquals(people, realm.people(P));
        assertEquals(score, realm.score(lord));
        assertFalse(unit.kind.isWorker() || unit.kind.isSoldier() || unit.kind.isTrader() || unit.kind.canJoin() || unit.kind.canGuard());
        List<Integer> him = List.of(unit.id);
        assertFalse(realm.execute(P, new Order.Form(1, him)).ok());
        assertFalse(realm.execute(P, new Order.Move(him, 3, 3)).ok());
        assertFalse(realm.execute(P, new Order.Stop(him)).ok() && unit.task == Task.IDLE);
        assertFalse(realm.execute(P, new Order.Remove(unit.id)).ok());
    }

    @Test
    void heRunsFromAnEnemyAndNobodyAttacksHim() {
        out(realm);
        Unit unit = unit(realm);
        Unit wolf = realm.add(Realm.WILD, Kind.WOLF, unit.x + 6, unit.y);
        double before = Math.hypot(wolf.x - unit.x, wolf.y - unit.y);
        run(realm, 30);
        assertTrue(Math.hypot(wolf.x - unit.x, wolf.y - unit.y) > before);
        assertNotEquals(unit.id, wolf.target);
        assertEquals(unit.kind.hp, unit.hp);
    }

    @Test
    void whoCatchesHimSendsHimHomeForSomeMinutes() {
        out(realm);
        Unit unit = unit(realm);
        realm.add(Realm.WILD, Kind.BANDIT, unit.x + .5, unit.y);
        man(realm).advance(realm, realm.lords.getFirst());
        assertNull(unit(realm));
        assertTrue(news(realm).contains("caught the lurker"));
        assertFalse(out(realm).ok());
        for (Unit bandit : List.copyOf(realm.units.values())) if (bandit.owner == Realm.WILD) realm.remove(bandit);
        run(realm, Lurker.REST);
        assertTrue(out(realm).ok());
    }

    @Test
    void inTheRingOfLightHeDoesNotRun() {
        realm.shelter();
        run(realm, 20);
        assertNotNull(realm.ward);
        out(realm);
        Unit unit = unit(realm);
        realm.add(Realm.WILD, Kind.WOLF, unit.x + .5, unit.y);
        man(realm).advance(realm, realm.lords.getFirst());
        assertNotNull(unit(realm));
        assertFalse(news(realm).contains("caught the lurker"));
    }

    @Test
    void inTheWinterHeIsOnTheLandWhenTheIceBreaks() {
        Site home = realm.centre(P);
        realm.land[(home.y + 10) * realm.size + home.x] = Terrain.WATER;
        realm.skies.freeze();
        out(realm);
        Unit unit = unit(realm);
        unit.stand();
        unit.x = home.x + .5;
        unit.y = home.y + 10.5;
        realm.skies.thaw();
        assertFalse(realm.isWater((int) unit.x, (int) unit.y));
        run(realm, 100);
        assertNotNull(unit(realm));
    }

    @Test
    void newLandMovesHimAndHisPlace() {
        Realm wide = new Realm(5, Realm.SIZE, 1, Level.EASY);
        out(wide);
        run(wide, 50);
        Unit unit = unit(wide);
        double x = unit.x;
        int target = man(wide).targetX;
        Horizon.grow(wide, Horizon.STEP, 0, unit);
        assertEquals(x + Horizon.STEP, unit.x, 1e-9);
        run(wide, 10);
        assertTrue(man(wide).targetX < 0 || target < 0 || man(wide).targetX >= Horizon.STEP);
        assertNotNull(unit(wide));
    }

    @Test
    void afterALongTimeWithoutThePlayerHeIsAtHome() {
        out(realm);
        run(realm, 50);
        realm.rest(60);
        assertNotNull(unit(realm));
        realm.rest(3600);
        assertNull(unit(realm));
    }

    @Test
    void theRivalsStayAsTheyWere() {
        Realm one = new Realm(11, Realm.SIZE, 3, Level.NORMAL);
        Realm other = new Realm(11, Realm.SIZE, 3, Level.NORMAL);
        out(other);
        other.execute(P, new Order.CallLurker(false));
        run(one, 3000);
        run(other, 3000);
        for (int id = 1; id <= 3; id++) {
            assertEquals(one.score(one.lords.get(id)), other.score(other.lords.get(id)));
            assertNull(Lurker.unit(other, id));
        }
        assertFalse(other.execute(1, new Order.CallLurker(true)).ok());
    }

    @Test
    void anOldSaveHasHimToo(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v9.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Storage storage = new Storage(folder);
        Realm old = storage.loadRealm().orElseThrow();
        assertTrue(out(old).ok());
        run(old, 100);
        storage.saveRealm(old);
        Realm again = storage.loadRealm().orElseThrow();
        assertNotNull(unit(again));
        run(again, 100);
    }

    @Test
    void thePageKnowsHim() throws IOException {
        out(realm);
        Map<String, Object> state = LurkerView.add(RealmView.state(realm, P, 0), realm);
        Map<?, ?> view = (Map<?, ?>) state.get("lurker");
        assertEquals(unit(realm).id, view.get("unit"));
        assertTrue(view.get("text").toString().startsWith("Explores"), view.toString());
        assertTrue(page("lurker.js").contains("Figures.MONSTERS.LURKER"));
        assertTrue(page("index.html").contains("lurker.js"));
    }

    private static String page(String file) throws IOException {
        try (InputStream in = LurkerTest.class.getResourceAsStream("/realm/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
