package org.hsh.games.aoe.realm;

import org.hsh.games.aoe.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ornaments and clothes after a save, on more land and on a different map, and that no rival feels them. */
class DecorReturnTest {
    private static final int P = Realm.PLAYER;
    private static final int SECOND = Realm.TICKS_PER_SECOND;

    @Test
    void theOrnamentsAndClothesGoWithTheTownToADifferentLand() {
        DecorScene scene = new DecorScene();
        Lord lord = scene.lord;
        scene.free(Ornament.VILLAGE_FOUNTAIN, 10, 0);
        int far = scene.x + 90 < scene.realm.size - 6 ? 90 : -90;
        for (int dy = -4; dy < 8; dy++) for (int dx = -4; dx < 8; dx++) scene.clear(scene.x + far + dx, scene.y + dy);
        scene.realm.raise(P, Structure.TOWN_CENTER, scene.x + far, scene.y);
        scene.free(Ornament.STREET_LANTERN, far, 5);
        lord.decor.keep(Ornament.FLOWER_BED, 2);
        lord.decor.reached = 1;
        int gems = lord.gems;
        scene.hero(Champion.ODO);
        scene.realm.execute(P, new DecorOrder.Wear(Champion.ODO, Attire.CHALK));
        Realm world = scene.realm.widen(3, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
        Lord now = world.lords.getFirst();
        Site home = world.centre(P);
        assertEquals(Ornament.VILLAGE_FOUNTAIN, now.decor.at(home.x + 10, home.y).what());
        assertEquals(home.x + 10, now.decor.pieces.getFirst().x());
        assertEquals(1, now.decor.pieces.size());
        assertEquals(Map.of(Ornament.STREET_LANTERN, 1, Ornament.FLOWER_BED, 2), now.decor.store);
        assertEquals(Attire.CHALK, now.decor.worn.get(Champion.ODO));
        for (int i = 0; i < SECOND; i++) world.advance();
        assertEquals(gems, now.gems);
        assertEquals(1, now.decor.reached);
        assertEquals(1, now.decor.pieces.size());
    }

    @Test
    void anOrnamentStaysBesideItsBuildingsWhenTheLandGrows() {
        DecorScene scene = new DecorScene(new Realm(7, Realm.SMALL, 0, Level.NORMAL));
        scene.free(Ornament.FLOWER_BED, 6, 6);
        assertEquals(Ornament.FLOWER_BED, scene.at(6, 6).what());
        long since = scene.realm.revision;
        Horizon.grow(scene.realm, Horizon.STEP, 0, scene.realm.add(P, Kind.SCOUT, scene.x + 8.5, scene.y + 8.5));
        Site home = scene.realm.centre(P);
        assertEquals(scene.x + Horizon.STEP, home.x);
        assertEquals(Ornament.FLOWER_BED, scene.lord.decor.at(home.x + 6, home.y + 6).what());
        assertTrue(RealmView.state(scene.realm, P, since).containsKey("decor"), "the page hears about the new places");
    }

    @Test
    void aSaveFromBeforeOpensAndGetsTheRareThingsThatTheTownEarned(@TempDir Path folder) throws IOException {
        try (InputStream save = new GZIPInputStream(getClass().getResourceAsStream("/saves/realm-v9.sav.gz"))) {
            Files.copy(save, folder.resolve("realm.sav"));
        }
        Realm realm = new Storage(folder).loadRealm().orElseThrow();
        Lord lord = realm.lords.getFirst();
        lord.chests = 5;
        lord.titans = 0;
        int buildings = realm.census.sites(P).size();
        int people = realm.people(P);
        int gems = lord.gems;
        int heroes = lord.heroes.size();
        assertEquals(0, lord.decor.beauty());
        new Ornaments(realm, lord).check();
        assertEquals(1, lord.decor.stored(Ornament.FINDERS_CAIRN));
        assertEquals(0, lord.decor.stored(Ornament.TITANS_FOOTPRINT));
        assertTrue(lord.decor.pieces.isEmpty() && lord.decor.worn.isEmpty());
        assertEquals(List.of(buildings, people, gems, heroes), List.of(realm.census.sites(P).size(), realm.people(P), lord.gems, lord.heroes.size()));
        for (Attire attire : List.of(Attire.CHALK, Attire.CHESTNUT, Attire.MOSS)) assertTrue(new Tailor(realm, lord).has(attire));
    }

    @Test
    void aSaveKeepsOrnamentsAndClothes(@TempDir Path folder) throws IOException {
        DecorScene scene = new DecorScene();
        scene.free(Ornament.MOON_ARCH, 6, 6);
        scene.lord.decor.keep(Ornament.FLOWER_BED, 2);
        scene.hero(Champion.ODO);
        scene.realm.execute(P, new DecorOrder.Wear(Champion.ODO, Attire.MOSS));
        Ornaments.give(scene.realm, scene.lord, Ornament.FINDERS_CAIRN);
        Storage storage = new Storage(folder);
        storage.saveRealm(scene.realm);
        Lord again = storage.loadRealm().orElseThrow().lords.getFirst();
        assertEquals(Ornament.MOON_ARCH, again.decor.at(scene.x + 7, scene.y + 7).what());
        assertEquals(Map.of(Ornament.FLOWER_BED, 2, Ornament.FINDERS_CAIRN, 1), again.decor.store);
        assertEquals(Map.of(Champion.ODO, Attire.MOSS), again.decor.worn);
        assertEquals(2, again.decor.joys.size());
        assertEquals(1, again.decor.reached);
    }

    @Test
    void theRivalsStayTheSameWithOrnamentsAndClothes() {
        Realm without = new Realm(7, Realm.SIZE, 3, Level.NORMAL);
        Realm with = new Realm(7, Realm.SIZE, 3, Level.NORMAL);
        Lord lord = with.lords.getFirst();
        lord.heroes.add(new Hero(Champion.ODO));
        without.lords.getFirst().heroes.add(new Hero(Champion.ODO));
        lord.decor.keep(Ornament.FLOWER_BED, 20);
        Site home = with.centre(P);
        for (int i = 0; i < 1600 && lord.decor.pieces.size() < 20; i++) with.execute(P, new DecorOrder.Place(Ornament.FLOWER_BED, home.x - 20 + i % 40, home.y - 20 + i / 40));
        assertEquals(20, lord.decor.pieces.size());
        lord.decor.keep(Ornament.VILLAGE_FOUNTAIN, 1);
        for (int i = 0; i < 1600 && lord.decor.reached == 0; i++) with.execute(P, new DecorOrder.Place(Ornament.VILLAGE_FOUNTAIN, home.x - 20 + i % 40, home.y - 20 + i / 40));
        assertEquals(1, lord.decor.reached);
        assertTrue(with.execute(P, new DecorOrder.Wear(Champion.ODO, Attire.CHALK)).ok());
        for (int minute = 1; minute <= 20; minute++) {
            for (int i = 0; i < 60 * SECOND; i++) {
                without.advance();
                with.advance();
            }
            assertEquals(all(without), all(with), "after " + minute + " minutes");
        }
        for (Lord rival : with.lords.subList(1, with.lords.size())) {
            assertTrue(rival.decor.pieces.isEmpty() && rival.decor.store.isEmpty());
            assertFalse(with.execute(rival.id, new DecorOrder.Place(Ornament.FLOWER_BED, home.x + 8, home.y + 8)).ok());
        }
    }

    private static String all(Realm realm) {
        StringBuilder all = new StringBuilder();
        for (Lord lord : realm.lords) all.append(lord.age).append(Arrays.toString(lord.stock)).append(realm.people(lord.id)).append(' ');
        for (Unit unit : realm.units.values()) all.append(unit.id).append(unit.kind).append(unit.x).append(',').append(unit.y).append(' ').append(unit.hp);
        for (Site site : realm.sites.values()) all.append(site.id).append(site.structure).append(site.hp());
        return all.toString();
    }
}
