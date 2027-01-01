package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ornaments of the town: their price, their places, the store and the beauty. {@link DecorReturnTest} has the saves, the move and the rivals. */
class OrnamentTest {
    private static final int P = Realm.PLAYER;
    private static final String IN_THE_WAY = "Something is in the way.";

    private final DecorScene scene = new DecorScene();
    private final Realm realm = scene.realm;
    private final Lord lord = scene.lord;
    private final Decor decor = lord.decor;

    private static void refused(String text, Reply reply) {
        assertFalse(reply.ok());
        assertEquals(text, reply.text());
    }

    @Test
    void anOrnamentCostsItsPriceAndStandsAtOnce() {
        scene.stock(0, 39, 0, 0);
        assertTrue(scene.place(Ornament.FLOWER_BED, 6, 0).ok());
        assertEquals(Ornament.FLOWER_BED, scene.at(6, 0).what());
        assertEquals(19, scene.stock(Stuff.WOOD));
        assertEquals(2, decor.beauty());
        refused("You need 1 more wood.", scene.place(Ornament.FLOWER_BED, 7, 0));
        assertEquals(1, decor.pieces.size());
        assertEquals(19, scene.stock(Stuff.WOOD));
        assertEquals(List.of(List.of(scene.at(6, 0).id(), Ornament.FLOWER_BED.ordinal(), scene.x + 6, scene.y)), scene.view().get("pieces"));
        assertEquals(2, scene.view().get("beauty"));
    }

    @Test
    void anOrnamentCannotStandOnAPlaceThatIsNotFree() {
        scene.stock(0, 200, 0, 0);
        realm.grow(Growth.TREE, scene.x + 6, scene.y);
        refused(IN_THE_WAY, scene.place(Ornament.FLOWER_BED, 6, 0));
        refused(IN_THE_WAY, scene.place(Ornament.FLOWER_BED, 0, 0));
        realm.land[scene.y * realm.size + scene.x + 7] = Terrain.WATER;
        refused("The ground is too wet here.", scene.place(Ornament.FLOWER_BED, 7, 0));
        int dark = scene.tile(t -> !lord.known.has(t % realm.size, t / realm.size));
        refused("Explore this place first.", realm.execute(P, new DecorOrder.Place(Ornament.FLOWER_BED, dark % realm.size, dark / realm.size)));
        lord.plot.spots.add(new Spot(Prop.HEARTH, scene.x + 8.5, scene.y + .5, 0));
        refused(IN_THE_WAY, scene.place(Ornament.FLOWER_BED, 8, 0));
        realm.bargains.deals.add(new Deal(1, Stall.values()[0], scene.x, scene.y + 12, 10, false, 10_000));
        refused(IN_THE_WAY, scene.place(Ornament.FLOWER_BED, 0, 12));
        refused("That is outside the map.", realm.execute(P, new DecorOrder.Place(Ornament.FLOWER_BED, -1, 5)));
        refused("That is outside the map.", realm.execute(P, new DecorOrder.Place(Ornament.FLOWER_BED, 5, realm.size)));
        assertEquals(200, scene.stock(Stuff.WOOD));
        assertTrue(decor.pieces.isEmpty());
    }

    @Test
    void anOrnamentStandsAtMost40TilesFromATownCenter() {
        scene.stock(0, 200, 0, 0);
        int middle = (int) scene.home.centreX();
        for (int dx = 39; dx <= 42; dx++) scene.clear(middle + dx, (int) scene.home.centreY());
        int row = (int) scene.home.centreY() - scene.y;
        refused("This is too far from your town.", scene.place(Ornament.FLOWER_BED, middle - scene.x + 41, row));
        assertEquals(200, scene.stock(Stuff.WOOD));
        assertTrue(scene.place(Ornament.FLOWER_BED, middle - scene.x + 39, row).ok());
        scene.home.isReady = false;
        refused("This is too far from your town.", scene.place(Ornament.FLOWER_BED, 6, 0));
    }

    @Test
    void theVillageOfTheBlackTowerHasNoRoomForAnOrnament() {
        Realm world = new Realm(5, Realm.WORLD, Realm.WORLD_RIVALS, Level.NORMAL);
        Lord player = world.lords.getFirst();
        int x = (int) world.throne.x;
        int y = (int) world.throne.y + Hollow.RADIUS - 2;
        world.land[y * world.size + x] = Terrain.GRASS;
        if (world.nodeAt(x, y) != null) world.remove(world.nodeAt(x, y));
        player.known.add(x, y);
        refused(IN_THE_WAY, world.execute(P, new DecorOrder.Place(Ornament.FLOWER_BED, x, y)));
    }

    @Test
    void aLargeOrnamentNeedsAllItsTiles() {
        scene.stock(0, 0, 500, 500);
        realm.grow(Growth.TREE, scene.x + 7, scene.y + 7);
        refused(IN_THE_WAY, scene.place(Ornament.VILLAGE_FOUNTAIN, 6, 6));
        assertTrue(scene.place(Ornament.VILLAGE_FOUNTAIN, 8, 6).ok());
        refused(IN_THE_WAY, scene.place(Ornament.VILLAGE_FOUNTAIN, 9, 7));
        for (int i = 0; i < 4; i++) assertNotNull(scene.at(8 + i % 2, 6 + i / 2));
        assertNull(scene.at(10, 6));
    }

    @Test
    void aRoadFollowsTheLineAndLeavesOutATileThatIsNotFree() {
        scene.stock(0, 0, 0, 18);
        realm.grow(Growth.TREE, scene.x + 8, scene.y + 6);
        assertTrue(scene.lay(Ornament.GRAVEL_PATH, 5, 6, 14, 6).ok());
        for (int i = 5; i <= 14; i++) assertEquals(i != 8, scene.at(i, 6) != null, "tile " + i);
        assertEquals(9, scene.count(Ornament.GRAVEL_PATH));
        assertEquals(Growth.TREE, realm.nodeAt(scene.x + 8, scene.y + 6).growth);
        assertEquals(0, scene.stock(Stuff.STONE));
    }

    @Test
    void aRoadIsPaidCompletelyOrNotAtAll() {
        scene.stock(0, 0, 0, 19);
        refused("You need 1 more stone.", scene.lay(Ornament.GRAVEL_PATH, 5, 6, 14, 6));
        assertTrue(decor.pieces.isEmpty());
        decor.keep(Ornament.GRAVEL_PATH, 3);
        assertTrue(scene.lay(Ornament.GRAVEL_PATH, 5, 6, 14, 6).ok());
        assertEquals(5, scene.stock(Stuff.STONE), "three pieces come from the store");
        assertEquals(0, decor.stored(Ornament.GRAVEL_PATH));
        refused(IN_THE_WAY, scene.lay(Ornament.GRAVEL_PATH, 5, 6, 14, 6));
    }

    @Test
    void onlyWaysAndHedgesMakeALineAndItHasAnEnd() {
        scene.stock(0, 9000, 0, 9000);
        refused("You cannot draw a line of this.", scene.lay(Ornament.FLOWER_BED, 5, 6, 9, 6));
        refused("This line is too long. Draw it in two parts.", scene.lay(Ornament.GRAVEL_PATH, -40, 6, 40, 6));
        refused("That is outside the map.", scene.lay(Ornament.GRAVEL_PATH, 5, 6, realm.size, 6));
        refused("That is outside the map.", realm.execute(P, new DecorOrder.Lay(Ornament.GRAVEL_PATH, -1, 3, 4, 3)));
        assertTrue(scene.lay(Ornament.GRAVEL_PATH, -39, 6, 40, 6).ok(), "80 tiles");
        assertTrue(scene.lay(Ornament.CLIPPED_HEDGE, 5, 8, 9, 8).ok());
        assertEquals(5, scene.count(Ornament.CLIPPED_HEDGE));
        assertTrue(scene.place(Ornament.PLANK_PATH, 5, 9).ok(), "one tile is a line too");
        assertEquals(1, scene.count(Ornament.PLANK_PATH));
    }

    @Test
    void aWayTakesThePlaceOfADifferentWay() {
        scene.stock(0, 100, 0, 100);
        assertTrue(scene.lay(Ornament.GRAVEL_PATH, 5, 6, 9, 6).ok());
        assertTrue(scene.lay(Ornament.COBBLED_ROAD, 7, 6, 9, 6).ok());
        assertEquals(2, scene.count(Ornament.GRAVEL_PATH));
        assertEquals(3, scene.count(Ornament.COBBLED_ROAD));
        assertEquals(3, decor.stored(Ornament.GRAVEL_PATH));
        assertEquals(100 - 10 - 12, scene.stock(Stuff.STONE));
        refused(IN_THE_WAY, scene.place(Ornament.FLOWER_BED, 9, 6));
        assertTrue(realm.execute(P, new DecorOrder.Shift(scene.at(5, 6).id(), scene.x + 9, scene.y + 6)).ok());
        assertEquals(Ornament.GRAVEL_PATH, scene.at(9, 6).what());
        assertEquals(1, decor.stored(Ornament.COBBLED_ROAD));
        assertEquals(4, decor.pieces.size());
    }

    @Test
    void theSameDragTakesAWayAway() {
        scene.stock(0, 100, 0, 100);
        scene.lay(Ornament.GRAVEL_PATH, 5, 6, 9, 6);
        scene.place(Ornament.FLOWER_BED, 10, 6);
        assertTrue(realm.execute(P, new DecorOrder.Sweep(scene.x + 7, scene.y + 6, scene.x + 12, scene.y + 6)).ok());
        assertEquals(2, scene.count(Ornament.GRAVEL_PATH));
        assertEquals(3, decor.stored(Ornament.GRAVEL_PATH));
        assertEquals(1, scene.count(Ornament.FLOWER_BED), "only ways and hedges go away");
        refused("There is no way here.", realm.execute(P, new DecorOrder.Sweep(scene.x + 7, scene.y + 6, scene.x + 12, scene.y + 6)));
        refused("That is outside the map.", realm.execute(P, new DecorOrder.Sweep(-1, 6, 5, 6)));
        refused("That is outside the map.", realm.execute(P, new DecorOrder.Sweep(5, 6, 5, realm.size)));
    }

    @Test
    void anOrnamentMovesToADifferentPlaceForFree() {
        scene.free(Ornament.VILLAGE_FOUNTAIN, 6, 6);
        int id = scene.at(6, 6).id();
        assertTrue(realm.execute(P, new DecorOrder.Shift(id, scene.x + 11, scene.y + 6)).ok());
        for (int i = 0; i < 4; i++) {
            assertNull(scene.at(6 + i % 2, 6 + i / 2));
            assertEquals(id, scene.at(11 + i % 2, 6 + i / 2).id());
        }
        assertEquals(0, lord.stock[1] + lord.stock[2] + lord.stock[3]);
        assertEquals(8, decor.beauty());
        assertTrue(realm.execute(P, new DecorOrder.Shift(id, scene.x + 12, scene.y + 6)).ok(), "its own tiles are free for it");
        refused(IN_THE_WAY, realm.execute(P, new DecorOrder.Shift(id, scene.x, scene.y)));
        refused("This ornament is not here any more.", realm.execute(P, new DecorOrder.Shift(1, scene.x + 12, scene.y + 6)));
        assertEquals(1, decor.pieces.size());
    }

    @Test
    void anOrnamentThatThePlayerTakesAwayWaitsInTheStore() {
        int id = scene.free(Ornament.FLOWER_BED, 6, 0).id();
        assertTrue(realm.execute(P, new DecorOrder.PutAway(id)).ok());
        assertNull(scene.at(6, 0));
        assertEquals(Map.of(Ornament.FLOWER_BED, 1), scene.view().get("store"));
        assertEquals(0, scene.stock(Stuff.WOOD));
        assertEquals(0, decor.beauty());
        refused("This ornament is not here any more.", realm.execute(P, new DecorOrder.PutAway(id)));
        assertTrue(scene.place(Ornament.FLOWER_BED, 7, 0).ok());
        assertTrue(decor.store.isEmpty());
    }

    @Test
    void aBuildingTakesThePlaceOfAnOrnament() {
        scene.free(Ornament.FLOWER_BED, 7, 7);
        scene.free(Ornament.FLOWER_BED, 12, 12);
        scene.stock(0, 25, 0, 0);
        Unit villager = realm.add(P, Kind.VILLAGER, scene.x + 6.5, scene.y + 10.5);
        assertTrue(realm.execute(P, new Order.Build(List.of(villager.id), Structure.HOUSE, scene.x + 6, scene.y + 6)).ok());
        assertEquals(Structure.HOUSE, realm.siteAt(scene.x + 7, scene.y + 7).structure);
        assertEquals(0, scene.stock(Stuff.WOOD));
        assertEquals(1, decor.stored(Ornament.FLOWER_BED));
        assertEquals(1, decor.pieces.size());
        assertNull(scene.at(7, 7));
    }

    @Test
    void aChestOrWetLandSendsAnOrnamentToTheStore() {
        scene.free(Ornament.FLOWER_BED, 6, 6);
        scene.run(DecorScene.SECOND);
        assertEquals(1, decor.pieces.size());
        realm.grow(Growth.CHEST, scene.x + 6, scene.y + 6);
        scene.run(DecorScene.SECOND);
        assertEquals(1, decor.stored(Ornament.FLOWER_BED));
        assertTrue(scene.news().contains("Flower Bed: back in the store."));
        scene.free(Ornament.VILLAGE_FOUNTAIN, 10, 6);
        scene.free(Ornament.WOODEN_BENCH, 12, 6);
        realm.land[(scene.y + 7) * realm.size + scene.x + 11] = Terrain.WATER;
        realm.bargains.deals.add(new Deal(1, Stall.values()[0], scene.x + 12, scene.y + 6, 10, false, 10_000));
        new Ornaments(realm, lord).check();
        assertTrue(decor.pieces.isEmpty());
        assertTrue(scene.news().contains("2 ornaments: back in the store."));
    }

    @Test
    void nobodyIsStoppedByAnOrnamentAndNobodyAttacksIt() {
        DecorScene other = new DecorScene();
        Piece fountain = scene.free(Ornament.VILLAGE_FOUNTAIN, 8, 7);
        List<List<Unit>> people = new ArrayList<>();
        for (DecorScene one : List.of(scene, other)) {
            Unit villager = one.realm.add(P, Kind.VILLAGER, one.x + 5.5, one.y + 7.5);
            Unit enemy = one.realm.add(Realm.WILD, Kind.BANDIT, one.x + 15.5, one.y + 8.5);
            one.realm.execute(P, new Order.Move(List.of(villager.id), one.x + 14.5, one.y + 7.5));
            people.add(List.of(villager, enemy));
        }
        boolean isOnIt = false;
        for (int i = 0; i < 60 * DecorScene.SECOND; i++) {
            scene.realm.advance();
            other.realm.advance();
            for (int k = 0; k < 2; k++) {
                assertEquals(people.get(1).get(k).x, people.get(0).get(k).x);
                assertEquals(people.get(1).get(k).y, people.get(0).get(k).y);
            }
            Piece here = decor.at(people.get(0).get(0).tileX(), people.get(0).get(0).tileY());
            isOnIt |= here != null;
        }
        assertTrue(isOnIt, "the way goes over the fountain");
        assertEquals(fountain, scene.at(8, 7));
        Unit soldier = realm.add(P, Kind.MILITIA, scene.x + 5.5, scene.y + 9.5);
        assertFalse(realm.execute(P, new Order.Attack(List.of(soldier.id), fountain.id())).ok());
        assertTrue(realm.isOpen(scene.x + 8, scene.y + 7));
    }

    @Test
    void aNewLevelOfBeautyGivesItsPrize() {
        lord.gems = 10;
        for (int i = 0; i < 5; i++) scene.free(Ornament.FLOWER_BED, 6 + i, 6);
        scene.free(Ornament.STREET_LANTERN, 6, 8);
        assertEquals(13, decor.beauty());
        assertEquals(0, decor.reached);
        scene.stock(0, 15, 0, 0);
        assertTrue(scene.place(Ornament.WOODEN_BENCH, 8, 8).ok());
        assertEquals(15, decor.beauty());
        assertEquals(1, decor.reached);
        assertEquals(1, scene.view().get("level"));
        assertEquals(15, lord.gems);
        assertTrue(scene.news().contains("Your town is now a Tidy Hamlet."));
        assertEquals(new Joy(1, List.of(), List.of(), Beauty.TIDY_HAMLET, 5), decor.joys.getLast());
        assertEquals(List.of(Map.of("number", 1, "ornaments", List.of(), "clothes", List.of(), "beauty", "Tidy Hamlet", "gems", 5)), scene.view().get("joys"));
    }

    @Test
    void aLevelOfBeautyGivesItsPrizeOnlyOneTime() {
        aNewLevelOfBeautyGivesItsPrize();
        assertTrue(realm.execute(P, new DecorOrder.PutAway(scene.at(8, 8).id())).ok());
        assertEquals(13, decor.beauty());
        assertTrue(scene.place(Ornament.WOODEN_BENCH, 8, 8).ok());
        assertEquals(15, decor.beauty());
        assertEquals(15, lord.gems);
        assertEquals(0, scene.stock(Stuff.WOOD));
        assertEquals(1, decor.joys.size());
    }

    @Test
    void theLevelsOfBeautyGiveGemsAndClothes() {
        int[] least = {15, 50, 110, 180, 260, 350};
        int[] gems = {5, 10, 15, 20, 30, 50};
        List<String> names = List.of("Tidy Hamlet", "Friendly Village", "Blooming Village", "Fair Town", "Shining Town", "Jewel of the Land");
        assertEquals(6, Beauty.values().length);
        for (Beauty level : Beauty.values()) {
            assertEquals(least[level.ordinal()], level.least);
            assertEquals(gems[level.ordinal()], level.gems);
            assertEquals(names.get(level.ordinal()), level.label);
        }
        decor.reached = 1;
        for (int i = 0; i < 5; i++) decor.pieces.add(new Piece(decor.nextId(), Ornament.TITANS_FOOTPRINT, scene.x + 3 * i - 9, scene.y + 9));
        for (int i = 0; i < 5; i++) decor.pieces.add(new Piece(decor.nextId(), Ornament.GLOWCAP_RING, scene.x + 2 * i - 9, scene.y + 13));
        assertEquals(200, decor.beauty());
        new Ornaments(realm, lord).check();
        assertEquals(4, decor.reached);
        assertEquals(10 + 15 + 20, lord.gems);
        assertTrue(decor.clothes.containsAll(List.of(Attire.INK, Attire.CROWN_GARDENER)));
        assertEquals(new Joy(1, List.of(), List.of(Attire.INK, Attire.CROWN_GARDENER), Beauty.FAIR_TOWN, 45), decor.joys.getLast());
        assertTrue(scene.news().contains("New clothes: Ink, Crown Gardener."));
    }

    @Test
    void onlyTheFirstOnesOfAKindCount() {
        for (int i = 0; i < 6; i++) scene.free(Ornament.FLOWER_BED, -6 + i, 8);
        assertEquals(10, decor.beauty());
        decor.keep(Ornament.COBBLED_ROAD, 21);
        scene.lay(Ornament.COBBLED_ROAD, -10, 10, 9, 10);
        assertEquals(10 + 40, decor.beauty());
        scene.place(Ornament.COBBLED_ROAD, 10, 10);
        assertEquals(10 + 40, decor.beauty());
    }

    @Test
    void theTownHasAtMost400OrnamentsOnTheMap() {
        scene.stock(0, 9000, 0, 9000);
        for (int i = 0; i < 398; i++) decor.pieces.add(new Piece(decor.nextId(), Ornament.PLANK_PATH, scene.x - 20 + i % 40, scene.y + 8 + i / 40));
        decor.changed(realm);
        String full = "Your town has 400 ornaments. Take some away first.";
        refused(full, scene.lay(Ornament.GRAVEL_PATH, 5, 5, 7, 5));
        assertTrue(scene.lay(Ornament.GRAVEL_PATH, 5, 5, 6, 5).ok());
        assertEquals(400, decor.pieces.size());
        refused(full, scene.place(Ornament.FLOWER_BED, 9, 5));
        assertTrue(scene.lay(Ornament.GRAVEL_PATH, -20, 8, -10, 8).ok(), "a different way on the same tiles needs no room");
        assertEquals(400, decor.pieces.size());
        assertTrue(realm.execute(P, new DecorOrder.PutAway(scene.at(5, 5).id())).ok());
        assertTrue(scene.place(Ornament.FLOWER_BED, 9, 5).ok());
    }

    @Test
    void theFifthChestOnTheMapBringsARareOrnament() {
        lord.chests = 4;
        Map<?, ?> origins = (Map<?, ?>) scene.view().get("origins");
        assertEquals("Open 5 chests on the map, 4 of 5", origins.get("FINDERS_CAIRN"));
        refused("Open 5 chests on the map, 4 of 5.", scene.place(Ornament.FINDERS_CAIRN, 6, 6));
        Hero hero = scene.hero(Champion.ODO);
        Unit unit = realm.add(P, Kind.HERO, scene.x + 6.5, scene.y + 9.5);
        unit.hero = hero;
        hero.unit = unit.id;
        realm.grow(Growth.CHEST, scene.x + 6, scene.y + 9);
        scene.run(DecorScene.SECOND);
        assertEquals(5, lord.chests);
        assertEquals(1, decor.stored(Ornament.FINDERS_CAIRN));
        assertTrue(scene.news().contains("New ornament: Finder's Cairn."));
        assertNull(((Map<?, ?>) scene.view().get("origins")).get("FINDERS_CAIRN"));
        scene.stock(0, 0, 0, 0);
        assertTrue(scene.place(Ornament.FINDERS_CAIRN, 6, 6).ok());
        refused("Your town has only one of these.", scene.place(Ornament.FINDERS_CAIRN, 7, 6));
        scene.run(5 * DecorScene.SECOND);
        assertEquals(0, decor.stored(Ornament.FINDERS_CAIRN), "it comes one time");
    }

    @Test
    void thePageHearsHowFarADeedIs() {
        scene.run(DecorScene.SECOND);
        long since = realm.revision;
        scene.run(DecorScene.SECOND);
        assertFalse(RealmView.state(realm, P, realm.revision).containsKey("decor"), "without a change it is not in the answer");
        lord.feasts = 1;
        scene.run(DecorScene.SECOND);
        Map<?, ?> decorNow = (Map<?, ?>) RealmView.state(realm, P, since).get("decor");
        assertEquals("Celebrate 2 festivals, 1 of 2", ((Map<?, ?>) decorNow.get("origins")).get("RIBBON_POLE"));
    }

    @Test
    void eachDeedBringsItsOrnament() {
        lord.dens = 3;
        lord.titans = 1;
        lord.feasts = 2;
        lord.bestNight = 5;
        lord.rank = Rank.GOLD.ordinal();
        lord.finds.addAll(Trove.KINGS.finds());
        lord.plot.chapter = 4;
        lord.chests = 5;
        new Ornaments(realm, lord).check();
        assertEquals(8, decor.earned.size());
        for (Ornament what : Ornament.values()) assertEquals(what.origin != null && what.group != Ornament.Group.AFAR ? 1 : 0, decor.stored(what), what.label);
        assertEquals(1, decor.joys.size(), "one show for all of them");
        assertTrue(scene.news().stream().anyMatch(n -> n.startsWith("New ornaments: Glowcap Ring, King's Fountain, ")));
        assertEquals(1, lord.decor.joy);
    }

    @Test
    void almostADeedBringsNothing() {
        lord.dens = 2;
        lord.feasts = 1;
        lord.bestNight = 4;
        lord.rank = Rank.SILVER.ordinal();
        lord.finds.addAll(Trove.KINGS.finds().subList(1, 3));
        lord.plot.chapter = 3;
        lord.chests = 4;
        new Ornaments(realm, lord).check();
        assertTrue(decor.earned.isEmpty());
        Map<?, ?> origins = (Map<?, ?>) scene.view().get("origins");
        assertEquals("Defeat 3 bosses of dungeons, 2 of 3", origins.get("GLOWCAP_RING"));
        assertEquals("Complete the Treasure of the Old Kings, 2 of 3", origins.get("KINGS_FOUNTAIN"));
        assertEquals("Reach the rank Gold in the arena", origins.get("CHAMPIONS_STATUE"));
        assertEquals("Defeat a titan", origins.get("TITANS_FOOTPRINT"));
        assertEquals("Hold 5 waves in one siege night, 4 of 5", origins.get("MOON_ARCH"));
        assertEquals("Complete 4 chapters of the story, 3 of 4", origins.get("EVERBURNING_BRAZIER"));
    }

    @Test
    void anOrnamentForGemsCostsThemOneTimeForEachPiece() {
        lord.gems = 27;
        assertTrue(scene.place(Ornament.SWAN_POND, 6, 6).ok());
        assertEquals(2, lord.gems);
        refused("You need 23 more gems.", scene.place(Ornament.SWAN_POND, 9, 6));
        assertEquals(1, decor.pieces.size());
        realm.execute(P, new DecorOrder.PutAway(scene.at(6, 6).id()));
        assertTrue(scene.place(Ornament.SWAN_POND, 9, 6).ok());
        assertEquals(2, lord.gems);
    }

    @Test
    void anEventGivesAnOrnamentOneTime() {
        assertTrue(Ornaments.give(realm, lord, Ornament.MOON_ARCH));
        assertFalse(Ornaments.give(realm, lord, Ornament.MOON_ARCH));
        assertEquals(1, decor.stored(Ornament.MOON_ARCH));
        assertEquals(1, decor.joys.size());
        assertTrue(scene.news().contains("New ornament: Moon Arch."));
        lord.bestNight = 5;
        new Ornaments(realm, lord).check();
        assertEquals(1, decor.stored(Ornament.MOON_ARCH));
        Origin far = Origin.of("Win the Harvest Race");
        assertFalse(far.isReached(lord));
        assertEquals("Win the Harvest Race", far.words(lord));
    }

    @Test
    void theCatalogueHasItsPricesAndBeauty() {
        assertEquals(34, Ornament.values().length);
        int forStock = 0;
        int forDeeds = 0;
        int forGems = 0;
        int fromFar = 0;
        for (Ornament what : Ornament.values()) {
            int most = what.beauty * what.counted();
            if (what.group == Ornament.Group.AFAR) fromFar += what.beauty;
            else if (what.origin != null) forDeeds += what.beauty;
            else if (what.gems > 0) forGems += what.beauty;
            else forStock += most;
            assertEquals(1, (what.origin != null ? 1 : 0) + (what.gems > 0 ? 1 : 0) + (what.price.sum() > 0 ? 1 : 0), what.label);
        }
        assertEquals(255, forStock);
        assertEquals(120, forDeeds);
        assertEquals(38, forGems);
        assertEquals(6 * 15 + 4 * 12, fromFar);
        assertEquals(List.of(0, 0, 0, 2), RealmView.price(Ornament.GRAVEL_PATH.price));
        assertEquals(List.of(30, 60, 0, 0), RealmView.price(Ornament.HERB_GARDEN.price));
        assertEquals(List.of(0, 20, 15, 0), RealmView.price(Ornament.STREET_LANTERN.price));
    }
}
