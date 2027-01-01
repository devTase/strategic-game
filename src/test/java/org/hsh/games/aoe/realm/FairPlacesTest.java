package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Where the toys of an event stand, and which towns are in its table. */
class FairPlacesTest extends FairScene {
    private void newToys() {
        fair().toys.clear();
        fair().isFresh = true;
        new Toys(realm, lord).check();
    }

    @ParameterizedTest
    @EnumSource(names = {"TABLE", "MILESTONE"})
    void theToysStandOnAllSidesOfTheTown(Jubilee event) {
        begin(event);
        boolean isPost = event == Jubilee.MILESTONE;
        int near = isPost ? Toys.POST_NEAR : Toys.NEAR;
        int far = isPost ? Toys.POST_FAR : Toys.FAR;
        Set<Boolean> west = new HashSet<>();
        Set<Boolean> north = new HashSet<>();
        for (int i = 0; i < 60; i++) {
            for (Toy toy : fair().toys) {
                double dx = toy.x + .5 - home.centreX();
                double dy = toy.y + .5 - home.centreY();
                assertTrue(Math.hypot(dx, dy) >= near && Math.hypot(dx, dy) <= far, "a distance of " + Math.hypot(dx, dy));
                west.add(dx < 0);
                north.add(dy < 0);
            }
            newToys();
        }
        assertEquals(2, west.size());
        assertEquals(2, north.size());
    }

    @Test
    void aToyKeepsItsDistanceFromATradeCamp() {
        begin(Jubilee.TABLE);
        realm.bargains.deals.clear();
        int id = 0;
        for (int y = -30; y <= 30; y += 6) for (int x = -30; x <= 30; x += 6) realm.bargains.deals.add(new Deal(++id, Stall.values()[0], home.x + x, home.y + y, 10, false, Integer.MAX_VALUE));
        int seen = 0;
        for (int i = 0; i < 60; i++) {
            newToys();
            seen += fair().toys.size();
            for (Toy toy : fair().toys) assertTrue(realm.bargains.deals.stream().allMatch(d -> Math.hypot((double) d.x - toy.x, (double) d.y - toy.y) >= 3));
        }
        assertTrue(seen > 0);
    }

    @Test
    void aSignpostThatMustMoveStillPointsTheWrongWay() {
        begin(Jubilee.MILESTONE);
        for (int i = 0; i < 20; i++) {
            Toy post = toy();
            realm.raise(P, Structure.WALL, post.x, post.y);
            new Toys(realm, lord).check();
            assertTrue(post.turn >= 0 && post.turn < 4);
            assertTrue(post.turn != new Toys(realm, lord).home(post.x, post.y), "after " + i);
        }
    }

    @Test
    void theNearestTownsAreInTheTable() {
        Realm world = new Realm(5, Realm.WORLD, 40, Level.EASY);
        Lord player = world.lords.getFirst();
        Site centre = world.centre(P);
        Set<Integer> expected = world.lords.stream().filter(l -> l != player)
                .sorted(Comparator.comparing((Lord l) -> !World.knows(world, player, l)).thenComparingDouble(l -> Math.hypot(world.centre(l.id).centreX() - centre.centreX(), world.centre(l.id).centreY() - centre.centreY())))
                .limit(20).map(l -> l.id).collect(Collectors.toSet());
        Standings table = new Standings(world, player, new Random(1));
        table.grow(7);
        List<Standings.Place> places = table.places(world, 0);
        assertEquals(expected, places.stream().map(Standings.Place::town).filter(t -> t != P).collect(Collectors.toSet()));
        Standings other = new Standings(world, player, new Random(2));
        other.grow(7);
        assertTrue(!places.getFirst().equals(other.places(world, 0).getFirst()) || !places.get(1).equals(other.places(world, 0).get(1)), "the best towns change from event to event");
    }

    @Test
    void theTableKeepsItsDayWhenTheTownMoves() {
        begin(Jubilee.TABLE);
        realm.dawn(DAY + 3);
        fair().played.add(new Toy.Played(1, 1, Jubilee.TABLE, 5, 5, true, 0, 20, 0));
        Realm world = realm.widen(5, Realm.WORLD, 24, Level.EASY);
        Fair fair = world.lords.getFirst().fair;
        assertTrue(fair.played.isEmpty(), "the games of the old land are over");
        List<Standings.Place> middle = fair.standings.places(world, 0);
        fair.standings.grow(7);
        List<Standings.Place> end = fair.standings.places(world, 0);
        double part = (double) middle.getFirst().points() / end.getFirst().points();
        assertTrue(part > .2 && part < .7, "the part of the points after 3 of 7 days: " + part);
    }
}
