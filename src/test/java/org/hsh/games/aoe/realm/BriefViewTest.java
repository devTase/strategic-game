package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/** What an agent without the page learns about the town and the land. */
class BriefViewTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 0, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = realm.centre(P);

    private Map<String, Object> state() {
        return BriefView.of(realm);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> building(Structure structure) {
        return ((List<Map<String, Object>>) state().get("buildings")).stream().filter(b -> b.get("structure") == structure).findFirst().orElseThrow();
    }

    private Site raise(Structure structure) {
        return realm.raise(P, structure, centre.x + 8, centre.y + 8);
    }

    private static List<Object> ids(Object list) {
        return ((List<?>) list).stream().<Object>map(one -> ((Map<?, ?>) one).get("id")).toList();
    }

    /** A bear in this distance from the middle of the town. */
    private int bear(double dx, double dy) {
        return realm.add(Realm.WILD, Kind.BEAR, centre.centreX() + dx, centre.centreY() + dy).id;
    }

    @Test
    void wallsAreOnlyANumber() {
        raise(Structure.WALL);
        assertEquals(1L, state().get("barriers"));
        assertEquals(List.of(centre.id), ids(state().get("buildings")));
    }

    @Test
    void aVillagerIsInTheListOfItsWork() {
        Unit villager = realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        Object tree = Surveyor.near(realm, "TREE", Surveyor.home(realm)).getFirst().get("id");
        assertTrue(realm.execute(P, new Order.Gather(List.of(villager.id), (int) tree)).ok());
        assertEquals(List.of(villager.id), ((Map<?, ?>) state().get("villagers")).get(Stuff.WOOD));
    }

    @Test
    void aHeroIsInTheHallOnTheMapOrAway() {
        for (int unit : new int[]{0, Hero.AWAY, 55}) {
            Hero hero = new Hero(Champion.ODO);
            hero.unit = unit;
            lord.heroes.add(hero);
        }
        assertEquals(List.of(Map.of("hero", Champion.ODO, "level", 1, "place", "HALL"), Map.of("hero", Champion.ODO, "level", 1, "place", "AWAY"),
                Map.of("hero", Champion.ODO, "level", 1, "place", "MAP", "unit", 55)), state().get("heroes"));
    }

    @Test
    void onlyABuildingWithLevelsHasOne() {
        raise(Structure.SPIKES);
        assertEquals(1, building(Structure.TOWN_CENTER).get("level"));
        assertFalse(building(Structure.SPIKES).containsKey("level"));
    }

    @Test
    void aBuildingTellsHowMuchOfItStands() {
        Site house = raise(Structure.HOUSE);
        assertFalse(building(Structure.HOUSE).containsKey("built"));
        assertFalse(building(Structure.HOUSE).containsKey("health"));
        house.hp = house.most / 4;
        assertEquals(.25, building(Structure.HOUSE).get("health"));
        house.isReady = false;
        house.work = house.structure.work / 2.0;
        assertEquals(.5, building(Structure.HOUSE).get("built"));
        assertFalse(building(Structure.HOUSE).containsKey("health"));
    }

    @Test
    void newsHaveTheirTimeAndTheirPlace() {
        for (int i = 0; i < 2 * Realm.TICKS_PER_SECOND; i++) realm.advance();
        int last = BriefView.lastNews(realm);
        lord.tell(Notice.Tone.NEWS, "At the edge", 0, 3);
        lord.tell(Notice.Tone.ALARM, "Nowhere", -1, -1);
        assertEquals(List.of(Map.of("seconds", 2, "tone", Notice.Tone.NEWS, "text", "At the edge", "place", List.of(0.0, 3.0)),
                Map.of("seconds", 2, "tone", Notice.Tone.ALARM, "text", "Nowhere")), BriefView.newsAfter(realm, last));
    }

    @Test
    void dangersAreTheNearestEnemiesThatThePlayerSees() {
        assertEquals(List.of(), state().get("dangers"));
        int far = bear(-4, 0);
        int near = bear(3, 0);
        realm.add(Realm.WILD, Kind.DEER, centre.centreX() + 3, centre.centreY());
        realm.add(Realm.WILD, Kind.BEAR, 1, 1);
        assertEquals(List.of(near, far), ids(state().get("dangers")));
        assertEquals(Map.of("id", near, "kind", Kind.BEAR, "owner", Realm.WILD, "x", centre.centreX() + 3, "y", centre.centreY(), "hp", Kind.BEAR.hp), ((List<?>) state().get("dangers")).getFirst());
    }

    @Test
    void nearGivesTheFiveNearestOnes() {
        int[] bears = {bear(0, -7), bear(0, 6), bear(-5, 0), bear(4, 0), bear(0, -3), bear(0, 2)};
        assertEquals(List.of(bears[5], bears[4], bears[3], bears[2], bears[1]), ids(Surveyor.near(realm, "BEAR", Surveyor.home(realm))));
        assertEquals(List.of(), Surveyor.near(realm, "VILLAGER", Surveyor.home(realm)), "the own people are in the state");
    }

    @Test
    void withoutATownCenterTheHomeIsTheMiddleOfTheMap() {
        realm.remove(centre);
        assertArrayEquals(new double[]{120, 120}, Surveyor.home(realm));
    }

    /** There is only one dry tile on the map, so the search must find it from each side. */
    @Test
    void placeFindsATileInEachDirection() {
        lord.known.fill();
        int tile = IntStream.range(0, realm.land.length).filter(t -> t % realm.size > 60 && t % realm.size < 180 && t / realm.size > 60 && t / realm.size < 180)
                .filter(t -> realm.obstacle(lord, Structure.WELL, t % realm.size, t / realm.size) == null).findFirst().orElseThrow();
        Arrays.fill(realm.land, Terrain.WATER);
        realm.land[tile] = Terrain.GRASS;
        int x = tile % realm.size;
        int y = tile / realm.size;
        int[][] steps = {{0, 0}, {1, 0}, {0, -1}, {25, 3}, {-25, -3}, {4, 25}, {-4, -25}, {25, 25}, {-25, -25}, {25, -25}, {-7, 7}};
        for (int[] step : steps) assertArrayEquals(new int[]{x, y}, Surveyor.place(realm, Structure.WELL, x - step[0], y - step[1]), Arrays.toString(step));
        for (int[] step : new int[][]{{26, 0}, {-26, 0}, {0, 26}, {0, -26}}) assertNull(Surveyor.place(realm, Structure.WELL, x - step[0], y - step[1]), Arrays.toString(step));
    }
}
