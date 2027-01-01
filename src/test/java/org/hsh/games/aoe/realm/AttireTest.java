package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The clothes of the heroes: where they come from, who wears them, and that they change no number. */
class AttireTest {
    private static final int P = Realm.PLAYER;

    private final DecorScene scene = new DecorScene();
    private final Realm realm = scene.realm;
    private final Lord lord = scene.lord;
    private final Hero odo = scene.hero(Champion.ODO);

    private Reply wear(Attire attire) {
        return realm.execute(P, new DecorOrder.Wear(Champion.ODO, attire));
    }

    private static void refused(String text, Reply reply) {
        assertFalse(reply.ok());
        assertEquals(text, reply.text());
    }

    private void hasHisStrength() {
        assertEquals(List.of(150, 9, 1), List.of(odo.hp(), odo.attack(), odo.armour()));
    }

    @Test
    void clothesChangeTheLookOfAHeroAndNotTheStrength() {
        lord.decor.clothes.add(Attire.LANTERN_WATCH);
        hasHisStrength();
        assertTrue(wear(Attire.LANTERN_WATCH).ok());
        assertEquals(Map.of(Champion.ODO, Attire.LANTERN_WATCH), scene.view().get("worn"));
        hasHisStrength();
        assertTrue(odo.gear.isEmpty());
    }

    @Test
    void aHeroTakesTheClothesOffAgain() {
        clothesChangeTheLookOfAHeroAndNotTheStrength();
        assertTrue(wear(null).ok());
        assertEquals(Map.of(), scene.view().get("worn"));
        hasHisStrength();
        scene.hero(Champion.THEODORA);
        assertTrue(realm.execute(P, new DecorOrder.Wear(Champion.THEODORA, Attire.LANTERN_WATCH)).ok());
        assertTrue(wear(Attire.LANTERN_WATCH).ok(), "all heroes can wear the same set");
        assertEquals(2, lord.decor.worn.size());
    }

    @Test
    void clothesThatTheTownDoesNotHaveShowWhereTheyComeFrom() {
        lord.bestNight = 5;
        wear(Attire.CHALK);
        refused("Hold 8 waves in one siege night, 5 of 8.", wear(Attire.LANTERN_WATCH));
        assertEquals(Attire.CHALK, lord.decor.worn.get(Champion.ODO));
        assertEquals("Hold 8 waves in one siege night, 5 of 8", ((Map<?, ?>) scene.view().get("origins")).get("LANTERN_WATCH"));
        refused("Buy these clothes first.", wear(Attire.ICE));
        refused("You do not have this hero.", realm.execute(P, new DecorOrder.Wear(Champion.THEODORA, Attire.CHALK)));
    }

    @Test
    void threeColoursAreThereFromTheStart() {
        assertEquals(List.of(Attire.CHALK, Attire.CHESTNUT, Attire.MOSS), scene.view().get("clothes"));
        assertFalse(Tailor.give(realm, lord, Attire.CHALK));
        for (Attire attire : List.of(Attire.CHALK, Attire.CHESTNUT, Attire.MOSS)) assertTrue(wear(attire).ok());
        refused("Your heroes have these clothes already.", realm.execute(P, new DecorOrder.BuyAttire(Attire.CHALK)));
    }

    @Test
    void someClothesCostGems() {
        lord.gems = 74;
        refused("Win 3 duels in the arena, 0 of 3.", realm.execute(P, new DecorOrder.BuyAttire(Attire.WINE)));
        assertTrue(realm.execute(P, new DecorOrder.BuyAttire(Attire.ICE)).ok());
        assertEquals(59, lord.gems);
        refused("You need 1 more gems.", realm.execute(P, new DecorOrder.BuyAttire(Attire.MOONLIT_MASQUE)));
        refused("Your heroes have these clothes already.", realm.execute(P, new DecorOrder.BuyAttire(Attire.ICE)));
        assertEquals(59, lord.gems);
        assertTrue(wear(Attire.ICE).ok());
        assertTrue(scene.news().contains("New clothes: Ice."));
        lord.gems = 60;
        assertTrue(realm.execute(P, new DecorOrder.BuyAttire(Attire.MOONLIT_MASQUE)).ok());
        assertEquals(0, lord.gems);
    }

    @Test
    void eachDeedBringsItsClothes() {
        lord.decor.earned.addAll(List.of(Ornament.values()));
        deeds(3, 11, 3, 6, 8, Rank.CHAMPION.ordinal(), 3, 8, 4);
        new Ornaments(realm, lord).check();
        assertFalse(lord.decor.clothes.contains(Attire.LAMP_MINER));
        lord.dens = 12;
        new Ornaments(realm, lord).check();
        assertEquals(Attire.values().length - 3 - 2, lord.decor.clothes.size(), "all but the ones from the start and for gems");
        assertEquals(List.of(Attire.LAMP_MINER), lord.decor.joys.getLast().clothes());
        assertTrue(wear(Attire.LAMP_MINER).ok());
    }

    @Test
    void almostADeedBringsNoClothes() {
        deeds(2, 0, 2, 5, 7, Rank.GOLD.ordinal(), 2, 7, 1);
        new Ornaments(realm, lord).check();
        assertTrue(lord.decor.clothes.isEmpty());
        Map<?, ?> origins = (Map<?, ?>) scene.view().get("origins");
        assertEquals("Have 3 things for the museum, 2 of 3", origins.get("SLATE"));
        assertEquals("Defeat a boss of a dungeon", origins.get("CHARCOAL"));
        assertEquals("Win 3 duels in the arena, 2 of 3", origins.get("WINE"));
        assertEquals("Make your town a Friendly Village", origins.get("INK"));
        assertEquals("Celebrate 6 festivals, 5 of 6", origins.get("HARVEST_DRESS"));
        assertEquals("Reach the rank Champion in the arena", origins.get("TOURNEY_SILKS"));
        assertEquals("Defeat 12 bosses of dungeons, 0 of 12", origins.get("LAMP_MINER"));
        assertEquals("Defeat 3 titans, 2 of 3", origins.get("TITAN_HIDE"));
        assertEquals("Complete 8 chapters of the story, 7 of 8", origins.get("HEARTH_KEEPER"));
        assertEquals("Make your town a Fair Town", origins.get("CROWN_GARDENER"));
        assertNull(origins.get("ICE"));
    }

    private void deeds(int finds, int dens, int titans, int feasts, int waves, int rank, int wins, int chapters, int beauty) {
        lord.finds.addAll(List.of(Find.values()).subList(0, finds));
        lord.dens = dens;
        lord.titans = titans;
        lord.feasts = feasts;
        lord.bestNight = waves;
        lord.rank = rank;
        lord.victories = wins;
        lord.plot.chapter = chapters;
        lord.decor.reached = beauty;
    }

    @Test
    void anEventGivesClothesOneTime() {
        assertTrue(Tailor.give(realm, lord, Attire.TITAN_HIDE));
        assertFalse(Tailor.give(realm, lord, Attire.TITAN_HIDE));
        assertEquals(1, lord.decor.joys.size());
        assertEquals(List.of(Attire.TITAN_HIDE), lord.decor.joys.getLast().clothes());
    }

    @Test
    void aHeroOnAMissionOrInAnotherTownChangesHisClothesToo() {
        odo.unit = Hero.AWAY;
        assertTrue(wear(Attire.CHESTNUT).ok());
        assertEquals(Attire.CHESTNUT, lord.decor.worn.get(Champion.ODO));
    }
}
