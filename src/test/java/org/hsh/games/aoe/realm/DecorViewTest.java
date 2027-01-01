package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the page gets about ornaments and clothes. */
class DecorViewTest {
    private final Map<String, Object> rules = DecorView.rules();

    private Map<?, ?> rule(String list, Enum<?> what) {
        return (Map<?, ?>) ((List<?>) rules.get(list)).get(what.ordinal());
    }

    @Test
    void theRulesOfAnOrnamentAreComplete() {
        Map<?, ?> road = rule("ornaments", Ornament.COBBLED_ROAD);
        assertEquals(Ornament.COBBLED_ROAD, road.get("id"));
        assertEquals("Cobbled Road", road.get("label"));
        assertEquals(Ornament.Group.WAYS, road.get("group"));
        assertEquals(List.of(1, 2, 0, 20), List.of(road.get("size"), road.get("beauty"), road.get("gems"), road.get("counted")));
        assertEquals(List.of(0, 0, 0, 4), road.get("price"));
        assertEquals(List.of(false, true, true), List.of(road.get("isRare"), road.get("isLine"), road.get("isWay")));
    }

    @Test
    void aHedgeIsALineButNoWayAndATitanLeavesARareOrnament() {
        Map<?, ?> hedge = rule("ornaments", Ornament.CLIPPED_HEDGE);
        assertEquals(List.of(true, false, 5), List.of(hedge.get("isLine"), hedge.get("isWay"), hedge.get("counted")));
        Map<?, ?> print = rule("ornaments", Ornament.TITANS_FOOTPRINT);
        assertEquals(List.of(true, false, 3, 25), List.of(print.get("isRare"), print.get("isLine"), print.get("size"), print.get("beauty")));
        assertEquals(25, rule("ornaments", Ornament.SWAN_POND).get("gems"));
    }

    @Test
    void theRulesHaveTheLevelsTheClothesAndTheLimits() {
        assertEquals(List.of(400, 40, 80), List.of(rules.get("most"), rules.get("reach"), rules.get("longest")));
        assertEquals(Map.of("label", "Tidy Hamlet", "least", 15, "gems", 5), ((List<?>) rules.get("beauty")).getFirst());
        assertEquals(Map.of("id", Attire.ICE, "label", Attire.ICE.label, "tone", "#c4d6dd", "gems", 15), rule("attires", Attire.ICE));
        assertEquals("", rule("attires", Attire.LAMP_MINER).get("tone"));
        assertEquals(Map.of("id", Ornament.Group.AFAR, "label", "From Far Away"), rule("groups", Ornament.Group.AFAR));
    }

    @Test
    void theStateHasThePiecesTheStoreAndTheClothes() {
        DecorScene scene = new DecorScene();
        scene.free(Ornament.FLOWER_BED, -4, 2);
        scene.lord.decor.keep(Ornament.STREET_LANTERN, 2);
        scene.hero(Champion.ODO);
        scene.realm.execute(DecorScene.P, new DecorOrder.Wear(Champion.ODO, Attire.CHALK));
        Map<?, ?> view = scene.view();
        assertEquals(List.of(List.of(scene.at(-4, 2).id(), Ornament.FLOWER_BED.ordinal(), scene.x - 4, scene.y + 2)), view.get("pieces"));
        assertEquals(Map.of(Ornament.STREET_LANTERN, 2), view.get("store"));
        assertEquals(List.of(2, 0), List.of(view.get("beauty"), view.get("level")));
        assertEquals(Map.of(Champion.ODO, Attire.CHALK), view.get("worn"));
        assertTrue(((List<?>) view.get("clothes")).contains(Attire.CHALK));
        assertFalse(((List<?>) view.get("clothes")).contains(Attire.ICE));
        assertEquals(List.of("Defeat a titan", "Open 5 chests on the map, 0 of 5"), List.of(((Map<?, ?>) view.get("origins")).get("TITANS_FOOTPRINT"), ((Map<?, ?>) view.get("origins")).get("FINDERS_CAIRN")));
    }

    @Test
    void aShowTellsAllThatCameAtOneMoment() {
        DecorScene scene = new DecorScene();
        scene.lord.decor.keep(Ornament.MOON_ARCH, 1);
        scene.place(Ornament.MOON_ARCH, -5, 2);
        Map<?, ?> joy = (Map<?, ?>) ((List<?>) scene.view().get("joys")).getLast();
        assertEquals("Tidy Hamlet", joy.get("beauty"));
        assertEquals(5, joy.get("gems"));
    }
}
